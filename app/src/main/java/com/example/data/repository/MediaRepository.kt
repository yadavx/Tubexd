package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import com.example.data.local.AppDatabase
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.DownloadRequestConfig
import com.example.data.model.DownloadStatus
import com.example.data.model.FormatType
import com.example.data.model.LocalMediaFile
import com.example.data.model.PlayerStyle
import com.example.data.model.StreamMetadata
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import com.example.engine.DirectMediaDownloader
import com.example.player.DownloadNotificationTracker
import com.example.player.MEDIA3_DOWNLOAD_URI_PREFIX
import com.example.player.MusicDownloadManagerHolder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@OptIn(UnstableApi::class)
class MediaRepository(
    private val appContext: Context,
    private val database: AppDatabase,
    private val downloader: DirectMediaDownloader,
    private val newPipeRepository: NewPipeRepository,
    private val preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioDownloadSemaphore = kotlinx.coroutines.sync.Semaphore(3)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val progressPollers = ConcurrentHashMap<String, Job>()

    private val media3DownloadListener = object : DownloadManager.Listener {
        override fun onDownloadChanged(
            downloadManager: DownloadManager,
            download: Download,
            finalException: Exception?
        ) {
            val id = download.request.id
            when (download.state) {
                Download.STATE_QUEUED -> {
                    scope.launch {
                        downloadDao.updateProgress(
                            processId = id,
                            progress = 0f,
                            eta = -1L,
                            speedLabel = "",
                            totalSizeLabel = formatDownloadBytes(download.bytesDownloaded),
                            line = "Queued for download...",
                            status = DownloadStatus.QUEUED.name
                        )
                    }
                }
                Download.STATE_DOWNLOADING -> {
                    startMedia3ProgressPoller(id)
                }
                Download.STATE_COMPLETED -> {
                    progressPollers.remove(id)?.cancel()
                    scope.launch {
                        downloadDao.markCompleted(
                            processId = id,
                            filePath = "$MEDIA3_DOWNLOAD_URI_PREFIX$id",
                            fileSizeBytes = download.bytesDownloaded
                        )
                        downloadDao.getById(id)?.let { completed ->
                            DownloadNotificationTracker.postCompletedNow(appContext, completed)
                        }
                    }
                }
                Download.STATE_FAILED -> {
                    progressPollers.remove(id)?.cancel()
                    scope.launch {
                        val existing = downloadDao.getById(id)
                        if (existing?.status == DownloadStatus.CANCELLED.name) return@launch
                        downloadDao.markEnded(
                            processId = id,
                            status = DownloadStatus.FAILED.name,
                            errorMessage = finalException?.message ?: "Download failed (code ${download.failureReason})",
                            statusLine = "Failed"
                        )
                    }
                }
                Download.STATE_STOPPED -> {
                    progressPollers.remove(id)?.cancel()
                    scope.launch {
                        downloadDao.markEnded(
                            processId = id,
                            status = DownloadStatus.CANCELLED.name,
                            errorMessage = null,
                            statusLine = "Stopped"
                        )
                    }
                }
                Download.STATE_REMOVING -> {
                    progressPollers.remove(id)?.cancel()
                }
                else -> Unit
            }
        }

        override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) {
            val id = download.request.id
            progressPollers.remove(id)?.cancel()
            scope.launch {
                val existing = downloadDao.getById(id)
                if (existing != null && existing.status != DownloadStatus.COMPLETED.name) {
                    downloadDao.markEnded(
                        processId = id,
                        status = DownloadStatus.CANCELLED.name,
                        errorMessage = null,
                        statusLine = "Cancelled"
                    )
                }
            }
        }
    }

    init {
        MusicDownloadManagerHolder.addListener(media3DownloadListener)
    }

    private fun startMedia3ProgressPoller(id: String) {
        if (progressPollers[id]?.isActive == true) return
        progressPollers[id] = scope.launch {
            while (isActive) {
                val dl = MusicDownloadManagerHolder.getDownload(appContext, id) ?: break
                if (dl.state != Download.STATE_DOWNLOADING && dl.state != Download.STATE_QUEUED) break
                val percent = dl.percentDownloaded.takeIf { it >= 0f }?.coerceIn(0f, 99.5f) ?: 0f
                val sizeLabel = if (dl.contentLength > 0L) {
                    formatDownloadBytes(dl.contentLength)
                } else {
                    formatDownloadBytes(dl.bytesDownloaded)
                }
                downloadDao.updateProgress(
                    processId = id,
                    progress = percent,
                    eta = -1L,
                    speedLabel = "",
                    totalSizeLabel = sizeLabel,
                    line = if (percent > 0f) "Downloading ${percent.toInt()}%" else "Downloading audio...",
                    status = DownloadStatus.DOWNLOADING.name
                )
                delay(400L)
            }
            progressPollers.remove(id)
        }
    }

    private fun formatDownloadBytes(bytes: Long): String = when {
        bytes <= 0L -> ""
        bytes >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format(Locale.US, "%.0f KB", bytes / 1_024.0)
        else -> "$bytes B"
    }

    private val downloadDao = database.downloadDao()
    private val historyDao = database.historyDao()

    val preferencesFlow: Flow<AppPreferences> = preferencesRepository.preferencesFlow
    val allDownloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val activeDownloads: Flow<List<DownloadEntity>> = downloadDao.observeActive()
    val completedDownloads: Flow<List<DownloadEntity>> = downloadDao.observeCompleted()
    val historyFlow: Flow<List<HistoryEntity>> = historyDao.observeHistory()
    val bookmarksFlow: Flow<List<HistoryEntity>> = historyDao.observeBookmarks()

    fun getDisplayDownloadPath(): String = downloader.getDisplayDownloadPath()

    suspend fun scanMyYtAppDirectory(): List<LocalMediaFile> = downloader.scanMediaDirectory()

    suspend fun deleteLocalFileByPath(absolutePath: String): Boolean {
        return runCatching {
            val file = File(absolutePath)
            !file.exists() || file.delete()
        }.getOrDefault(false)
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)

    suspend fun setPlayerStyle(style: PlayerStyle) = preferencesRepository.setPlayerStyle(style)

    suspend fun setDefaultVideoQuality(preset: VideoQualityPreset) =
        preferencesRepository.setVideoQuality(preset)

    suspend fun setAudioQuality(preset: AudioQualityPreset) =
        preferencesRepository.setAudioQuality(preset)

    suspend fun setEmbedThumbnail(embed: Boolean) = preferencesRepository.setEmbedThumbnail(embed)

    suspend fun setCrossfadeSeconds(seconds: Int) = preferencesRepository.setCrossfadeSeconds(seconds)

    suspend fun setSkipSilence(enabled: Boolean) = preferencesRepository.setSkipSilence(enabled)

    suspend fun setLiquidGlassEnabled(enabled: Boolean) = preferencesRepository.setLiquidGlassEnabled(enabled)

    val musicSearchHistoryFlow: Flow<List<String>> = preferencesRepository.musicSearchHistoryFlow

    suspend fun addMusicSearchHistory(query: String) = preferencesRepository.addMusicSearchHistory(query)

    suspend fun removeMusicSearchHistory(query: String) = preferencesRepository.removeMusicSearchHistory(query)

    suspend fun clearMusicSearchHistory() = preferencesRepository.clearMusicSearchHistory()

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

    /**
     * Resolves both the playable stream URL AND related songs in one NewPipeExtractor call.
     */
    suspend fun resolveStreamAndRelated(
        url: String,
        preferAudio: Boolean = true,
        forceRefresh: Boolean = false
    ): Result<StreamAndRelated> {
        val cacheKey = streamCacheKey(url, preferAudio)
        if (forceRefresh) {
            streamUrlCache.remove(cacheKey)
        }
        val result = newPipeRepository.resolveStreamAndRelated(url, audioOnly = preferAudio)
        result.getOrNull()?.let { data ->
            data.streamUrl?.takeIf { it.isNotBlank() }?.let { direct ->
                streamUrlCache[cacheKey] = direct
                data.metadata?.sourceUrl?.let { src ->
                    streamUrlCache[streamCacheKey(src, preferAudio)] = direct
                }
            }
            data.metadata?.let { recordWatchHistory(it) }
        }
        return result
    }

    suspend fun fetchRelatedSongsWithNewPipe(videoId: String): List<StreamMetadata> =
        newPipeRepository.fetchRelatedSongsWithNewPipe(videoId)

    suspend fun resolveStream(
        url: String,
        preferAudio: Boolean = true,
        forceRefresh: Boolean = false
    ): Result<StreamMetadata> {
        val cacheKey = streamCacheKey(url, preferAudio)
        if (forceRefresh) {
            streamUrlCache.remove(cacheKey)
        }
        val result = newPipeRepository.resolveFastStream(url, audioOnly = preferAudio)
        result.getOrNull()?.let { info ->
            info.directPlayUrl?.takeIf { it.isNotBlank() }?.let { direct ->
                streamUrlCache[cacheKey] = direct
                streamUrlCache[streamCacheKey(info.sourceUrl, preferAudio)] = direct
            }
            recordWatchHistory(info)
        }
        return result
    }

    suspend fun resolveDirectStreamUrl(
        url: String,
        preferAudio: Boolean = true,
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
        val fastUrl = newPipeRepository.resolveFastStreamUrl(url, audioOnly = preferAudio)
        return if (!fastUrl.isNullOrBlank()) {
            streamUrlCache[cacheKey] = fastUrl
            Result.success(fastUrl)
        } else {
            Result.failure(IllegalStateException("Could not resolve playable stream URL."))
        }
    }

    suspend fun resolveVideoPlaybackStreams(
        url: String
    ): Result<NewPipeRepository.VideoModeStreams> =
        newPipeRepository.resolveVideoPlaybackStreams(url)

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
    ): Result<PagedFeedResult> = Result.success(newPipeRepository.searchVideosPaged(query, page))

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
        val prefix = if (config.formatType.isAudio) "audio" else "video"
        val processId = "${prefix}_${UUID.randomUUID().toString().take(8)}"
        val isAudio = config.formatType.isAudio
        val qualityLabel = if (isAudio) "M4A Audio" else config.videoQuality.badge
        val ext = if (isAudio) "m4a" else "mp4"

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
                    statusLine = "Resolving direct $ext stream...",
                    status = DownloadStatus.DOWNLOADING.name
                )
            )

            val lastEmit = AtomicLong(0L)
            val onProgress: (com.example.data.model.ProgressSnapshot) -> Unit = { snap ->
                val now = System.currentTimeMillis()
                val prev = lastEmit.get()
                if (snap.progressPercent >= 99.5f || now - prev >= 150L) {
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
                if (isAudio) {
                    val videoId = YtMusicRepository.extractVideoId(config.metadata.sourceUrl)
                        .ifBlank { config.metadata.id }
                    audioDownloadSemaphore.acquire()
                    try {
                        downloader.downloadM4aWithNewPipeTracked(
                            videoId = videoId,
                            fileName = config.metadata.title,
                            processId = processId,
                            audioQuality = config.audioQuality,
                            thumbnailUrl = config.metadata.thumbnailUrl,
                            onThumbnailResolved = { resolvedThumb ->
                                scope.launch {
                                    downloadDao.updateThumbnail(processId, resolvedThumb)
                                }
                            },
                            onProgress = onProgress
                        ).fold(
                            onSuccess = { file ->
                                downloadDao.markCompleted(
                                    processId = processId,
                                    filePath = file.absolutePath,
                                    fileSizeBytes = file.length()
                                )
                                downloadDao.getById(processId)?.let { completed ->
                                    DownloadNotificationTracker.postCompletedNow(appContext, completed)
                                }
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
                    } finally {
                        audioDownloadSemaphore.release()
                    }
                } else {
                    val resolvedPair = newPipeRepository.resolveDownloadStreamUrl(
                        videoUrlOrId = config.metadata.sourceUrl,
                        audioOnly = false,
                        maxHeight = config.videoQuality.maxHeight
                    ).getOrElse { err ->
                        throw err
                    }
                    val (resolvedMeta, directUrl) = resolvedPair
                    downloader.downloadStream(
                        streamUrl = directUrl,
                        title = resolvedMeta.title.ifBlank { config.metadata.title },
                        extension = ext,
                        processId = processId,
                        onProgress = onProgress
                    ).fold(
                        onSuccess = { file ->
                            downloadDao.markCompleted(
                                processId = processId,
                                filePath = file.absolutePath,
                                fileSizeBytes = file.length()
                            )
                            downloadDao.getById(processId)?.let { completed ->
                                DownloadNotificationTracker.postCompletedNow(appContext, completed)
                            }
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
                }
            } catch (_: CancellationException) {
                downloadDao.markEnded(
                    processId = processId,
                    status = DownloadStatus.CANCELLED.name,
                    errorMessage = null,
                    statusLine = "Cancelled"
                )
            } catch (t: Throwable) {
                val existing = downloadDao.getById(processId)
                if (existing?.status != DownloadStatus.CANCELLED.name) {
                    downloadDao.markEnded(
                        processId = processId,
                        status = DownloadStatus.FAILED.name,
                        errorMessage = t.message ?: "Download failed",
                        statusLine = "Failed"
                    )
                }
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
            progressPollers.remove(processId)?.cancel()
            if (processId.startsWith("audio_") &&
                MusicDownloadManagerHolder.getDownload(appContext, processId) != null
            ) {
                runCatching { MusicDownloadManagerHolder.removeDownload(appContext, processId) }
            }
            downloader.cancelDownload(processId)
            activeJobs.remove(processId)?.cancel()
        }
    }

    suspend fun deleteDownload(entity: DownloadEntity, deleteLocalFile: Boolean = true) {
        if (deleteLocalFile && !entity.filePath.isNullOrBlank()) {
            if (entity.filePath.startsWith(MEDIA3_DOWNLOAD_URI_PREFIX)) {
                val downloadId = entity.filePath.removePrefix(MEDIA3_DOWNLOAD_URI_PREFIX)
                runCatching { MusicDownloadManagerHolder.removeDownload(appContext, downloadId) }
            } else {
                runCatching {
                    val file = File(entity.filePath)
                    if (file.exists()) file.delete()
                }
            }
        }
        downloadDao.deleteById(entity.processId)
    }
}
