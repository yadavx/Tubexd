package com.example.engine

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.util.Log
import com.example.data.model.AudioQualityPreset
import com.example.data.model.EngineStatus
import com.example.data.model.LocalMediaFile
import com.example.data.model.ProgressSnapshot
import com.example.data.model.StreamMetadata
import com.example.data.model.VideoQualityPreset
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class YtDlpEngine(private val context: Context) {

    private val _status = MutableStateFlow<EngineStatus>(EngineStatus.Initializing)
    val status: StateFlow<EngineStatus> = _status.asStateFlow()

    @Volatile
    private var initialized = false

    @Volatile
    private var aria2Initialized = false

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (initialized) return@withContext
        _status.value = EngineStatus.Initializing
        try {
            YoutubeDL.getInstance().init(context)
            var ffmpegReady = false
            try {
                FFmpeg.getInstance().init(context)
                ffmpegReady = true
            } catch (e: YoutubeDLException) {
                Log.e(TAG, "FFmpeg init failed", e)
            }
            var aria2Ready = false
            try {
                Aria2c.getInstance().init(context)
                aria2Ready = true
            } catch (e: YoutubeDLException) {
                Log.e(TAG, "Aria2c init failed — will fall back to -N 4 fragments", e)
            } catch (t: Throwable) {
                Log.e(TAG, "Aria2c unexpected init error — will fall back to -N 4 fragments", t)
            }
            aria2Initialized = aria2Ready
            val version = runCatching {
                YoutubeDL.getInstance().version(context)
            }.getOrNull().orEmpty().ifBlank { "bundled" }
            initialized = true
            _status.value = EngineStatus.Ready(
                ytDlpVersion = version,
                ffmpegReady = ffmpegReady,
                aria2Ready = aria2Ready
            )
            Log.d(TAG, "YoutubeDL initialized ($version), ffmpegReady=$ffmpegReady, aria2Ready=$aria2Ready")
        } catch (e: YoutubeDLException) {
            Log.e(TAG, "YoutubeDL init failed", e)
            _status.value = EngineStatus.Error(
                e.message ?: "Failed to initialize yt-dlp engine"
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Unexpected init error", t)
            _status.value = EngineStatus.Error(
                t.message ?: "Unexpected engine initialization error"
            )
        }
    }

    suspend fun ensureInitialized(): Boolean {
        if (!initialized) initialize()
        return initialized
    }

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

    /**
     * Scans the actual MyYTApp directory (both public Downloads/MyYTApp and app-specific fallback)
     * for completed media files stored on disk.
     */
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
                        val ext = file.extension.lowercase()
                        if (ext in supportedExtensions && seenPaths.add(file.absolutePath)) {
                            results.add(
                                LocalMediaFile(
                                    absolutePath = file.absolutePath,
                                    displayName = file.nameWithoutExtension,
                                    extension = ext.uppercase(),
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

    /**
     * Resolves direct playable stream URL + metadata via youtubedl-android getInfo()
     * with fast socket timeout and warning suppression.
     */
    suspend fun fetchStreamInfo(
        videoUrl: String,
        preferAudio: Boolean = false
    ): Result<StreamMetadata> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!ensureInitialized()) {
                    throw IllegalStateException("Media engine is not ready yet.")
                }
                val request = YoutubeDLRequest(videoUrl).apply {
                    applyCookiesIfAvailable(this)
                    addOption(
                        "-f",
                        if (preferAudio) {
                            "bestaudio[ext=m4a]/best[ext=mp4]/best"
                        } else {
                            "best[ext=mp4]/best"
                        }
                    )
                    addOption("--no-playlist")
                    addOption("--no-warnings")
                    addOption("--socket-timeout", "10")
                }
                val streamInfo = YoutubeDL.getInstance().getInfo(request)
                val directPlayUrl = streamInfo.url
                val title = streamInfo.title ?: "Untitled Video"
                val thumbnail = streamInfo.thumbnail
                val id = streamInfo.id ?: videoUrl.hashCode().toString()
                StreamMetadata(
                    id = id,
                    sourceUrl = streamInfo.webpageUrl ?: videoUrl,
                    directPlayUrl = directPlayUrl,
                    title = title,
                    uploader = streamInfo.uploader ?: "Creator",
                    thumbnailUrl = thumbnail,
                    durationSec = streamInfo.duration.toLong().coerceAtLeast(0L),
                    viewCount = streamInfo.viewCount?.toLongOrNull() ?: 0L,
                    description = streamInfo.description.orEmpty(),
                    isAudioOnly = preferAudio,
                    extractor = streamInfo.extractor
                )
            }
        }

    /**
     * Fast direct stream URL resolver for instant audio/video playback.
     */
    suspend fun fetchFastStreamUrl(
        videoUrl: String,
        preferAudio: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!ensureInitialized()) {
                throw IllegalStateException("Media engine is not ready yet.")
            }
            val request = YoutubeDLRequest(videoUrl).apply {
                applyCookiesIfAvailable(this)
                addOption(
                    "-f",
                    if (preferAudio) {
                        "bestaudio[ext=m4a]/best[ext=mp4]/best"
                    } else {
                        "best[ext=mp4]/best"
                    }
                )
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("--socket-timeout", "10")
            }
            YoutubeDL.getInstance().getInfo(request).url
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("No fast playable stream URL returned.")
        }
    }

    /**
     * Performs real YouTube search via yt-dlp ytsearch flat-playlist JSON dump.
     */
    suspend fun searchVideos(query: String, limit: Int = 50): Result<List<StreamMetadata>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!ensureInitialized()) {
                    throw IllegalStateException("Media engine is not ready yet.")
                }
                val cleanQuery = query.trim()
                val request = YoutubeDLRequest("ytsearch$limit:$cleanQuery").apply {
                    applyCookiesIfAvailable(this)
                    addOption("--flat-playlist")
                    addOption("--dump-json")
                    addOption("--no-warnings")
                    addOption("--ignore-errors")
                }
                val response = YoutubeDL.getInstance().execute(request, "search_${System.nanoTime()}")
                val out = response.out.orEmpty()
                val results = mutableListOf<StreamMetadata>()
                out.lineSequence()
                    .map { it.trim() }
                    .filter { it.startsWith("{") && it.endsWith("}") }
                    .forEach { jsonLine ->
                        runCatching {
                            val obj = JSONObject(jsonLine)
                            val id = obj.optString("id").ifBlank { return@runCatching }
                            val rawUrl = obj.optString("url")
                            val webpageUrl = when {
                                rawUrl.startsWith("http") -> rawUrl
                                id.length == 11 -> "https://www.youtube.com/watch?v=$id"
                                else -> obj.optString("webpage_url").ifBlank { "https://www.youtube.com/watch?v=$id" }
                            }
                            val title = obj.optString("title").ifBlank { "Untitled Video" }
                            val uploader = obj.optString("channel")
                                .ifBlank { obj.optString("uploader") }
                                .ifBlank { "YouTube Creator" }
                            val duration = obj.optDouble("duration", 0.0).toLong().coerceAtLeast(0L)
                            val viewCount = obj.optLong("view_count", 0L).coerceAtLeast(0L)
                            val thumb = extractBestThumbnail(obj, id)
                            results.add(
                                StreamMetadata(
                                    id = id,
                                    sourceUrl = webpageUrl,
                                    title = title,
                                    uploader = uploader,
                                    thumbnailUrl = thumb,
                                    durationSec = duration,
                                    viewCount = viewCount
                                )
                            )
                        }
                    }
                results
            }
        }

    /**
     * Fast downloader supporting "mp4", "mp4_720p_small", "mp3", and "m4a" with either
     * multi-connection Aria2c (libaria2c.so) or 4 concurrent fragments (-N 4).
     */
    suspend fun downloadFast(
        videoUrl: String,
        downloadDir: File = getDownloadDirectory(),
        mode: String, // "mp4", "mp4_720p_small", "mp3", "m4a"
        useAria2: Boolean,
        processId: String,
        videoQualitySelector: String = VideoQualityPreset.BEST.formatSelector,
        videoSortSelector: String? = null,
        audioQuality: AudioQualityPreset = AudioQualityPreset.BEST,
        embedThumbnail: Boolean = true,
        onProgress: (ProgressSnapshot) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!ensureInitialized()) {
                throw IllegalStateException("Media engine is not ready yet.")
            }
            if (!downloadDir.exists()) downloadDir.mkdirs()
            val beforeSnapshot = snapshotFiles(downloadDir)
            val marker = "__SV_FILE__:"
            val effectiveAria2 = useAria2 && aria2Initialized

            val request = YoutubeDLRequest(videoUrl).apply {
                applyCookiesIfAvailable(this)
                when (mode.lowercase()) {
                    "mp3" -> {
                        addOption("-x")
                        addOption("--audio-format", "mp3")
                        addOption("--audio-quality", audioQuality.ytDlpValue)
                        if (embedThumbnail) {
                            addOption("--embed-thumbnail")
                        }
                        addOption("--add-metadata")
                    }

                    "m4a" -> {
                        addOption("-f", "bestaudio[ext=m4a]/bestaudio")
                        addOption("--add-metadata")
                    }

                    "mp4_720p_small" -> {
                        addOption("-S", videoSortSelector ?: "res:720,vcodec:vp9,acodec:aac")
                        addOption("--merge-output-format", "mp4")
                    }

                    else -> {
                        if (!videoSortSelector.isNullOrBlank()) {
                            addOption("-S", videoSortSelector)
                        } else {
                            addOption("-f", videoQualitySelector)
                        }
                        addOption("--merge-output-format", "mp4")
                    }
                }
                if (effectiveAria2) {
                    addOption("--downloader", "libaria2c.so")
                } else {
                    addOption("-N", "4") // 4 concurrent fragments (avoids YouTube throttling)
                }
                addOption("--no-playlist")
                addOption("--no-mtime")
                addOption("--print", "after_move:${marker}%(filepath)s")
                addOption("-o", "${downloadDir.absolutePath}/%(title).120s.%(ext)s")
            }

            val defaultLine = when (mode.lowercase()) {
                "mp3" -> if (effectiveAria2) "Extracting MP3 (Aria2c)..." else "Extracting MP3 (4x)..."
                "m4a" -> if (effectiveAria2) "Downloading M4A (Aria2c)..." else "Downloading M4A (4x)..."
                "mp4_720p_small" -> if (effectiveAria2) "Downloading 720p Small MP4 (Aria2c)..." else "Downloading 720p Small MP4 (4x)..."
                else -> if (effectiveAria2) "Downloading MP4 (Aria2c)..." else "Downloading MP4 (4x)..."
            }

            val response = YoutubeDL.getInstance().execute(request, processId) { progress, etaInSeconds, line ->
                val safeProgress = progress.coerceIn(0f, 100f)
                val rawLine = line.orEmpty()
                val (speed, totalSize) = parseTelemetry(rawLine)
                Log.d("DL_FAST", "[$mode | aria2=$effectiveAria2] $safeProgress% | ETA: ${etaInSeconds}s")
                onProgress(
                    ProgressSnapshot(
                        progressPercent = safeProgress,
                        etaSeconds = etaInSeconds,
                        statusLine = rawLine.ifBlank { defaultLine },
                        speedLabel = speed,
                        totalSizeLabel = totalSize
                    )
                )
            }

            val outputFile = resolveDownloadedFile(
                stdout = response.out.orEmpty(),
                marker = marker,
                downloadDir = downloadDir,
                beforeSnapshot = beforeSnapshot
            ) ?: throw IllegalStateException("Download completed but output file could not be located.")

            notifyMediaScanner(outputFile)
            outputFile
        }
    }

    /**
     * Downloads video (MP4) using downloadFast with Aria2c or -N 4 fragments.
     */
    suspend fun downloadVideo(
        videoUrl: String,
        processId: String,
        qualityPreset: VideoQualityPreset,
        useAria2: Boolean = true,
        onProgress: (ProgressSnapshot) -> Unit
    ): Result<File> = downloadFast(
        videoUrl = videoUrl,
        mode = if (qualityPreset == VideoQualityPreset.MP4_720P_SMALL) "mp4_720p_small" else "mp4",
        useAria2 = useAria2,
        processId = processId,
        videoQualitySelector = qualityPreset.formatSelector,
        videoSortSelector = qualityPreset.sortSelector,
        onProgress = onProgress
    )

    /**
     * Extracts audio as MP3 with optional embedded thumbnail using downloadFast.
     */
    suspend fun downloadAudioMp3(
        videoUrl: String,
        processId: String,
        qualityPreset: AudioQualityPreset,
        embedThumbnail: Boolean,
        useAria2: Boolean = true,
        onProgress: (ProgressSnapshot) -> Unit
    ): Result<File> = downloadFast(
        videoUrl = videoUrl,
        mode = "mp3",
        useAria2 = useAria2,
        processId = processId,
        audioQuality = qualityPreset,
        embedThumbnail = embedThumbnail,
        onProgress = onProgress
    )

    /**
     * Fast direct M4A audio download without MP3 re-encoding overhead.
     */
    suspend fun downloadAudioM4a(
        videoUrl: String,
        processId: String,
        useAria2: Boolean = true,
        onProgress: (ProgressSnapshot) -> Unit
    ): Result<File> = downloadFast(
        videoUrl = videoUrl,
        mode = "m4a",
        useAria2 = useAria2,
        processId = processId,
        onProgress = onProgress
    )

    fun cancelDownload(processId: String): Boolean {
        return runCatching {
            YoutubeDL.getInstance().destroyProcessById(processId)
        }.getOrDefault(false)
    }

    suspend fun updateEngine(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!ensureInitialized()) {
                throw IllegalStateException("Engine not initialized")
            }
            val status = YoutubeDL.getInstance().updateYoutubeDL(context)
            val version = runCatching { YoutubeDL.getInstance().version(context) }.getOrNull().orEmpty()
            val current = _status.value
            val ffmpegReady = if (current is EngineStatus.Ready) current.ffmpegReady else true
            val aria2Ready = if (current is EngineStatus.Ready) current.aria2Ready else aria2Initialized
            if (version.isNotBlank()) {
                _status.value = EngineStatus.Ready(
                    ytDlpVersion = version,
                    ffmpegReady = ffmpegReady,
                    aria2Ready = aria2Ready
                )
            }
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> "Updated yt-dlp to $version"
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp is already up to date ($version)"
                else -> "Update check finished ($version)"
            }
        }
    }

    private fun extractBestThumbnail(obj: JSONObject, videoId: String): String? {
        val direct = obj.optString("thumbnail")
        if (direct.startsWith("http")) return direct
        val thumbs = obj.optJSONArray("thumbnails")
        if (thumbs != null && thumbs.length() > 0) {
            val last = thumbs.optJSONObject(thumbs.length() - 1)
            val url = last?.optString("url").orEmpty()
            if (url.startsWith("http")) return url
        }
        return if (videoId.length == 11) {
            "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        } else null
    }

    private fun snapshotFiles(dir: File): Set<String> {
        return dir.listFiles()?.map { "${it.absolutePath}:${it.lastModified()}" }?.toSet() ?: emptySet()
    }

    private fun resolveDownloadedFile(
        stdout: String,
        marker: String,
        downloadDir: File,
        beforeSnapshot: Set<String>
    ): File? {
        stdout.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith(marker) }
            .map { it.removePrefix(marker).trim() }
            .map { File(it) }
            .lastOrNull { it.exists() && it.isFile }
            ?.let { return it }

        val candidates = downloadDir.listFiles()
            ?.filter { it.isFile && !it.name.startsWith(".") }
            ?.filter { !beforeSnapshot.contains("${it.absolutePath}:${it.lastModified()}") }
            ?.sortedByDescending { it.lastModified() }
        return candidates?.firstOrNull()
    }

    private fun applyCookiesIfAvailable(request: YoutubeDLRequest) {
        val cookieFile = YouTubeCookieManager.getExistingCookieFile(context)
        if (cookieFile != null) {
            request.addOption("--cookies", cookieFile.absolutePath)
            Log.d(TAG, "Attached cookies.txt to yt-dlp request")
        }
    }

    private fun parseTelemetry(line: String): Pair<String, String> {
        val speed = speedRegex.find(line)?.groupValues?.getOrNull(1).orEmpty()
        val size = totalSizeRegex.find(line)?.groupValues?.getOrNull(1).orEmpty()
        return speed to size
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
        private const val TAG = "YtDlpEngine"
        const val DOWNLOAD_FOLDER_NAME = "MyYTApp"
        private val speedRegex = Regex("""at\s+([~]?[\d.]+\s*[KMGTP]?i?B/s)""", RegexOption.IGNORE_CASE)
        private val totalSizeRegex = Regex("""of\s+([~]?[\d.]+\s*[KMGTP]?i?B)""", RegexOption.IGNORE_CASE)
    }
}
