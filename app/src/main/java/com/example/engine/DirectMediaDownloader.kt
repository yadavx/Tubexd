package com.example.engine

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import com.example.data.model.AudioQualityPreset
import com.example.data.model.LocalMediaFile
import com.example.data.model.ProgressSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

private const val DEFAULT_DOWNLOAD_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"
private const val MIN_CHUNKED_FILE_BYTES = 128L * 1024L // Use 12-thread chunks for files >= 128 KB
private val INVALID_FILE_CHARS_REGEX = Regex("""[\\/:*?"<>|]""")
private val MULTI_SPACE_REGEX = Regex("""\s+""")
private val defaultDownloadOkHttpClient: OkHttpClient
    get() = FastChunkDownloader.client

/**
 * Direct M4A song downloader powered by NewPipeExtractor + OkHttp.
 * Saves the highest-bitrate M4A audio stream (falling back to best available audio)
 * into Downloads/<folderName>/<safeName>.<ext> with percentage progress callbacks.
 */
suspend fun downloadM4aWithNewPipe(
    videoId: String,
    fileName: String,
    folderName: String = "downloads",
    context: Context? = null,
    audioQuality: AudioQualityPreset = AudioQualityPreset.HIGH,
    client: OkHttpClient = defaultDownloadOkHttpClient,
    onProgress: (percent: Int) -> Unit = {}
): File? = withContext(Dispatchers.IO) {
    try {
        val info = StreamInfo.getInfo(
            ServiceList.YouTube,
            "https://www.youtube.com/watch?v=$videoId"
        )
        val m4aCandidates = info.audioStreams
            .filter { it.format?.suffix.equals("m4a", ignoreCase = true) }
            .ifEmpty { info.audioStreams }
        val stream = when (audioQuality) {
            AudioQualityPreset.HIGH -> m4aCandidates.maxByOrNull { it.averageBitrate }
            AudioQualityPreset.MEDIUM -> m4aCandidates.minByOrNull { kotlin.math.abs(it.averageBitrate - 128) }
            AudioQualityPreset.LOW -> m4aCandidates.minByOrNull { it.averageBitrate }
        } ?: return@withContext null

        val ext = stream.format?.suffix ?: "m4a"
        val baseDir = if (context != null) {
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        } else {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        }
        val dir = File(baseDir, folderName).apply { if (!exists()) mkdirs() }
        val safeName = fileName.replace(INVALID_FILE_CHARS_REGEX, "_").trim()
        val outFile = File(dir, "$safeName.$ext")

        val cookie = context?.let { YouTubeAuthStore.getCookies(it) }
        val probedTotal = FastChunkDownloader.probeRangeSupport(stream.content, cookie)
        if (probedTotal >= MIN_CHUNKED_FILE_BYTES) {
            val fastOk = FastChunkDownloader.downloadFast(
                url = stream.content,
                outFile = outFile,
                totalBytes = probedTotal,
                threads = FastChunkDownloader.DEFAULT_THREADS,
                chunkSize = FastChunkDownloader.optimalChunkSize(probedTotal),
                cookie = cookie,
                onProgress = onProgress
            )
            if (fastOk) return@withContext outFile
        }

        val request = Request.Builder()
            .url(stream.content)
            .header("User-Agent", DEFAULT_DOWNLOAD_USER_AGENT)
            .apply {
                cookie?.let { header("Cookie", it) }
            }
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val body = response.body ?: return@withContext null
            val total = body.contentLength()
            body.byteStream().use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(FastChunkDownloader.READ_BUFFER_SIZE_BYTES)
                    var bytesRead: Int
                    var downloaded = 0L
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloaded += bytesRead
                        if (total > 0) {
                            onProgress(((downloaded * 100) / total).toInt())
                        }
                    }
                }
            }
        }
        outFile
    } catch (_: Exception) {
        null
    }
}

/**
 * Pure Kotlin + OkHttp streaming media downloader backed by NewPipeExtractor URLs.
 * Zero Python / yt-dlp / FFmpeg / Aria2c binary overhead.
 */
class DirectMediaDownloader(private val context: Context) {

    private val client: OkHttpClient
        get() = FastChunkDownloader.client

    private val activeCalls = ConcurrentHashMap<String, Call>()

    fun getDownloadDirectory(folderName: String = "downloads"): File {
        val dir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
            folderName
        ).apply { if (!exists()) mkdirs() }
        return dir
    }

    fun getDisplayDownloadPath(): String = "Music/downloads"

    suspend fun resolveAudioStreamUrl(
        videoId: String,
        audioQuality: AudioQualityPreset = AudioQualityPreset.HIGH
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val info = StreamInfo.getInfo(
                ServiceList.YouTube,
                "https://www.youtube.com/watch?v=$videoId"
            )
            val m4aCandidates = info.audioStreams
                .filter { it.format?.suffix.equals("m4a", ignoreCase = true) }
                .ifEmpty { info.audioStreams }
            val stream = when (audioQuality) {
                AudioQualityPreset.HIGH -> m4aCandidates.maxByOrNull { it.averageBitrate }
                AudioQualityPreset.MEDIUM -> m4aCandidates.minByOrNull { kotlin.math.abs(it.averageBitrate - 128) }
                AudioQualityPreset.LOW -> m4aCandidates.minByOrNull { it.averageBitrate }
            } ?: throw IllegalStateException("No downloadable audio stream available for this song.")
            val ext = stream.format?.suffix?.lowercase(Locale.US)?.ifBlank { "m4a" } ?: "m4a"
            stream.content to ext
        }
    }

    /**
     * Direct NewPipe M4A download integrated with cancellation, atomic `.part` writes,
     * multi-candidate fallback across audio streams, exact byte-length verification,
     * companion local artwork saving, MediaScanner indexing, and progress snapshots.
     */
    suspend fun downloadM4aWithNewPipeTracked(
        videoId: String,
        fileName: String,
        processId: String,
        folderName: String = "downloads",
        audioQuality: AudioQualityPreset = AudioQualityPreset.HIGH,
        thumbnailUrl: String? = null,
        onThumbnailResolved: ((String) -> Unit)? = null,
        onProgress: (ProgressSnapshot) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = getDownloadDirectory(folderName)
            val safeName = sanitizeFileName(fileName).ifBlank { "song_$videoId" }
            val cookie = YouTubeAuthStore.getCookies(context)
            var lastError: Throwable? = null
            var resolvedThumb = thumbnailUrl?.takeIf { it.isNotBlank() }

            for (extractAttempt in 0..1) {
                val info = try {
                    StreamInfo.getInfo(
                        ServiceList.YouTube,
                        "https://www.youtube.com/watch?v=$videoId"
                    )
                } catch (e: Throwable) {
                    lastError = e
                    if (extractAttempt == 0) {
                        kotlinx.coroutines.delay(500L)
                        continue
                    } else {
                        throw e
                    }
                }

                if (resolvedThumb.isNullOrBlank()) {
                    resolvedThumb = info.thumbnails
                        .maxByOrNull { it.height }
                        ?.url
                        ?.takeIf { it.isNotBlank() }
                        ?: info.thumbnails.lastOrNull()?.url?.takeIf { it.isNotBlank() }
                }
                resolvedThumb?.let { thumb -> onThumbnailResolved?.invoke(thumb) }

                val candidates = buildOrderedAudioCandidates(info, audioQuality)
                if (candidates.isEmpty()) {
                    lastError = IllegalStateException("No downloadable audio stream available for this song.")
                    continue
                }

                for (stream in candidates.take(4)) {
                    val ext = stream.format?.suffix?.lowercase(Locale.US)?.ifBlank { "m4a" } ?: "m4a"
                    val outFile = uniqueFile(dir, safeName, ext)
                    val tempFile = File(dir, ".${outFile.name}.part")
                    val startTimeMs = System.currentTimeMillis()
                    val lastEmitMs = AtomicLong(0L)

                    try {
                        val probedTotal = FastChunkDownloader.probeRangeSupport(stream.content, cookie)
                        val fastSucceeded = if (probedTotal >= MIN_CHUNKED_FILE_BYTES) {
                            FastChunkDownloader.downloadFast(
                                url = stream.content,
                                outFile = tempFile,
                                totalBytes = probedTotal,
                                threads = FastChunkDownloader.DEFAULT_THREADS,
                                chunkSize = FastChunkDownloader.optimalChunkSize(probedTotal),
                                cookie = cookie,
                                processId = processId,
                                onBytesProgress = { downloadedBytes, totalBytes, _ ->
                                    val now = System.currentTimeMillis()
                                    val prev = lastEmitMs.get()
                                    if (now - prev >= 120L && lastEmitMs.compareAndSet(prev, now)) {
                                        val elapsedSec = ((now - startTimeMs) / 1000.0).coerceAtLeast(0.1)
                                        val bytesPerSec = downloadedBytes / elapsedSec
                                        val percent = ((downloadedBytes * 100f) / totalBytes).coerceIn(0f, 99.5f)
                                        val eta = if (bytesPerSec > 0.0) {
                                            ((totalBytes - downloadedBytes) / bytesPerSec).toLong().coerceAtLeast(0L)
                                        } else {
                                            -1L
                                        }
                                        onProgress(
                                            ProgressSnapshot(
                                                progressPercent = percent,
                                                etaSeconds = eta,
                                                statusLine = "Downloading ${ext.uppercase(Locale.US)}...",
                                                speedLabel = formatSpeed(bytesPerSec),
                                                totalSizeLabel = formatBytes(totalBytes)
                                            )
                                        )
                                    }
                                }
                            )
                        } else {
                            false
                        }

                        if (!fastSucceeded) {
                            val request = Request.Builder()
                                .url(stream.content)
                                .header("User-Agent", USER_AGENT)
                                .header("Referer", "https://www.youtube.com/")
                                .apply {
                                    cookie?.let { header("Cookie", it) }
                                }
                                .build()

                            val call = client.newCall(request)
                            activeCalls[processId] = call
                            call.execute().use { response ->
                                if (!response.isSuccessful) {
                                    throw IllegalStateException("Download failed (HTTP ${response.code})")
                                }
                                val body = response.body ?: throw IllegalStateException("Empty response stream")
                                val totalBytes = body.contentLength()
                                var downloadedBytes = 0L

                                body.byteStream().use { input ->
                                    FileOutputStream(tempFile).use { output ->
                                        val buffer = ByteArray(FastChunkDownloader.READ_BUFFER_SIZE_BYTES)
                                        var bytesRead: Int
                                        while (input.read(buffer).also { bytesRead = it } != -1) {
                                            output.write(buffer, 0, bytesRead)
                                            downloadedBytes += bytesRead

                                            val now = System.currentTimeMillis()
                                            val prev = lastEmitMs.get()
                                            if (now - prev >= 120L && lastEmitMs.compareAndSet(prev, now)) {
                                                val elapsedSec = ((now - startTimeMs) / 1000.0).coerceAtLeast(0.1)
                                                val bytesPerSec = downloadedBytes / elapsedSec
                                                val percent = if (totalBytes > 0L) {
                                                    ((downloadedBytes * 100f) / totalBytes).coerceIn(0f, 99.5f)
                                                } else {
                                                    0f
                                                }
                                                val eta = if (totalBytes > 0L && bytesPerSec > 0.0) {
                                                    ((totalBytes - downloadedBytes) / bytesPerSec).toLong().coerceAtLeast(0L)
                                                } else {
                                                    -1L
                                                }
                                                onProgress(
                                                    ProgressSnapshot(
                                                        progressPercent = percent,
                                                        etaSeconds = eta,
                                                        statusLine = "Downloading ${ext.uppercase(Locale.US)}...",
                                                        speedLabel = formatSpeed(bytesPerSec),
                                                        totalSizeLabel = if (totalBytes > 0L) {
                                                            formatBytes(totalBytes)
                                                        } else {
                                                            formatBytes(downloadedBytes)
                                                        }
                                                    )
                                                )
                                            }
                                        }
                                        output.flush()
                                    }
                                }
                                if (totalBytes > 0L && downloadedBytes != totalBytes) {
                                    throw IllegalStateException("Incomplete audio download ($downloadedBytes/$totalBytes)")
                                }
                            }
                        }

                        if (!tempFile.exists() || tempFile.length() <= 0L) {
                            throw IllegalStateException("Downloaded file is empty")
                        }
                        if (!tempFile.renameTo(outFile)) {
                            tempFile.copyTo(outFile, overwrite = true)
                            tempFile.delete()
                        }

                        // Persist companion local cover art so Downloads always displays artwork offline too
                        val localArtFile = saveCompanionArtwork(resolvedThumb, outFile, cookie)
                        if (localArtFile != null) {
                            onThumbnailResolved?.invoke(localArtFile.absolutePath)
                        }

                        onProgress(
                            ProgressSnapshot(
                                progressPercent = 100f,
                                etaSeconds = 0L,
                                statusLine = "Saved (${audioQuality.label})",
                                speedLabel = "",
                                totalSizeLabel = formatBytes(outFile.length())
                            )
                        )
                        notifyMediaScanner(outFile)
                        return@runCatching outFile
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        if (tempFile.exists()) tempFile.delete()
                        throw e
                    } catch (t: Throwable) {
                        if (tempFile.exists()) tempFile.delete()
                        lastError = t
                    } finally {
                        activeCalls.remove(processId)
                        FastChunkDownloader.cancel(processId)
                    }
                }
                if (extractAttempt == 0) {
                    kotlinx.coroutines.delay(500L)
                }
            }
            throw (lastError ?: IllegalStateException("Could not download audio stream"))
        }
    }

    private fun buildOrderedAudioCandidates(
        info: StreamInfo,
        audioQuality: AudioQualityPreset
    ): List<AudioStream> {
        val all = info.audioStreams.filter { it.content.isNotBlank() }
        if (all.isEmpty()) return emptyList()
        val m4a = all.filter { it.format?.suffix.equals("m4a", ignoreCase = true) }
        val other = all.filterNot { it.format?.suffix.equals("m4a", ignoreCase = true) }
        val orderedM4a = when (audioQuality) {
            AudioQualityPreset.HIGH -> m4a.sortedByDescending { it.averageBitrate }
            AudioQualityPreset.MEDIUM -> m4a.sortedBy { kotlin.math.abs(it.averageBitrate - 128) }
            AudioQualityPreset.LOW -> m4a.sortedBy { it.averageBitrate }
        }
        val orderedOther = when (audioQuality) {
            AudioQualityPreset.HIGH -> other.sortedByDescending { it.averageBitrate }
            AudioQualityPreset.MEDIUM -> other.sortedBy { kotlin.math.abs(it.averageBitrate - 128) }
            AudioQualityPreset.LOW -> other.sortedBy { it.averageBitrate }
        }
        return (orderedM4a + orderedOther).distinctBy { it.content }
    }

    private fun saveCompanionArtwork(
        thumbnailUrl: String?,
        audioFile: File,
        cookie: String?
    ): File? {
        if (thumbnailUrl.isNullOrBlank()) return null
        if (!thumbnailUrl.startsWith("http", ignoreCase = true)) {
            val existing = File(thumbnailUrl.removePrefix("file://"))
            return if (existing.exists() && existing.length() > 0L) existing else null
        }
        return runCatching {
            val artDir = File(audioFile.parentFile ?: return null, ARTWORK_CACHE_DIR).apply {
                if (!exists()) mkdirs()
            }
            val artFile = File(artDir, "${audioFile.nameWithoutExtension}.jpg")
            if (artFile.exists() && artFile.length() > 1024L) return@runCatching artFile
            val req = Request.Builder()
                .url(thumbnailUrl)
                .header("User-Agent", USER_AGENT)
                .apply {
                    cookie?.let { header("Cookie", it) }
                }
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@runCatching null
                val body = res.body ?: return@runCatching null
                body.byteStream().use { input ->
                    FileOutputStream(artFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
            }
            if (artFile.exists() && artFile.length() > 0L) artFile else null
        }.getOrNull()
    }

    suspend fun scanMediaDirectory(): List<LocalMediaFile> = withContext(Dispatchers.IO) {
        val supportedExtensions = setOf("mp4", "mkv", "webm", "mov", "mp3", "m4a", "opus", "aac", "wav", "flac")
        val audioExtensions = setOf("mp3", "m4a", "opus", "aac", "wav", "flac")
        val dirs = linkedSetOf<File>().apply {
            add(getDownloadDirectory("downloads"))
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)?.let {
                add(File(it, "downloads"))
            }
            val publicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                DOWNLOAD_FOLDER_NAME
            )
            add(publicDir)
            val legacyPublicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                LEGACY_DOWNLOAD_FOLDER_NAME
            )
            add(legacyPublicDir)
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let {
                add(File(it, DOWNLOAD_FOLDER_NAME))
                add(File(it, LEGACY_DOWNLOAD_FOLDER_NAME))
            }
        }
        val seenPaths = mutableSetOf<String>()
        val results = mutableListOf<LocalMediaFile>()
        dirs.forEach { dir ->
            if (dir.exists() && dir.isDirectory && dir.canRead()) {
                dir.listFiles().orEmpty().forEach { file ->
                    if (file.isFile && !file.name.startsWith(".") && file.length() > 0L) {
                        val ext = file.extension.lowercase(Locale.US)
                        if (ext in supportedExtensions && seenPaths.add(file.absolutePath)) {
                            results.add(
                                LocalMediaFile(
                                    absolutePath = file.absolutePath,
                                    displayName = file.nameWithoutExtension,
                                    extension = ext.uppercase(Locale.US),
                                    sizeBytes = file.length(),
                                    lastModifiedMs = file.lastModified(),
                                    isAudio = ext in audioExtensions
                                )
                            )
                        }
                    }
                }
            }
        }
        results.sortedByDescending { it.lastModifiedMs }
    }

    suspend fun downloadStream(
        streamUrl: String,
        title: String,
        extension: String,
        processId: String,
        onProgress: (ProgressSnapshot) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = getDownloadDirectory()
            if (!dir.exists()) dir.mkdirs()

            val safeName = sanitizeFileName(title).ifBlank { "media_$processId" }
            val ext = extension.lowercase(Locale.US).trimStart('.').ifBlank { "m4a" }
            val targetFile = uniqueFile(dir, safeName, ext)
            val tempFile = File(dir, ".${targetFile.name}.part")

            val cookie = YouTubeAuthStore.getCookies(context)
            val startTimeMs = System.currentTimeMillis()
            val lastEmitMs = AtomicLong(0L)
            val probedTotal = FastChunkDownloader.probeRangeSupport(streamUrl, cookie)

            try {
                val fastSucceeded = if (probedTotal >= MIN_CHUNKED_FILE_BYTES) {
                    FastChunkDownloader.downloadFast(
                        url = streamUrl,
                        outFile = tempFile,
                        totalBytes = probedTotal,
                        threads = FastChunkDownloader.DEFAULT_THREADS,
                        chunkSize = FastChunkDownloader.optimalChunkSize(probedTotal),
                        cookie = cookie,
                        processId = processId,
                        onBytesProgress = { downloadedBytes, totalBytes, _ ->
                            val now = System.currentTimeMillis()
                            val prev = lastEmitMs.get()
                            if (now - prev >= 200L && lastEmitMs.compareAndSet(prev, now)) {
                                val elapsedSec = ((now - startTimeMs) / 1000.0).coerceAtLeast(0.1)
                                val bytesPerSec = downloadedBytes / elapsedSec
                                val percent = ((downloadedBytes * 100f) / totalBytes).coerceIn(0f, 99.5f)
                                val eta = if (bytesPerSec > 0.0) {
                                    ((totalBytes - downloadedBytes) / bytesPerSec).toLong().coerceAtLeast(0L)
                                } else {
                                    -1L
                                }
                                onProgress(
                                    ProgressSnapshot(
                                        progressPercent = percent,
                                        etaSeconds = eta,
                                        statusLine = "Fast downloading ${ext.uppercase(Locale.US)}...",
                                        speedLabel = formatSpeed(bytesPerSec),
                                        totalSizeLabel = formatBytes(totalBytes)
                                    )
                                )
                            }
                        }
                    )
                } else {
                    false
                }

                if (!fastSucceeded) {
                    val request = Request.Builder()
                        .url(streamUrl)
                        .header("User-Agent", USER_AGENT)
                        .apply {
                            cookie?.let { header("Cookie", it) }
                        }
                        .build()

                    val call = client.newCall(request)
                    activeCalls[processId] = call
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Download failed (HTTP ${response.code})")
                        }
                        val body = response.body ?: throw IllegalStateException("Empty response stream")
                        val totalBytes = body.contentLength()
                        var downloadedBytes = 0L

                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(FastChunkDownloader.READ_BUFFER_SIZE_BYTES)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    output.write(buffer, 0, read)
                                    downloadedBytes += read

                                    val now = System.currentTimeMillis()
                                    val prev = lastEmitMs.get()
                                    if (now - prev >= 200L && lastEmitMs.compareAndSet(prev, now)) {
                                        val elapsedSec = ((now - startTimeMs) / 1000.0).coerceAtLeast(0.1)
                                        val bytesPerSec = downloadedBytes / elapsedSec
                                        val percent = if (totalBytes > 0L) {
                                            ((downloadedBytes * 100f) / totalBytes).coerceIn(0f, 99.5f)
                                        } else {
                                            0f
                                        }
                                        val eta = if (totalBytes > 0L && bytesPerSec > 0.0) {
                                            ((totalBytes - downloadedBytes) / bytesPerSec).toLong().coerceAtLeast(0L)
                                        } else {
                                            -1L
                                        }
                                        onProgress(
                                            ProgressSnapshot(
                                                progressPercent = percent,
                                                etaSeconds = eta,
                                                statusLine = "Downloading ${ext.uppercase(Locale.US)}...",
                                                speedLabel = formatSpeed(bytesPerSec),
                                                totalSizeLabel = if (totalBytes > 0L) {
                                                    formatBytes(totalBytes)
                                                } else {
                                                    formatBytes(downloadedBytes)
                                                }
                                            )
                                        )
                                    }
                                }
                                output.flush()
                            }
                        }
                    }
                }

                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(
                    ProgressSnapshot(
                        progressPercent = 100f,
                        etaSeconds = 0L,
                        statusLine = "Saved",
                        speedLabel = "",
                        totalSizeLabel = formatBytes(targetFile.length())
                    )
                )
                notifyMediaScanner(targetFile)
                targetFile
            } catch (t: Throwable) {
                if (tempFile.exists()) tempFile.delete()
                throw t
            } finally {
                activeCalls.remove(processId)
                FastChunkDownloader.cancel(processId)
            }
        }
    }

    fun cancelDownload(processId: String): Boolean {
        val cancelledChunk = FastChunkDownloader.cancel(processId)
        val call = activeCalls.remove(processId)
        call?.cancel()
        return cancelledChunk || call != null
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(INVALID_FILE_CHARS_REGEX, "_")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .take(100)
    }

    private fun uniqueFile(dir: File, baseName: String, ext: String): File {
        var candidate = File(dir, "$baseName.$ext")
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "$baseName ($counter).$ext")
            counter++
        }
        return candidate
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format(Locale.US, "%.0f KB", bytes / 1_024.0)
        else -> "$bytes B"
    }

    private fun formatSpeed(bytesPerSec: Double): String = when {
        bytesPerSec >= 1_048_576.0 -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / 1_048_576.0)
        bytesPerSec >= 1_024.0 -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1_024.0)
        else -> String.format(Locale.US, "%.0f B/s", bytesPerSec)
    }

    private fun notifyMediaScanner(file: File) {
        runCatching {
            MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                null,
                null
            )
        }
    }

    companion object {
        const val DOWNLOAD_FOLDER_NAME = "Tubexd"
        const val ARTWORK_CACHE_DIR = ".artwork"
        private const val LEGACY_DOWNLOAD_FOLDER_NAME = "MyYTApp"
        private const val USER_AGENT = DEFAULT_DOWNLOAD_USER_AGENT

        fun findCompanionArtwork(audioFilePath: String?): File? {
            if (audioFilePath.isNullOrBlank()) return null
            val audioFile = File(audioFilePath)
            val parent = audioFile.parentFile ?: return null
            val artFile = File(File(parent, ARTWORK_CACHE_DIR), "${audioFile.nameWithoutExtension}.jpg")
            return if (artFile.exists() && artFile.length() > 0L) artFile else null
        }
    }
}
