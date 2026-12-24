package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.DownloadRequestConfig
import com.example.data.model.DownloadStatus
import com.example.data.model.EngineStatus
import com.example.data.model.FormatType
import com.example.data.model.LocalMediaFile
import com.example.data.model.StreamMetadata
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import com.example.engine.YtDlpEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class MediaRepository(
    private val database: AppDatabase,
    private val engine: YtDlpEngine,
    private val newPipeRepository: NewPipeRepository,
    private val preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val downloadDao = database.downloadDao()
    private val historyDao = database.historyDao()

    val engineStatus: StateFlow<EngineStatus> = engine.status
    val preferencesFlow: Flow<AppPreferences> = preferencesRepository.preferencesFlow
    val allDownloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val activeDownloads: Flow<List<DownloadEntity>> = downloadDao.observeActive()
    val completedDownloads: Flow<List<DownloadEntity>> = downloadDao.observeCompleted()
    val historyFlow: Flow<List<HistoryEntity>> = historyDao.observeHistory()
    val bookmarksFlow: Flow<List<HistoryEntity>> = historyDao.observeBookmarks()

    fun getDisplayDownloadPath(): String = engine.getDisplayDownloadPath()

    suspend fun scanMyYtAppDirectory(): List<LocalMediaFile> = engine.scanMediaDirectory()

    suspend fun deleteLocalFileByPath(absolutePath: String): Boolean {
        return runCatching {
            val file = File(absolutePath)
            !file.exists() || file.delete()
        }.getOrDefault(false)
    }

    suspend fun initEngine() {
        engine.initialize()
    }

    suspend fun updateEngine(): Result<String> = engine.updateEngine()

    suspend fun setThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)

    suspend fun setDefaultVideoQuality(preset: VideoQualityPreset) =
        preferencesRepository.setVideoQuality(preset)

    suspend fun setDefaultAudioQuality(preset: AudioQualityPreset) =
        preferencesRepository.setAudioQuality(preset)

    suspend fun setEmbedThumbnail(embed: Boolean) = preferencesRepository.setEmbedThumbnail(embed)

    suspend fun setUseAria2c(enabled: Boolean) = preferencesRepository.setUseAria2c(enabled)

    private val streamUrlCache = ConcurrentHashMap<String, String>()

    private fun streamCacheKey(urlOrId: String, preferAudio: Boolean): String {
        val videoId = YtMusicRepository.extractVideoId(urlOrId).ifBlank { urlOrId }
        return if (preferAudio) "${videoId}_audio" else "${videoId}_video"
    }

    fun getCachedStreamUrl(urlOrId: String, preferAudio: Boolean): String? =
        streamUrlCache[streamCacheKey(urlOrId, preferAudio)]

    fun invalidateStreamCache(urlOrId: String, preferAudio: Boolean) {
        streamUrlCache.remove(streamCacheKey(urlOrId, preferAudio))
    }

    suspend fun preloadNextStreamUrl(urlOrId: String, preferAudio: Boolean) {
        val key = streamCacheKey(urlOrId, preferAudio)
        if (streamUrlCache.containsKey(key)) return
        resolveDirectStreamUrl(urlOrId, preferAudio = preferAudio, forceRefresh = false)
    }

    suspend fun resolveStream(
        url: String,
        preferAudio: Boolean = false,
        forceRefresh: Boolean = false
    ): Result<StreamMetadata> {
        val cacheKey = streamCacheKey(url, preferAudio)
        if (forceRefresh) {
            streamUrlCache.remove(cacheKey)
        }

        // Fast path: NewPipeExtractor (~300-600ms, no Python subprocess)
        val fastResult = newPipeRepository.resolveFastStream(url, audioOnly = preferAudio)
        val resolved = if (fastResult.isSuccess && !fastResult.getOrNull()?.directPlayUrl.isNullOrBlank()) {
            fastResult
        } else {
            // Reliable fallback: yt-dlp
            engine.fetchStreamInfo(url, preferAudio = preferAudio)
        }

        resolved.getOrNull()?.let { info ->
            info.directPlayUrl?.takeIf { it.isNotBlank() }?.let { direct ->
                streamUrlCache[cacheKey] = direct
                streamUrlCache[streamCacheKey(info.sourceUrl, preferAudio)] = direct
            }
            recordWatchHistory(info)
        }
        return resolved
    }

    suspend fun resolveDirectStreamUrl(
        url: String,
        preferAudio: Boolean = false,
        forceRefresh: Boolean = false
    ): Result<String> {
        val cacheKey = streamCacheKey(url, preferAudio)
        if (!forceRefresh) {
            streamUrlCache[cacheKey]?.let { cached ->
                return Result.success(cached)
            }
        } else {
            streamUrlCache.remove(cacheKey)
        }

        // Fast path: NewPipeExtractor first
        val fastUrl = newPipeRepository.resolveFastStreamUrl(url, audioOnly = preferAudio)
        if (!fastUrl.isNullOrBlank()) {
            streamUrlCache[cacheKey] = fastUrl
            return Result.success(fastUrl)
        }

        // Fallback: yt-dlp
        return engine.fetchFastStreamUrl(url, preferAudio = preferAudio).onSuccess { direct ->
            streamUrlCache[cacheKey] = direct
        }
    }

    suspend fun buildHomeFeed(): HomeFeedData = newPipeRepository.buildHomeFeed()

    suspend fun getKioskPaged(
        kioskId: String,
        page: org.schabi.newpipe.extractor.Page? = null
    ): PagedFeedResult = newPipeRepository.getKioskPaged(kioskId, page)

    suspend fun getTrending(): List<StreamMetadata> = newPipeRepository.getTrending()

    suspend fun getTrendingPaged(page: org.schabi.newpipe.extractor.Page? = null): PagedFeedResult =
        newPipeRepository.getTrendingPaged(page)

    suspend fun getMusicShelfPaged(page: org.schabi.newpipe.extractor.Page? = null): PagedFeedResult =
        newPipeRepository.getMusicKioskPaged(page)

    suspend fun getGamingShelfPaged(page: org.schabi.newpipe.extractor.Page? = null): PagedFeedResult =
        newPipeRepository.getGamingKioskPaged(page)

    suspend fun getMoviesShelfPaged(page: org.schabi.newpipe.extractor.Page? = null): PagedFeedResult =
        newPipeRepository.getMoviesKioskPaged(page)

    suspend fun getPodcastsShelfPaged(page: org.schabi.newpipe.extractor.Page? = null): PagedFeedResult =
        newPipeRepository.getPodcastsKioskPaged(page)

    suspend fun getLiveShelfPaged(page: org.schabi.newpipe.extractor.Page? = null): PagedFeedResult =
        newPipeRepository.getLiveKioskPaged(page)

    suspend fun getSearchSuggestions(query: String): List<String> =
        newPipeRepository.getSearchSuggestions(query)

    suspend fun loadChannel(channelUrl: String): Result<ChannelLoadResult> =
        newPipeRepository.loadChannel(channelUrl)

    suspend fun fetchChannelTabPage(
        handler: org.schabi.newpipe.extractor.linkhandler.ListLinkHandler,
        page: org.schabi.newpipe.extractor.Page? = null,
        fallbackUploader: String = "",
        fallbackAvatarUrl: String? = null,
        fallbackChannelUrl: String? = null,
        fallbackVerified: Boolean = false
    ): PagedFeedResult = newPipeRepository.fetchChannelTabPage(
        handler = handler,
        page = page,
        fallbackUploader = fallbackUploader,
        fallbackAvatarUrl = fallbackAvatarUrl,
        fallbackChannelUrl = fallbackChannelUrl,
        fallbackVerified = fallbackVerified
    )

    suspend fun searchVideosPaged(
        query: String,
        page: org.schabi.newpipe.extractor.Page? = null
    ): Result<PagedFeedResult> {
        val fast = newPipeRepository.searchVideosPaged(query, page)
        if (fast.items.isNotEmpty() || page != null) {
            return Result.success(fast)
        }
        return engine.searchVideos(query, limit = 50).map { list ->
            PagedFeedResult(items = list, nextPage = null, hasNextPage = false)
        }
    }

    suspend fun searchVideos(query: String): Result<List<StreamMetadata>> =
        searchVideosPaged(query, null).map { it.items }

    suspend fun recordWatchHistory(metadata: StreamMetadata) {
        val existing = historyDao.getByUrl(metadata.sourceUrl)
        historyDao.upsert(
            HistoryEntity(
                videoUrl = metadata.sourceUrl,
                videoId = metadata.id,
                title = metadata.title,
                uploader = metadata.uploader,
                thumbnailUrl = metadata.thumbnailUrl ?: existing?.thumbnailUrl,
                durationSec = if (metadata.durationSec > 0) metadata.durationSec else existing?.durationSec ?: 0L,
                viewCount = if (metadata.viewCount > 0) metadata.viewCount else existing?.viewCount ?: 0L,
                description = metadata.description.ifBlank { existing?.description.orEmpty() },
                lastPositionMs = existing?.lastPositionMs ?: 0L,
                isBookmarked = existing?.isBookmarked ?: false,
                watchedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleBookmark(metadata: StreamMetadata): Boolean {
        val existing = historyDao.getByUrl(metadata.sourceUrl)
        val next = !(existing?.isBookmarked ?: false)
        if (existing == null) {
            historyDao.upsert(
                HistoryEntity(
                    videoUrl = metadata.sourceUrl,
                    videoId = metadata.id,
                    title = metadata.title,
                    uploader = metadata.uploader,
                    thumbnailUrl = metadata.thumbnailUrl,
                    durationSec = metadata.durationSec,
                    viewCount = metadata.viewCount,
                    description = metadata.description,
                    isBookmarked = true,
                    watchedAt = System.currentTimeMillis()
                )
            )
        } else {
            historyDao.setBookmarked(metadata.sourceUrl, next)
        }
        return next
    }

    suspend fun updateWatchPosition(videoUrl: String, positionMs: Long) {
        if (videoUrl.isNotBlank() && positionMs >= 0L) {
            historyDao.updatePosition(videoUrl, positionMs)
        }
    }

    suspend fun removeHistoryItem(videoUrl: String) = historyDao.deleteByUrl(videoUrl)

    suspend fun clearHistory() = historyDao.clearUnbookmarkedHistory()

    fun enqueueDownload(config: DownloadRequestConfig): String {
        val prefix = if (config.formatType.isAudio) "audio" else "download"
        val processId = "${prefix}_${UUID.randomUUID().toString().take(8)}"
        val qualityLabel = when (config.formatType) {
            FormatType.VIDEO_MP4 -> config.videoQuality.badge
            FormatType.AUDIO_MP3 -> "MP3 ${config.audioQuality.bitrateBadge}"
            FormatType.AUDIO_M4A -> "M4A Fast"
        }
        val accelLabel = if (config.useAria2c) "Aria2c" else "4x"

        val job = scope.launch {
            downloadDao.upsert(
                DownloadEntity(
                    processId = processId,
                    videoUrl = config.metadata.sourceUrl,
                    title = config.metadata.title,
                    uploader = config.metadata.uploader,
                    thumbnailUrl = config.metadata.thumbnailUrl,
                    filePath = null,
                    formatType = config.formatType.name,
                    qualityLabel = qualityLabel,
                    durationSec = config.metadata.durationSec,
                    progressPercent = 0f,
                    etaSeconds = -1L,
                    statusLine = when (config.formatType) {
                        FormatType.AUDIO_MP3 -> "Preparing MP3 ($accelLabel)..."
                        FormatType.AUDIO_M4A -> "Starting fast M4A ($accelLabel)..."
                        FormatType.VIDEO_MP4 -> "Starting MP4 ($accelLabel)..."
                    },
                    status = DownloadStatus.DOWNLOADING.name
                )
            )

            val lastEmit = AtomicLong(0L)
            val onProgress: (com.example.data.model.ProgressSnapshot) -> Unit = { snap ->
                val now = System.currentTimeMillis()
                val prev = lastEmit.get()
                if (snap.progressPercent >= 99.5f || now - prev >= 250L) {
                    lastEmit.set(now)
                    val derivedStatus = if (snap.progressPercent >= 99.5f) {
                        DownloadStatus.PROCESSING.name
                    } else {
                        DownloadStatus.DOWNLOADING.name
                    }
                    scope.launch {
                        downloadDao.updateProgress(
                            processId = processId,
                            progress = snap.progressPercent,
                            eta = snap.etaSeconds,
                            speedLabel = snap.speedLabel,
                            totalSizeLabel = snap.totalSizeLabel,
                            line = snap.statusLine.take(120),
                            status = derivedStatus
                        )
                    }
                }
            }

            try {
                val result = when (config.formatType) {
                    FormatType.VIDEO_MP4 -> engine.downloadVideo(
                        videoUrl = config.metadata.sourceUrl,
                        processId = processId,
                        qualityPreset = config.videoQuality,
                        useAria2 = config.useAria2c,
                        onProgress = onProgress
                    )

                    FormatType.AUDIO_MP3 -> engine.downloadAudioMp3(
                        videoUrl = config.metadata.sourceUrl,
                        processId = processId,
                        qualityPreset = config.audioQuality,
                        embedThumbnail = config.embedThumbnail,
                        useAria2 = config.useAria2c,
                        onProgress = onProgress
                    )

                    FormatType.AUDIO_M4A -> engine.downloadAudioM4a(
                        videoUrl = config.metadata.sourceUrl,
                        processId = processId,
                        useAria2 = config.useAria2c,
                        onProgress = onProgress
                    )
                }

                result.fold(
                    onSuccess = { file ->
                        downloadDao.markCompleted(
                            processId = processId,
                            filePath = file.absolutePath,
                            fileSizeBytes = file.length()
                        )
                    },
                    onFailure = { error ->
                        val existing = downloadDao.getById(processId)
                        if (existing?.status == DownloadStatus.CANCELLED.name) return@fold
                        downloadDao.markEnded(
                            processId = processId,
                            status = DownloadStatus.FAILED.name,
                            errorMessage = error.message ?: "Download failed",
                            statusLine = "Failed"
                        )
                    }
                )
            } catch (_: CancellationException) {
                downloadDao.markEnded(
                    processId = processId,
                    status = DownloadStatus.CANCELLED.name,
                    errorMessage = null,
                    statusLine = "Cancelled"
                )
            } finally {
                activeJobs.remove(processId)
            }
        }
        activeJobs[processId] = job
        return processId
    }

    fun cancelDownload(processId: String) {
        scope.launch {
            downloadDao.markEnded(
                processId = processId,
                status = DownloadStatus.CANCELLED.name,
                errorMessage = null,
                statusLine = "Cancelled"
            )
            engine.cancelDownload(processId)
            activeJobs.remove(processId)?.cancel()
        }
    }

    suspend fun deleteDownload(entity: DownloadEntity, deleteLocalFile: Boolean = true) {
        if (deleteLocalFile && !entity.filePath.isNullOrBlank()) {
            runCatching {
                val file = File(entity.filePath)
                if (file.exists()) file.delete()
            }
        }
        downloadDao.deleteById(entity.processId)
    }
}
