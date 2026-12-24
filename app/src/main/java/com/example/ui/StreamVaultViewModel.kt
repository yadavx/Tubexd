package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MyApp
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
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
import com.example.data.repository.HomeFeedData
import com.example.engine.YouTubeCookieManager
import com.example.player.ExoPlayerController
import com.example.player.PlayerPlaybackState
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination(val label: String) {
    HOME("Discover"),
    DOWNLOADS("Downloads"),
    LIBRARY("Library"),
    SETTINGS("Settings")
}

enum class DownloadFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    VIDEOS("Videos"),
    AUDIO("Audio")
}

data class StreamVaultUiState(
    val currentDestination: AppDestination = AppDestination.HOME,
    val searchQuery: String = "",
    val selectedCategory: String = "Trending",
    val isSearching: Boolean = false,
    val isLoadingHomeFeed: Boolean = false,
    val isResolvingStream: Boolean = false,
    val homeFeed: HomeFeedData = HomeFeedData(),
    val searchResults: List<StreamMetadata> = emptyList(),
    val searchError: String? = null,
    val downloadFilter: DownloadFilter = DownloadFilter.ALL,
    val activeMedia: StreamMetadata? = null,
    val isPlayerExpanded: Boolean = false,
    val isFullscreen: Boolean = false,
    val downloadSheetTarget: StreamMetadata? = null,
    val isResolvingDownloadTarget: Boolean = false,
    val isUpdatingEngine: Boolean = false,
    val isScanningDirectory: Boolean = false,
    val diskFiles: List<LocalMediaFile> = emptyList(),
    val bookmarkedUrls: Set<String> = emptySet(),
    val displayDownloadPath: String = "Downloads/MyYTApp",
    val savedCookieCount: Int = 0
)

class StreamVaultViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MyApp
    private val repository = app.mediaRepository
    val playerController = ExoPlayerController(application)

    private val _uiState = MutableStateFlow(
        StreamVaultUiState(
            displayDownloadPath = repository.getDisplayDownloadPath(),
            savedCookieCount = YouTubeCookieManager.getCookieCount(application)
        )
    )
    val uiState: StateFlow<StreamVaultUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val engineStatus: StateFlow<EngineStatus> = repository.engineStatus

    val preferences: StateFlow<AppPreferences> = repository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppPreferences()
    )

    val allDownloads: StateFlow<List<DownloadEntity>> = repository.allDownloads.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeDownloadCount: StateFlow<Int> = repository.activeDownloads
        .combine(_uiState) { active, _ -> active.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val history: StateFlow<List<HistoryEntity>> = repository.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bookmarks: StateFlow<List<HistoryEntity>> = repository.bookmarksFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val playbackState: StateFlow<PlayerPlaybackState> = playerController.state

    init {
        viewModelScope.launch {
            bookmarks.collect { items ->
                _uiState.update { it.copy(bookmarkedUrls = items.map { b -> b.videoUrl }.toSet()) }
            }
        }
        viewModelScope.launch {
            while (true) {
                if (_uiState.value.activeMedia != null) {
                    playerController.syncProgress()
                }
                delay(400L)
            }
        }
        viewModelScope.launch {
            allDownloads.collect {
                refreshMyYtAppDirectory()
            }
        }
        loadHomeFeed()
    }

    fun loadHomeFeed(forceRefresh: Boolean = false) {
        if (!forceRefresh && !_uiState.value.homeFeed.isEmpty) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHomeFeed = true) }
            val feed = repository.buildHomeFeed()
            _uiState.update {
                it.copy(
                    isLoadingHomeFeed = false,
                    homeFeed = feed
                )
            }
        }
    }

    fun refreshMyYtAppDirectory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningDirectory = true) }
            val files = repository.scanMyYtAppDirectory()
            _uiState.update {
                it.copy(
                    diskFiles = files,
                    isScanningDirectory = false,
                    displayDownloadPath = repository.getDisplayDownloadPath()
                )
            }
        }
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update {
            it.copy(
                currentDestination = destination,
                isPlayerExpanded = false,
                isFullscreen = false
            )
        }
        if (destination == AppDestination.DOWNLOADS) {
            refreshMyYtAppDirectory()
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
    }

    fun clearSearch() {
        _uiState.update {
            it.copy(searchQuery = "", searchResults = emptyList(), searchError = null)
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        if (category == "Trending") {
            viewModelScope.launch {
                _uiState.update { it.copy(isSearching = true, searchError = null) }
                val trending = repository.getTrending()
                if (trending.isNotEmpty()) {
                    _uiState.update {
                        it.copy(isSearching = false, searchResults = trending, searchError = null)
                    }
                } else {
                    performSearch("trending videos india 2026", showInQueryBox = false)
                }
            }
            return
        }
        val query = when (category) {
            "Music" -> "new official music video"
            "Tech" -> "android kotlin material design 3"
            "Podcasts" -> "developer podcast interview"
            "Gaming" -> "gaming highlights 4k"
            "Cinema" -> "short film 4k cinematic"
            else -> category
        }
        performSearch(query, showInQueryBox = false)
    }

    fun submitInput(rawInput: String = _uiState.value.searchQuery) {
        val input = rawInput.trim()
        if (input.isBlank()) return
        if (FormatUtils.looksLikeUrl(input)) {
            val normalized = FormatUtils.normalizeUrl(input)
            playFromUrl(normalized)
        } else {
            performSearch(input, showInQueryBox = true)
        }
    }

    fun handleSharedText(sharedText: String) {
        val url = FormatUtils.extractFirstUrl(sharedText) ?: return
        _uiState.update { it.copy(searchQuery = url, currentDestination = AppDestination.HOME) }
        openDownloadSheetForUrl(url)
    }

    private fun performSearch(query: String, showInQueryBox: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    searchQuery = if (showInQueryBox) query else it.searchQuery,
                    isSearching = true,
                    searchError = null
                )
            }
            val result = repository.searchVideos(query)
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchResults = list,
                            searchError = if (list.isEmpty()) "No videos matched \"$query\"." else null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchError = error.message ?: "Unable to fetch results right now. Try pasting a direct link."
                        )
                    }
                }
            )
        }
    }

    fun playFromUrl(url: String, preview: StreamMetadata? = null, startPositionMs: Long = 0L) {
        val normalized = FormatUtils.normalizeUrl(url)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResolvingStream = true,
                    searchError = null,
                    activeMedia = preview ?: StreamMetadata(
                        id = normalized.hashCode().toString(),
                        sourceUrl = normalized,
                        title = "Resolving stream...",
                        uploader = "StreamVault"
                    ),
                    isPlayerExpanded = true
                )
            }
            val result = repository.resolveStream(normalized)
            result.fold(
                onSuccess = { info ->
                    val streamUrl = info.directPlayUrl
                    if (streamUrl.isNullOrBlank()) {
                        _uiState.update { it.copy(isResolvingStream = false, activeMedia = info) }
                        _events.emit("No direct playable stream URL found — try downloading instead.")
                    } else {
                        _uiState.update {
                            it.copy(
                                isResolvingStream = false,
                                activeMedia = info,
                                isPlayerExpanded = true
                            )
                        }
                        playerController.playRemoteUrl(streamUrl, startPositionMs)
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isResolvingStream = false) }
                    _events.emit(error.message ?: "Failed to resolve stream URL.")
                }
            )
        }
    }

    fun playMetadata(item: StreamMetadata, startPositionMs: Long = 0L) {
        if (!item.localFilePath.isNullOrBlank()) {
            playOfflineMetadata(item, startPositionMs)
        } else {
            playFromUrl(item.sourceUrl, preview = item, startPositionMs = startPositionMs)
        }
    }

    fun playOfflineDownload(entity: DownloadEntity) {
        val path = entity.filePath
        if (path.isNullOrBlank()) {
            _events.tryEmit("File path is missing.")
            return
        }
        val metadata = StreamMetadata(
            id = entity.processId,
            sourceUrl = entity.videoUrl,
            localFilePath = path,
            title = entity.title,
            uploader = entity.uploader,
            thumbnailUrl = entity.thumbnailUrl,
            durationSec = entity.durationSec,
            isAudioOnly = entity.formatType == FormatType.AUDIO_MP3.name,
            fileSizeLabel = if (entity.fileSizeBytes > 0) FormatUtils.formatBytes(entity.fileSizeBytes) else null
        )
        playOfflineMetadata(metadata)
    }

    fun playLocalMediaFile(file: LocalMediaFile) {
        val metadata = StreamMetadata(
            id = file.absolutePath.hashCode().toString(),
            sourceUrl = file.absolutePath,
            localFilePath = file.absolutePath,
            title = file.displayName,
            uploader = "Saved in MyYTApp",
            isAudioOnly = file.isAudio,
            fileSizeLabel = FormatUtils.formatBytes(file.sizeBytes)
        )
        playOfflineMetadata(metadata)
    }

    private fun playOfflineMetadata(item: StreamMetadata, startPositionMs: Long = 0L) {
        val path = item.localFilePath ?: return
        val started = playerController.playLocalFile(path, startPositionMs)
        if (started) {
            _uiState.update {
                it.copy(
                    activeMedia = item,
                    isPlayerExpanded = true,
                    isResolvingStream = false
                )
            }
        } else {
            _events.tryEmit("Downloaded file could not be found on disk.")
        }
    }

    fun playHistoryItem(item: HistoryEntity) {
        playMetadata(
            StreamMetadata(
                id = item.videoId,
                sourceUrl = item.videoUrl,
                title = item.title,
                uploader = item.uploader,
                thumbnailUrl = item.thumbnailUrl,
                durationSec = item.durationSec,
                viewCount = item.viewCount,
                description = item.description
            ),
            startPositionMs = item.lastPositionMs
        )
    }

    fun expandPlayer() {
        if (_uiState.value.activeMedia != null) {
            _uiState.update { it.copy(isPlayerExpanded = true) }
        }
    }

    fun minimizePlayer() {
        persistCurrentPosition()
        _uiState.update { it.copy(isPlayerExpanded = false, isFullscreen = false) }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun closePlayer() {
        persistCurrentPosition()
        playerController.stopAndClear()
        _uiState.update {
            it.copy(
                activeMedia = null,
                isPlayerExpanded = false,
                isFullscreen = false
            )
        }
    }

    private fun persistCurrentPosition() {
        val media = _uiState.value.activeMedia ?: return
        if (media.localFilePath != null) return
        val pos = playerController.state.value.currentPositionMs
        viewModelScope.launch {
            repository.updateWatchPosition(media.sourceUrl, pos)
        }
    }

    fun openDownloadSheet(item: StreamMetadata) {
        _uiState.update { it.copy(downloadSheetTarget = item) }
    }

    fun openDownloadSheetForUrl(url: String) {
        val normalized = FormatUtils.normalizeUrl(url)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResolvingDownloadTarget = true,
                    downloadSheetTarget = StreamMetadata(
                        id = normalized.hashCode().toString(),
                        sourceUrl = normalized,
                        title = "Fetching video info...",
                        uploader = "Analyzing link"
                    )
                )
            }
            val result = repository.resolveStream(normalized)
            result.fold(
                onSuccess = { info ->
                    _uiState.update {
                        it.copy(
                            isResolvingDownloadTarget = false,
                            downloadSheetTarget = info
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isResolvingDownloadTarget = false) }
                    _events.emit(error.message ?: "Could not fetch video metadata.")
                }
            )
        }
    }

    fun dismissDownloadSheet() {
        _uiState.update { it.copy(downloadSheetTarget = null, isResolvingDownloadTarget = false) }
    }

    fun startDownload(
        metadata: StreamMetadata,
        formatType: FormatType,
        videoQuality: VideoQualityPreset,
        audioQuality: AudioQualityPreset,
        embedThumbnail: Boolean
    ) {
        repository.enqueueDownload(
            DownloadRequestConfig(
                metadata = metadata,
                formatType = formatType,
                videoQuality = videoQuality,
                audioQuality = audioQuality,
                embedThumbnail = embedThumbnail
            )
        )
        _uiState.update {
            it.copy(
                downloadSheetTarget = null,
                isResolvingDownloadTarget = false
            )
        }
        val formatLabel = if (formatType == FormatType.AUDIO_MP3) "MP3 Audio" else "MP4 Video"
        _events.tryEmit("Started $formatLabel download: ${metadata.title.take(36)}")
    }

    fun quickDownload(metadata: StreamMetadata, formatType: FormatType) {
        val prefs = preferences.value
        startDownload(
            metadata = metadata,
            formatType = formatType,
            videoQuality = prefs.defaultVideoQuality,
            audioQuality = prefs.defaultAudioQuality,
            embedThumbnail = prefs.embedThumbnail
        )
    }

    fun setDownloadFilter(filter: DownloadFilter) {
        _uiState.update { it.copy(downloadFilter = filter) }
    }

    fun cancelDownload(processId: String) {
        repository.cancelDownload(processId)
        _events.tryEmit("Download cancelled")
    }

    fun retryDownload(entity: DownloadEntity) {
        val prefs = preferences.value
        val metadata = StreamMetadata(
            id = entity.processId,
            sourceUrl = entity.videoUrl,
            title = entity.title,
            uploader = entity.uploader,
            thumbnailUrl = entity.thumbnailUrl,
            durationSec = entity.durationSec
        )
        val format = runCatching { FormatType.valueOf(entity.formatType) }.getOrDefault(FormatType.VIDEO_MP4)
        viewModelScope.launch {
            repository.deleteDownload(entity, deleteLocalFile = false)
            startDownload(
                metadata = metadata,
                formatType = format,
                videoQuality = prefs.defaultVideoQuality,
                audioQuality = prefs.defaultAudioQuality,
                embedThumbnail = prefs.embedThumbnail
            )
        }
    }

    fun deleteDownload(entity: DownloadEntity) {
        viewModelScope.launch {
            repository.deleteDownload(entity, deleteLocalFile = true)
            refreshMyYtAppDirectory()
            _events.emit("Removed from downloads")
        }
    }

    fun deleteLocalMediaFile(file: LocalMediaFile) {
        viewModelScope.launch {
            val deleted = repository.deleteLocalFileByPath(file.absolutePath)
            refreshMyYtAppDirectory()
            _events.emit(if (deleted) "Deleted ${file.displayName}" else "Could not delete file")
        }
    }

    fun toggleBookmark(metadata: StreamMetadata) {
        viewModelScope.launch {
            val saved = repository.toggleBookmark(metadata)
            _events.emit(if (saved) "Saved to Library" else "Removed from Library")
        }
    }

    fun removeHistoryItem(url: String) {
        viewModelScope.launch {
            repository.removeHistoryItem(url)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _events.emit("Watch history cleared")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun cycleThemeQuick() {
        val next = when (preferences.value.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
        }
        setThemeMode(next)
    }

    fun setDefaultVideoQuality(preset: VideoQualityPreset) {
        viewModelScope.launch { repository.setDefaultVideoQuality(preset) }
    }

    fun setDefaultAudioQuality(preset: AudioQualityPreset) {
        viewModelScope.launch { repository.setDefaultAudioQuality(preset) }
    }

    fun setEmbedThumbnail(embed: Boolean) {
        viewModelScope.launch { repository.setEmbedThumbnail(embed) }
    }

    fun retryEngineInit() {
        viewModelScope.launch { repository.initEngine() }
    }

    fun saveCookiesFromManager() {
        val file = YouTubeCookieManager.saveCookiesToFile(getApplication())
        val count = YouTubeCookieManager.getCookieCount(getApplication())
        _uiState.update { it.copy(savedCookieCount = count) }
        if (file != null && count > 0) {
            _events.tryEmit("Saved $count YouTube cookies for yt-dlp")
        } else {
            _events.tryEmit("No YouTube cookies found yet — sign in first.")
        }
    }

    fun clearYouTubeCookies() {
        YouTubeCookieManager.clearCookies(getApplication())
        _uiState.update { it.copy(savedCookieCount = 0) }
        _events.tryEmit("Cleared saved YouTube cookies")
    }

    fun updateYtDlpEngine() {
        if (_uiState.value.isUpdatingEngine) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingEngine = true) }
            val result = repository.updateEngine()
            _uiState.update { it.copy(isUpdatingEngine = false) }
            result.fold(
                onSuccess = { msg -> _events.emit(msg) },
                onFailure = { err -> _events.emit(err.message ?: "Engine update failed") }
            )
        }
    }

    fun activeDownloadIds(downloads: List<DownloadEntity>): Set<String> {
        return downloads.filter {
            it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PROCESSING.name
        }.map { it.processId }.toSet()
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }
}
