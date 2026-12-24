package com.example.engine

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import com.example.data.model.LocalMediaFile
import com.example.data.model.ProgressSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Pure Kotlin + OkHttp streaming media downloader backed by NewPipeExtractor URLs.
 * Zero Python / yt-dlp / FFmpeg / Aria2c binary overhead.
 */
class DirectMediaDownloader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()

    fun getDownloadDirectory(): File {
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            DOWNLOAD_FOLDER_NAME
        )
        if (publicDir.exists() || publicDir.mkdirs()) {
            val probe = File(publicDir, ".sv_write_probe")
            val writable = runCatching {
                probe.writeText("ok")
                probe.delete()
                true
            }.getOrDefault(false)
            if (writable) return publicDir
        }
        val appDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
            DOWNLOAD_FOLDER_NAME
        )
        if (!appDir.exists()) appDir.mkdirs()
        return appDir
    }

    fun getDisplayDownloadPath(): String {
        val dir = getDownloadDirectory()
        return if (dir.absolutePath.contains("Android/data")) {
            "App Downloads/$DOWNLOAD_FOLDER_NAME"
        } else {
            "Downloads/$DOWNLOAD_FOLDER_NAME"
        }
    }

    suspend fun scanMediaDirectory(): List<LocalMediaFile> = withContext(Dispatchers.IO) {
        val supportedExtensions = setOf("mp4", "mkv", "webm", "mov", "mp3", "m4a", "opus", "aac", "wav", "flac")
        val audioExtensions = setOf("mp3", "m4a", "opus", "aac", "wav", "flac")
        val dirs = linkedSetOf<File>().apply {
            add(getDownloadDirectory())
            val publicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                DOWNLOAD_FOLDER_NAME
            )
            add(publicDir)
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let {
                add(File(it, DOWNLOAD_FOLDER_NAME))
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

            val request = Request.Builder()
                .url(streamUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            val call = client.newCall(request)
            activeCalls[processId] = call

            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${response.code})")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response stream")
                    val totalBytes = body.contentLength()
                    val startTimeMs = System.currentTimeMillis()
                    var downloadedBytes = 0L
                    var lastEmitMs = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 200L) {
                                    lastEmitMs = now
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
                }
            } catch (t: Throwable) {
                if (tempFile.exists()) tempFile.delete()
                throw t
            } finally {
                activeCalls.remove(processId)
            }
        }
    }

    fun cancelDownload(processId: String): Boolean {
        val call = activeCalls.remove(processId) ?: return false
        call.cancel()
        return true
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("""[\\/:*?"<>|]"""), " ")
            .replace(Regex("""\s+"""), " ")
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
        const val DOWNLOAD_FOLDER_NAME = "MyYTApp"
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"
    }
}
