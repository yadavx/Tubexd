package com.example.engine

import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Full-speed parallel HTTP Range downloader:
 * - Unlocked OkHttp Dispatcher (maxRequests = 64, maxRequestsPerHost = 16)
 * - 16-connection HTTP/2 + Keep-Alive ConnectionPool
 * - 8 concurrent chunk workers with adaptive chunk sizing (512 KB–2 MB)
 * - 256 KB I/O read/write buffer to slash syscall overhead
 * - Single-RTT 1-byte Range probe (with HEAD fallback)
 * - Per-chunk retry (up to 2 fast retries) & throttled progress callbacks
 * - Per-processId call tracking for instant cancellation
 */
object FastChunkDownloader {

    private const val DEFAULT_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"
    const val DEFAULT_THREADS = 4
    const val DEFAULT_CHUNK_SIZE_BYTES = 768L * 1024L // 768 KB default
    const val READ_BUFFER_SIZE_BYTES = 128 * 1024 // 128 KB read/write buffer
    private const val MAX_CHUNK_RETRIES = 3
    private const val PROGRESS_EMIT_INTERVAL_MS = 120L

    private val highSpeedDispatcher = Dispatcher().apply {
        maxRequests = 48
        maxRequestsPerHost = 12
    }

    // Shared OkHttpClient tuned for ultra-fast multi-range download throughput
    val client: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(highSpeedDispatcher)
        .connectionPool(ConnectionPool(24, 5, TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val activeCallsByProcess = ConcurrentHashMap<String, CopyOnWriteArraySet<Call>>()

    /**
     * Picks a chunk size that saturates all workers even for smaller audio files while
     * keeping HTTP overhead low on large video files.
     */
    fun optimalChunkSize(totalBytes: Long, threads: Int = DEFAULT_THREADS): Long {
        if (totalBytes <= 0L) return DEFAULT_CHUNK_SIZE_BYTES
        val target = totalBytes / (threads.coerceAtLeast(1) * 2L)
        return target.coerceIn(384L * 1024L, 1536L * 1024L)
    }

    /**
     * Fast single-RTT Range GET probe (bytes=0-0) to determine total byte length and confirm
     * HTTP 206 byte-range support immediately, falling back to HEAD if needed.
     */
    suspend fun probeRangeSupport(url: String, cookie: String? = null): Long = withContext(Dispatchers.IO) {
        runCatching {
            val rangeBuilder = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .header("User-Agent", DEFAULT_USER_AGENT)
                .header("Connection", "keep-alive")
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

            // Fallback: HEAD request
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
            -1L
        }.getOrDefault(-1L)
    }

    suspend fun downloadFast(
        url: String,
        outFile: File,
        totalBytes: Long,
        threads: Int = DEFAULT_THREADS,
        chunkSize: Long = optimalChunkSize(totalBytes, threads),
        cookie: String? = null,
        processId: String? = null,
        onBytesProgress: ((downloadedBytes: Long, totalBytes: Long, percent: Int) -> Unit)? = null,
        onProgress: (percent: Int) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        if (totalBytes <= 0L) return@withContext false
        val workerCount = threads.coerceIn(1, 16)
        val safeChunkSize = chunkSize.coerceAtLeast(192L * 1024L)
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
            val lastPercent = AtomicInteger(-1)
            val lastEmitMs = AtomicLong(0L)
            val semaphore = Semaphore(workerCount)
            coroutineScope {
                chunks.map { (rangeStart, rangeEnd) ->
                    async {
                        semaphore.withPermit {
                            downloadChunkWithRetry(
                                url = url,
                                outFile = outFile,
                                start = rangeStart,
                                end = rangeEnd,
                                cookie = cookie,
                                trackedCalls = trackedCalls
                            ) { added ->
                                val nowBytes = downloaded.addAndGet(added)
                                val pct = ((nowBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                val nowMs = System.currentTimeMillis()
                                val prevMs = lastEmitMs.get()
                                val pctChanged = pct != lastPercent.get()
                                if ((pctChanged && nowMs - prevMs >= PROGRESS_EMIT_INTERVAL_MS) || nowBytes >= totalBytes) {
                                    lastPercent.set(pct)
                                    lastEmitMs.set(nowMs)
                                    onProgress(pct)
                                    onBytesProgress?.invoke(nowBytes, totalBytes, pct)
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
            downloaded.get() >= totalBytes && outFile.length() == totalBytes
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

    private suspend fun downloadChunkWithRetry(
        url: String,
        outFile: File,
        start: Long,
        end: Long,
        cookie: String?,
        trackedCalls: CopyOnWriteArraySet<Call>?,
        onBytes: (Long) -> Unit
    ) {
        var attempt = 0
        var chunkWritten = 0L
        while (true) {
            val resumeStart = start + chunkWritten
            if (resumeStart > end) return
            try {
                downloadChunk(
                    url = url,
                    outFile = outFile,
                    start = resumeStart,
                    end = end,
                    cookie = cookie,
                    trackedCalls = trackedCalls
                ) { added ->
                    chunkWritten += added
                    onBytes(added)
                }
                return
            } catch (e: Exception) {
                attempt++
                if (attempt > MAX_CHUNK_RETRIES || e is kotlinx.coroutines.CancellationException) {
                    throw e
                }
                delay(180L * attempt)
            }
        }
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
            .header("Referer", "https://www.youtube.com/")
            .header("Connection", "keep-alive")
            .header("Accept-Encoding", "identity")
        if (!cookie.isNullOrBlank()) {
            reqBuilder.header("Cookie", cookie)
        }
        val expectedBytes = (end - start + 1L).coerceAtLeast(0L)
        val call = client.newCall(reqBuilder.build())
        trackedCalls?.add(call)
        try {
            call.execute().use { res ->
                if (!res.isSuccessful && res.code != 206) {
                    error("Chunk failed: HTTP ${res.code}")
                }
                val body = res.body ?: error("Empty body")
                var chunkTotal = 0L
                RandomAccessFile(outFile, "rw").use { raf ->
                    raf.seek(start)
                    val buffer = ByteArray(READ_BUFFER_SIZE_BYTES)
                    body.byteStream().use { input ->
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            raf.write(buffer, 0, read)
                            chunkTotal += read.toLong()
                            onBytes(read.toLong())
                        }
                    }
                }
                if (expectedBytes > 0L && chunkTotal != expectedBytes) {
                    error("Incomplete chunk: got $chunkTotal of $expectedBytes bytes")
                }
            }
        } finally {
            trackedCalls?.remove(call)
        }
    }
}
