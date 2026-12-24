package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MyApp
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.model.AppPreferences
import com.example.data.model.AudioQualityPreset
import com.example.data.model.ChannelDetails
import com.example.data.model.DownloadRequestConfig
import com.example.data.model.DownloadStatus
import com.example.data.model.EngineStatus
import com.example.data.model.FormatType
import com.example.data.model.LocalMediaFile
import com.example.data.model.StreamMetadata
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import com.example.data.repository.HomeFeedData
import com.example.data.repository.NewPipeRepository
import com.example.data.repository.PagedFeedResult
import com.example.engine.YouTubeCookieManager
import com.example.player.ExoPlayerController
import com.example.player.PlayerPlaybackState
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination(val label: String) {
    HOME("Discover"),
    SHORTS("Shorts"),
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

data class ChannelOverlayState(
    val channelUrl: String,
    val previewName: String,
    val previewAvatarUrl: String?,
    val details: ChannelDetails? = null,
    val activeTabId: String = "",
    val videos: List<StreamMetadata> = emptyList(),
    val isLoadingChannel: Boolean = true,
    val isLoadingTab: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null
)

data class StreamVaultUiState(
    val currentDestination: AppDestination = AppDestination.HOME,
    val selectedCategory: String = "All",
    val isLoadingHomeFeed: Boolean = false,
    val isLoadingKiosk: Boolean = false,
    val isLoadingMoreKiosk: Boolean = false,
    val selectedKioskItems: List<StreamMetadata> = emptyList(),
    val hasMoreSelectedKiosk: Boolean = false,
    val kioskError: String? = null,
    val isSearchScreenOpen: Boolean = false,
    val searchQuery: String = "",
    val searchSuggestions: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val isResolvingStream: Boolean = false,
    val homeFeed: HomeFeedData = HomeFeedData(),
    val searchResults: List<StreamMetadata> = emptyList(),
    val searchError: String? = null,
    val downloadFilter: DownloadFilter = DownloadFilter.ALL,
    val activeMedia: StreamMetadata? = null,
    val isPlayerExpanded: Boolean = false,
    val isFullscreen: Boolean = false,
    val channelOverlay: ChannelOverlayState? = null,
    val downloadSheetTarget: StreamMetadata? = null,
    val isResolvingDownloadTarget: Boolean = false,
    val isUpdatingEngine: Boolean = false,
    val isScanningDirectory: Boolean = false,
    val diskFiles: List<LocalMediaFile> = emptyList(),
    val bookmarkedUrls: Set<String> = emptySet(),
    val displayDownloadPath: String = "Downloads/MyYTApp",
    val savedCookieCount: Int = 0,
    val shortsFeed: List<StreamMetadata> = emptyList(),
    val isLoadingShorts: Boolean = false,
    val isLoadingMoreShorts: Boolean = false,
    val hasMoreShorts: Boolean = false,
    val shortsError: String? = null,
    val isLoadingMoreHome: Boolean = false,
    val isLoadingMoreMusic: Boolean = false,
    val isLoadingMoreGaming: Boolean = false,
    val isLoadingMoreMovies: Boolean = false,
    val isLoadingMorePodcasts: Boolean = false,
    val isLoadingMoreLive: Boolean = false,
    val isLoadingMoreSearch: Boolean = false,
    val hasMoreSearch: Boolean = false,
    val activeSearchQuery: String = "",
    val playbackQueue: List<StreamMetadata> = emptyList(),
    val currentQueueIndex: Int = -1,
    val autoPlayNext: Boolean = true
)

class StreamVaultViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MyApp
    private val repository = app.mediaRepository
    val playerController = ExoPlayerController(application)

    private val _uiState = MutableStateFlow(StreamVaultUiState())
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
        viewModelScope.launch {
            val (path, cookieCount) = withContext(Dispatchers.IO) {
                repository.getDisplayDownloadPath() to YouTubeCookieManager.getCookieCount(getApplication())
            }
            _uiState.update {
                it.copy(
                    displayDownloadPath = path,
                    savedCookieCount = cookieCount
                )
            }
        }
        viewModelScope.launch {
            playerController.state
                .map { it.endedSequence }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    val state = _uiState.value
                    if (state.autoPlayNext && state.currentQueueIndex in 0 until state.playbackQueue.lastIndex) {
                        playQueueIndex(state.currentQueueIndex + 1)
                    }
                }
        }
        loadHomeFeed()
    }

    private var searchNextPage: Page? = null
    private var shortsNextPage: Page? = null
    private var selectedKioskNextPage: Page? = null
    private var selectedKioskId: String? = null
    private var suggestionJob: Job? = null
    private var channelTabHandlers: Map<String, ListLinkHandler> = emptyMap()
    private var channelNextPage: Page? = null

    fun loadShorts(forceRefresh: Boolean = false) {
        val state = _uiState.value
        if (state.isLoadingShorts) return
        if (!forceRefresh && state.shortsFeed.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingShorts = true, shortsError = null) }
            val paged = repository.getShortsPaged(null)
            shortsNextPage = paged.nextPage
            _uiState.update {
                it.copy(
                    isLoadingShorts = false,
                    shortsFeed = paged.items,
                    hasMoreShorts = paged.hasNextPage,
                    shortsError = if (paged.items.isEmpty()) "Could not load Shorts right now. Check your connection and retry." else null
                )
            }
        }
    }

    fun loadMoreShorts() {
        val state = _uiState.value
        val next = shortsNextPage ?: return
        if (state.isLoadingShorts || state.isLoadingMoreShorts || !state.hasMoreShorts) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreShorts = true) }
            val paged = repository.getShortsPaged(next)
            shortsNextPage = paged.nextPage
            _uiState.update { current ->
                current.copy(
                    isLoadingMoreShorts = false,
                    shortsFeed = (current.shortsFeed + paged.items).distinctBy { it.id },
                    hasMoreShorts = paged.hasNextPage
                )
            }
        }
    }

    suspend fun resolveDirectStreamUrl(url: String): Result<String> =
        repository.resolveDirectStreamUrl(url)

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

    fun loadMoreHomeFeed() {
        val state = _uiState.value
        val next = state.homeFeed.homeNextPage ?: return
        if (state.isLoadingHomeFeed || state.isLoadingMoreHome || !state.homeFeed.hasMoreHome) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreHome = true) }
            val paged = repository.getTrendingPaged(next)
            _uiState.update { current ->
                val updatedMore = (current.homeFeed.moreVideos + paged.items)
                    .distinctBy { it.id }
                    .filterNot { item -> current.homeFeed.topVideos.any { it.id == item.id } }
                current.copy(
                    isLoadingMoreHome = false,
                    homeFeed = current.homeFeed.copy(
                        moreVideos = updatedMore,
                        homeNextPage = paged.nextPage,
                        hasMoreHome = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun loadMoreMusicShelf() {
        val state = _uiState.value
        val next = state.homeFeed.musicNextPage ?: return
        if (state.isLoadingHomeFeed || state.isLoadingMoreMusic || !state.homeFeed.hasMoreMusic) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreMusic = true) }
            val paged = repository.getMusicShelfPaged(next)
            _uiState.update { current ->
                current.copy(
                    isLoadingMoreMusic = false,
                    homeFeed = current.homeFeed.copy(
                        musicShelf = (current.homeFeed.musicShelf + paged.items).distinctBy { it.id },
                        musicNextPage = paged.nextPage,
                        hasMoreMusic = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun loadMoreGamingShelf() {
        val state = _uiState.value
        val next = state.homeFeed.gamingNextPage ?: return
        if (state.isLoadingHomeFeed || state.isLoadingMoreGaming || !state.homeFeed.hasMoreGaming) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreGaming = true) }
            val paged = repository.getGamingShelfPaged(next)
            _uiState.update { current ->
                current.copy(
                    isLoadingMoreGaming = false,
                    homeFeed = current.homeFeed.copy(
                        gamingShelf = (current.homeFeed.gamingShelf + paged.items).distinctBy { it.id },
                        gamingNextPage = paged.nextPage,
                        hasMoreGaming = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun loadMoreMoviesShelf() {
        val state = _uiState.value
        val next = state.homeFeed.moviesNextPage ?: return
        if (state.isLoadingHomeFeed || state.isLoadingMoreMovies || !state.homeFeed.hasMoreMovies) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreMovies = true) }
            val paged = repository.getMoviesShelfPaged(next)
            _uiState.update { current ->
                current.copy(
                    isLoadingMoreMovies = false,
                    homeFeed = current.homeFeed.copy(
                        moviesShelf = (current.homeFeed.moviesShelf + paged.items).distinctBy { it.id },
                        moviesNextPage = paged.nextPage,
                        hasMoreMovies = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun loadMorePodcastsShelf() {
        val state = _uiState.value
        val next = state.homeFeed.podcastsNextPage ?: return
        if (state.isLoadingHomeFeed || state.isLoadingMorePodcasts || !state.homeFeed.hasMorePodcasts) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMorePodcasts = true) }
            val paged = repository.getPodcastsShelfPaged(next)
            _uiState.update { current ->
                current.copy(
                    isLoadingMorePodcasts = false,
                    homeFeed = current.homeFeed.copy(
                        podcastsShelf = (current.homeFeed.podcastsShelf + paged.items).distinctBy { it.id },
                        podcastsNextPage = paged.nextPage,
                        hasMorePodcasts = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun loadMoreLiveShelf() {
        val state = _uiState.value
        val next = state.homeFeed.liveNextPage ?: return
        if (state.isLoadingHomeFeed || state.isLoadingMoreLive || !state.homeFeed.hasMoreLive) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreLive = true) }
            val paged = repository.getLiveShelfPaged(next)
            _uiState.update { current ->
                current.copy(
                    isLoadingMoreLive = false,
                    homeFeed = current.homeFeed.copy(
                        liveShelf = (current.homeFeed.liveShelf + paged.items).distinctBy { it.id },
                        liveNextPage = paged.nextPage,
                        hasMoreLive = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun refreshMyYtAppDirectory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningDirectory = true) }
            val (files, displayPath) = withContext(Dispatchers.IO) {
                repository.scanMyYtAppDirectory() to repository.getDisplayDownloadPath()
            }
            _uiState.update {
                it.copy(
                    diskFiles = files,
                    isScanningDirectory = false,
                    displayDownloadPath = displayPath
                )
            }
        }
    }

    fun selectDestination(destination: AppDestination) {
        if (destination == AppDestination.SHORTS) {
            playerController.pause()
            loadShorts()
        }
        _uiState.update {
            it.copy(
                currentDestination = destination,
                isPlayerExpanded = false,
                isFullscreen = false,
                isSearchScreenOpen = false,
                channelOverlay = null
            )
        }
        if (destination == AppDestination.DOWNLOADS) {
            refreshMyYtAppDirectory()
        }
    }

    // ---- Dedicated YouTube-Style Search Screen ----

    fun openSearchScreen() {
        _uiState.update {
            it.copy(
                isSearchScreenOpen = true,
                channelOverlay = null
            )
        }
    }

    fun closeSearchScreen() {
        suggestionJob?.cancel()
        _uiState.update {
            it.copy(
                isSearchScreenOpen = false,
                searchSuggestions = emptyList()
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        suggestionJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty() || FormatUtils.looksLikeUrl(trimmed)) {
            _uiState.update { it.copy(searchSuggestions = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(220L)
            val list = repository.getSearchSuggestions(trimmed)
            if (_uiState.value.searchQuery.trim() == trimmed) {
                _uiState.update { it.copy(searchSuggestions = list) }
            }
        }
    }

    fun clearSearch() {
        suggestionJob?.cancel()
        searchNextPage = null
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchSuggestions = emptyList(),
                searchResults = emptyList(),
                searchError = null,
                hasMoreSearch = false,
                activeSearchQuery = "",
                isLoadingMoreSearch = false
            )
        }
    }

    fun removeRecentSearch(term: String) {
        _uiState.update { it.copy(recentSearches = it.recentSearches.filterNot { r -> r == term }) }
    }

    // ---- Original YouTube Kiosk Category Chips (NO search demos!) ----

    fun selectCategory(category: String) {
        if (category == "All") {
            selectedKioskId = null
            selectedKioskNextPage = null
            _uiState.update {
                it.copy(
                    selectedCategory = "All",
                    selectedKioskItems = emptyList(),
                    hasMoreSelectedKiosk = false,
                    isLoadingKiosk = false,
                    isLoadingMoreKiosk = false,
                    kioskError = null
                )
            }
            return
        }

        val kioskId = when (category) {
            "Trending" -> NewPipeRepository.KIOSK_TRENDING
            "Music" -> NewPipeRepository.KIOSK_MUSIC
            "Gaming" -> NewPipeRepository.KIOSK_GAMING
            "Movies" -> NewPipeRepository.KIOSK_MOVIES
            "Podcasts" -> NewPipeRepository.KIOSK_PODCASTS
            "Live" -> NewPipeRepository.KIOSK_LIVE
            else -> NewPipeRepository.KIOSK_TRENDING
        }
        selectedKioskId = kioskId
        selectedKioskNextPage = null

        val cachedFeed = _uiState.value.homeFeed
        val preloaded = when (kioskId) {
            NewPipeRepository.KIOSK_TRENDING -> (cachedFeed.topVideos + cachedFeed.moreVideos).distinctBy { it.id }
            NewPipeRepository.KIOSK_MUSIC -> cachedFeed.musicShelf
            NewPipeRepository.KIOSK_GAMING -> cachedFeed.gamingShelf
            NewPipeRepository.KIOSK_MOVIES -> cachedFeed.moviesShelf
            NewPipeRepository.KIOSK_PODCASTS -> cachedFeed.podcastsShelf
            NewPipeRepository.KIOSK_LIVE -> cachedFeed.liveShelf
            else -> emptyList()
        }
        val preloadedPage = when (kioskId) {
            NewPipeRepository.KIOSK_TRENDING -> cachedFeed.homeNextPage
            NewPipeRepository.KIOSK_MUSIC -> cachedFeed.musicNextPage
            NewPipeRepository.KIOSK_GAMING -> cachedFeed.gamingNextPage
            NewPipeRepository.KIOSK_MOVIES -> cachedFeed.moviesNextPage
            NewPipeRepository.KIOSK_PODCASTS -> cachedFeed.podcastsNextPage
            NewPipeRepository.KIOSK_LIVE -> cachedFeed.liveNextPage
            else -> null
        }
        val preloadedHasMore = when (kioskId) {
            NewPipeRepository.KIOSK_TRENDING -> cachedFeed.hasMoreHome
            NewPipeRepository.KIOSK_MUSIC -> cachedFeed.hasMoreMusic
            NewPipeRepository.KIOSK_GAMING -> cachedFeed.hasMoreGaming
            NewPipeRepository.KIOSK_MOVIES -> cachedFeed.hasMoreMovies
            NewPipeRepository.KIOSK_PODCASTS -> cachedFeed.hasMorePodcasts
            NewPipeRepository.KIOSK_LIVE -> cachedFeed.hasMoreLive
            else -> false
        }

        if (preloaded.isNotEmpty()) {
            selectedKioskNextPage = preloadedPage
            _uiState.update {
                it.copy(
                    selectedCategory = category,
                    selectedKioskItems = preloaded,
                    hasMoreSelectedKiosk = preloadedHasMore,
                    isLoadingKiosk = false,
                    kioskError = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedCategory = category,
                    isLoadingKiosk = true,
                    selectedKioskItems = emptyList(),
                    hasMoreSelectedKiosk = false,
                    kioskError = null
                )
            }
            val paged = repository.getKioskPaged(kioskId, null)
            selectedKioskNextPage = paged.nextPage
            _uiState.update {
                it.copy(
                    isLoadingKiosk = false,
                    selectedKioskItems = paged.items.distinctBy { v -> v.id },
                    hasMoreSelectedKiosk = paged.hasNextPage,
                    kioskError = if (paged.items.isEmpty()) "No videos available in $category right now." else null
                )
            }
        }
    }

    fun loadMoreSelectedKiosk() {
        val state = _uiState.value
        val kioskId = selectedKioskId ?: return
        val next = selectedKioskNextPage ?: return
        if (state.isLoadingKiosk || state.isLoadingMoreKiosk || !state.hasMoreSelectedKiosk) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreKiosk = true) }
            val paged = repository.getKioskPaged(kioskId, next)
            selectedKioskNextPage = paged.nextPage
            _uiState.update { current ->
                current.copy(
                    isLoadingMoreKiosk = false,
                    selectedKioskItems = (current.selectedKioskItems + paged.items).distinctBy { it.id },
                    hasMoreSelectedKiosk = paged.hasNextPage
                )
            }
        }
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
        searchNextPage = null
        suggestionJob?.cancel()
        viewModelScope.launch {
            _uiState.update { current ->
                val updatedRecent = (listOf(query) + current.recentSearches.filterNot { it.equals(query, ignoreCase = true) }).take(15)
                current.copy(
                    searchQuery = if (showInQueryBox) query else current.searchQuery,
                    activeSearchQuery = query,
                    recentSearches = updatedRecent,
                    searchSuggestions = emptyList(),
                    isSearching = true,
                    hasMoreSearch = false,
                    isLoadingMoreSearch = false,
                    searchError = null
                )
            }
            val result = repository.searchVideosPaged(query, null)
            result.fold(
                onSuccess = { paged ->
                    searchNextPage = paged.nextPage
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchResults = paged.items.distinctBy { v -> v.id },
                            hasMoreSearch = paged.hasNextPage,
                            searchError = if (paged.items.isEmpty()) "No videos matched \"$query\"." else null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            hasMoreSearch = false,
                            searchError = error.message ?: "Unable to fetch results right now. Try pasting a direct link."
                        )
                    }
                }
            )
        }
    }

    fun loadMoreSearchResults() {
        val state = _uiState.value
        val next = searchNextPage ?: return
        if (state.isSearching || state.isLoadingMoreSearch || !state.hasMoreSearch) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreSearch = true) }
            val paged = repository.searchVideosPaged(state.activeSearchQuery, next)
                .getOrDefault(PagedFeedResult())
            searchNextPage = paged.nextPage
            _uiState.update { current ->
                current.copy(
                    isLoadingMoreSearch = false,
                    searchResults = (current.searchResults + paged.items).distinctBy { it.id },
                    hasMoreSearch = paged.hasNextPage
                )
            }
        }
    }

    // ---- Real YouTube Channel View UI ----

    fun openChannel(item: StreamMetadata) {
        val url = item.uploaderUrl?.takeIf { it.isNotBlank() } ?: return
        openChannel(url = url, name = item.uploader, avatarUrl = item.uploaderAvatarUrl)
    }

    fun openChannel(url: String, name: String, avatarUrl: String? = null) {
        channelTabHandlers = emptyMap()
        channelNextPage = null
        _uiState.update {
            it.copy(
                isPlayerExpanded = false,
                isFullscreen = false,
                channelOverlay = ChannelOverlayState(
                    channelUrl = url,
                    previewName = name,
                    previewAvatarUrl = avatarUrl,
                    isLoadingChannel = true
                )
            )
        }
        viewModelScope.launch {
            val result = repository.loadChannel(url)
            result.fold(
                onSuccess = { loaded ->
                    if (_uiState.value.channelOverlay?.channelUrl != url) return@fold
                    channelTabHandlers = loaded.tabHandlers
                    channelNextPage = loaded.initialFeed.nextPage
                    _uiState.update { current ->
                        current.copy(
                            channelOverlay = current.channelOverlay?.copy(
                                details = loaded.details,
                                activeTabId = loaded.initialTabId,
                                videos = loaded.initialFeed.items,
                                isLoadingChannel = false,
                                hasMore = loaded.initialFeed.hasNextPage,
                                errorMessage = null
                            )
                        )
                    }
                },
                onFailure = { error ->
                    if (_uiState.value.channelOverlay?.channelUrl != url) return@fold
                    _uiState.update { current ->
                        current.copy(
                            channelOverlay = current.channelOverlay?.copy(
                                isLoadingChannel = false,
                                errorMessage = error.message ?: "Could not load channel right now."
                            )
                        )
                    }
                }
            )
        }
    }

    fun retryChannel() {
        val ch = _uiState.value.channelOverlay ?: return
        openChannel(ch.channelUrl, ch.previewName, ch.previewAvatarUrl)
    }

    fun selectChannelTab(tabId: String) {
        val ch = _uiState.value.channelOverlay ?: return
        val handler = channelTabHandlers[tabId] ?: return
        if (ch.activeTabId == tabId && ch.videos.isNotEmpty()) return
        channelNextPage = null
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    channelOverlay = current.channelOverlay?.copy(
                        activeTabId = tabId,
                        videos = emptyList(),
                        isLoadingTab = true,
                        hasMore = false,
                        errorMessage = null
                    )
                )
            }
            val paged = repository.fetchChannelTabPage(
                handler = handler,
                page = null,
                fallbackUploader = ch.details?.name ?: ch.previewName,
                fallbackAvatarUrl = ch.details?.avatarUrl ?: ch.previewAvatarUrl,
                fallbackChannelUrl = ch.channelUrl,
                fallbackVerified = ch.details?.isVerified ?: false
            )
            channelNextPage = paged.nextPage
            _uiState.update { current ->
                if (current.channelOverlay?.activeTabId != tabId) return@update current
                current.copy(
                    channelOverlay = current.channelOverlay.copy(
                        videos = paged.items,
                        isLoadingTab = false,
                        hasMore = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun loadMoreChannelVideos() {
        val ch = _uiState.value.channelOverlay ?: return
        val handler = channelTabHandlers[ch.activeTabId] ?: return
        val next = channelNextPage ?: return
        if (ch.isLoadingChannel || ch.isLoadingTab || ch.isLoadingMore || !ch.hasMore) return
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(channelOverlay = current.channelOverlay?.copy(isLoadingMore = true))
            }
            val paged = repository.fetchChannelTabPage(
                handler = handler,
                page = next,
                fallbackUploader = ch.details?.name ?: ch.previewName,
                fallbackAvatarUrl = ch.details?.avatarUrl ?: ch.previewAvatarUrl,
                fallbackChannelUrl = ch.channelUrl,
                fallbackVerified = ch.details?.isVerified ?: false
            )
            channelNextPage = paged.nextPage
            _uiState.update { current ->
                val cur = current.channelOverlay ?: return@update current
                if (cur.activeTabId != ch.activeTabId) return@update current
                current.copy(
                    channelOverlay = cur.copy(
                        videos = (cur.videos + paged.items).distinctBy { it.id },
                        isLoadingMore = false,
                        hasMore = paged.hasNextPage
                    )
                )
            }
        }
    }

    fun closeChannel() {
        channelTabHandlers = emptyMap()
        channelNextPage = null
        _uiState.update { it.copy(channelOverlay = null) }
    }

    fun playFromUrl(
        url: String,
        preview: StreamMetadata? = null,
        startPositionMs: Long = 0L,
        queue: List<StreamMetadata>? = null
    ) {
        val normalized = FormatUtils.normalizeUrl(url)
        val previewItem = preview ?: StreamMetadata(
            id = normalized.hashCode().toString(),
            sourceUrl = normalized,
            title = "Resolving stream...",
            uploader = "StreamVault"
        )
        val resolvedQueue = when {
            !queue.isNullOrEmpty() -> queue
            else -> listOf(previewItem)
        }
        val resolvedIndex = resolvedQueue.indexOfFirst {
            it.sourceUrl == normalized || it.id == previewItem.id
        }.let { if (it >= 0) it else 0 }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResolvingStream = true,
                    searchError = null,
                    activeMedia = previewItem,
                    playbackQueue = resolvedQueue,
                    currentQueueIndex = resolvedIndex,
                    isPlayerExpanded = true
                )
            }
            val result = repository.resolveStream(normalized)
            result.fold(
                onSuccess = { info ->
                    val mergedInfo = info.copy(
                        uploaderAvatarUrl = info.uploaderAvatarUrl ?: previewItem.uploaderAvatarUrl,
                        uploaderUrl = info.uploaderUrl ?: previewItem.uploaderUrl,
                        isUploaderVerified = info.isUploaderVerified || previewItem.isUploaderVerified,
                        metaText = info.metaText ?: previewItem.metaText,
                        durationLabel = info.durationLabel ?: previewItem.durationLabel,
                        isLive = info.isLive || previewItem.isLive
                    )
                    val streamUrl = mergedInfo.directPlayUrl
                    if (streamUrl.isNullOrBlank()) {
                        _uiState.update { it.copy(isResolvingStream = false, activeMedia = mergedInfo) }
                        _events.emit("No direct playable stream URL found — try downloading instead.")
                    } else {
                        _uiState.update { current ->
                            // Ignore stale response if user already skipped to another track
                            if (current.activeMedia?.sourceUrl != normalized) {
                                return@update current
                            }
                            val updatedQueue = current.playbackQueue.map { entry ->
                                if (entry.sourceUrl == normalized) mergedInfo else entry
                            }
                            current.copy(
                                isResolvingStream = false,
                                activeMedia = mergedInfo,
                                playbackQueue = updatedQueue,
                                isPlayerExpanded = true
                            )
                        }
                        if (_uiState.value.activeMedia?.sourceUrl == normalized) {
                            playerController.playRemoteUrl(streamUrl, startPositionMs)
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update { current ->
                        if (current.activeMedia?.sourceUrl == normalized) {
                            current.copy(isResolvingStream = false)
                        } else current
                    }
                    _events.emit(error.message ?: "Failed to resolve stream URL.")
                }
            )
        }
    }

    fun playMetadata(
        item: StreamMetadata,
        startPositionMs: Long = 0L,
        queue: List<StreamMetadata>? = null
    ) {
        if (!item.localFilePath.isNullOrBlank()) {
            playOfflineMetadata(item, startPositionMs, queue)
        } else {
            playFromUrl(item.sourceUrl, preview = item, startPositionMs = startPositionMs, queue = queue)
        }
    }

    fun playQueueIndex(index: Int) {
        val queue = _uiState.value.playbackQueue
        if (index !in queue.indices) return
        val next = queue[index]
        playMetadata(item = next, startPositionMs = 0L, queue = queue)
    }

    fun playNextInQueue() {
        val state = _uiState.value
        if (state.currentQueueIndex + 1 in state.playbackQueue.indices) {
            playQueueIndex(state.currentQueueIndex + 1)
        }
    }

    fun playPreviousInQueue() {
        val state = _uiState.value
        if (state.currentQueueIndex - 1 in state.playbackQueue.indices) {
            playQueueIndex(state.currentQueueIndex - 1)
        }
    }

    fun toggleAutoPlayNext() {
        _uiState.update { it.copy(autoPlayNext = !it.autoPlayNext) }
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

    private fun playOfflineMetadata(
        item: StreamMetadata,
        startPositionMs: Long = 0L,
        queue: List<StreamMetadata>? = null
    ) {
        val path = item.localFilePath ?: return
        val started = playerController.playLocalFile(path, startPositionMs)
        if (started) {
            val resolvedQueue = queue?.takeIf { it.isNotEmpty() } ?: listOf(item)
            val resolvedIndex = resolvedQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
            _uiState.update {
                it.copy(
                    activeMedia = item,
                    playbackQueue = resolvedQueue,
                    currentQueueIndex = resolvedIndex,
                    isPlayerExpanded = true,
                    isResolvingStream = false
                )
            }
        } else {
            _events.tryEmit("Downloaded file could not be found on disk.")
        }
    }

    fun playHistoryItem(item: HistoryEntity, queue: List<StreamMetadata>? = null) {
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
            startPositionMs = item.lastPositionMs,
            queue = queue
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
                playbackQueue = emptyList(),
                currentQueueIndex = -1,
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
