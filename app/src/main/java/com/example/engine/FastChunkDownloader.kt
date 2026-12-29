package com.example.engine

import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * High-speed parallel HTTP Range downloader using a shared pooled OkHttpClient,
 * 4 concurrent worker threads, 2 MB byte-range chunks, and a 64 KB read buffer.
 * Tracks active chunk calls per processId so cancellation aborts every chunk immediately.
 */
object FastChunkDownloader {

    private const val DEFAULT_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"
    const val DEFAULT_THREADS = 4
    const val DEFAULT_CHUNK_SIZE_BYTES = 2L * 1024L * 1024L // 2 MB per chunk
    const val READ_BUFFER_SIZE_BYTES = 64 * 1024 // 64 KB read buffer

    // Shared OkHttpClient with connection pooling for high-throughput parallel chunks
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val activeCallsByProcess = ConcurrentHashMap<String, CopyOnWriteArraySet<Call>>()

    /**
     * Probes total byte length and verifies HTTP byte-range support via HEAD (with a 1-byte
     * GET Range fallback for CDNs that reject HEAD).
     */
    suspend fun probeRangeSupport(url: String, cookie: String? = null): Long = withContext(Dispatchers.IO) {
        runCatching {
            val headBuilder = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", DEFAULT_USER_AGENT)
            if (!cookie.isNullOrBlank()) {
                headBuilder.header("Cookie", cookie)
            }
            client.newCall(headBuilder.build()).execute().use { res ->
                val acceptsBytes = res.header("Accept-Ranges")?.contains("bytes", ignoreCase = true) == true
                val contentLength = res.header("Content-Length")?.toLongOrNull() ?: -1L
                if (res.isSuccessful && acceptsBytes && contentLength > 0L) {
                    return@runCatching contentLength
                }
            }
            // Fallback: 1-byte Range GET probe
            val rangeBuilder = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .header("User-Agent", DEFAULT_USER_AGENT)
            if (!cookie.isNullOrBlank()) {
                rangeBuilder.header("Cookie", cookie)
            }
            client.newCall(rangeBuilder.build()).execute().use { res ->
                if (res.code == 206) {
                    val contentRange = res.header("Content-Range").orEmpty()
                    val total = contentRange.substringAfter('/', "").trim().toLongOrNull() ?: -1L
                    if (total > 0L) return@runCatching total
                }
            }
            -1L
        }.getOrDefault(-1L)
    }

    suspend fun downloadFast(
        url: String,
        outFile: File,
        totalBytes: Long,
        threads: Int = DEFAULT_THREADS,
        chunkSize: Long = DEFAULT_CHUNK_SIZE_BYTES,
        cookie: String? = null,
        processId: String? = null,
        onBytesProgress: ((downloadedBytes: Long, totalBytes: Long, percent: Int) -> Unit)? = null,
        onProgress: (percent: Int) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        if (totalBytes <= 0L) return@withContext false
        val workerCount = threads.coerceIn(1, 8)
        val safeChunkSize = chunkSize.coerceAtLeast(256L * 1024L)
        val trackedCalls = if (processId != null) {
            CopyOnWriteArraySet<Call>().also { activeCallsByProcess[processId] = it }
        } else {
            null
        }
        try {
            outFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
            RandomAccessFile(outFile, "rw").use { it.setLength(totalBytes) }

            val chunks = buildList {
                var start = 0L
                while (start < totalBytes) {
                    val end = minOf(start + safeChunkSize - 1L, totalBytes - 1L)
                    add(start to end)
                    start = end + 1L
                }
            }

            val downloaded = AtomicLong(0L)
            val semaphore = Semaphore(workerCount)
            coroutineScope {
                chunks.map { (rangeStart, rangeEnd) ->
                    async {
                        semaphore.withPermit {
                            downloadChunk(
                                url = url,
                                outFile = outFile,
                                start = rangeStart,
                                end = rangeEnd,
                                cookie = cookie,
                                trackedCalls = trackedCalls
                            ) { added ->
                                val now = downloaded.addAndGet(added)
                                val pct = ((now * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                onProgress(pct)
                                onBytesProgress?.invoke(now, totalBytes, pct)
                            }
                        }
                    }
                }.awaitAll()
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            if (processId != null) {
                activeCallsByProcess.remove(processId)
            }
        }
    }

    fun cancel(processId: String): Boolean {
        val calls = activeCallsByProcess.remove(processId) ?: return false
        var cancelledAny = false
        calls.forEach { call ->
            if (!call.isCanceled()) {
                call.cancel()
                cancelledAny = true
            }
        }
        return cancelledAny
    }

    private fun downloadChunk(
        url: String,
        outFile: File,
        start: Long,
        end: Long,
        cookie: String?,
        trackedCalls: CopyOnWriteArraySet<Call>?,
        onBytes: (Long) -> Unit
    ) {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Range", "bytes=$start-$end")
            .header("User-Agent", DEFAULT_USER_AGENT)
        if (!cookie.isNullOrBlank()) {
            reqBuilder.header("Cookie", cookie)
        }
        val call = client.newCall(reqBuilder.build())
        trackedCalls?.add(call)
        try {
            call.execute().use { res ->
                if (!res.isSuccessful && res.code != 206) {
                    error("Chunk failed: HTTP ${res.code}")
                }
                val body = res.body ?: error("Empty body")
                RandomAccessFile(outFile, "rw").use { raf ->
                    raf.seek(start)
                    val buffer = ByteArray(READ_BUFFER_SIZE_BYTES)
                    body.byteStream().use { input ->
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            raf.write(buffer, 0, read)
                            onBytes(read.toLong())
                        }
                    }
                }
            }
        } finally {
            trackedCalls?.remove(call)
        }
    }
}
