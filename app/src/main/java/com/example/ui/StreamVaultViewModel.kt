package com.example.ui

import android.app.Application
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.MyApp
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.MusicHomeCache
import com.example.data.local.UserPlaylist
import com.example.data.local.UserPlaylistsStore
import com.example.data.model.AppPreferences
import com.example.data.model.ChannelDetails
import com.example.data.model.DownloadRequestConfig
import com.example.data.model.DownloadStatus
import com.example.data.model.FormatType
import com.example.data.model.LocalMediaFile
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import com.example.data.model.ThemeMode
import com.example.data.model.VideoQualityPreset
import com.example.data.repository.HomeFeedData
import com.example.data.repository.MusicLyricsData
import com.example.data.repository.NewPipeRepository
import com.example.data.repository.PagedFeedResult
import com.example.data.repository.SimilarArtist
import com.example.data.repository.YtMusicRepository
import com.example.data.repository.YtMusicRepository.Companion.toStreamMetadata
import com.example.engine.YouTubeAuthStore
import com.example.engine.YouTubeCookieManager
import com.example.player.EqPreset
import com.example.player.EqualizerController
import com.example.player.EqualizerState
import com.example.player.ExoPlayerController
import com.example.player.MEDIA3_DOWNLOAD_URI_PREFIX
import com.example.player.MediaPlaybackBridge
import com.example.player.MusicDownloadManagerHolder
import com.example.player.PlayerPlaybackState
import com.example.ui.screens.CommunityPlaylist
import com.example.ui.screens.CommunityTrack
import com.example.util.FormatUtils
import com.metrolist.innertubex.pages.AlbumPage
import com.metrolist.innertubex.pages.ArtistPage
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.BrowsePage
import com.metrolist.innertubex.pages.PageContinuation
import com.metrolist.innertubex.pages.PlaylistPage
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
    HOME("Home"),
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

data class MusicUiState(
    val musicSubTab: Int = 0, // 0 = Home, 1 = Charts (IN), 2 = Moods & Genres
    val chips: List<BrowseLink> = emptyList(),
    val selectedChipParams: String? = null,
    val sections: List<Section> = emptyList(),
    val isLoadingHome: Boolean = false,
    val isLoadingMoreHome: Boolean = false,
    val hasMoreHome: Boolean = false,
    val homeError: String? = null,
    val chartsSections: List<Section> = emptyList(),
    val isLoadingCharts: Boolean = false,
    val chartsError: String? = null,
    val moodsSections: List<Section> = emptyList(),
    val isLoadingMoods: Boolean = false,
    val moodsError: String? = null,
    val activeBrowsePage: BrowsePage? = null,
    val activeBrowseTitle: String? = null,
    val isLoadingBrowse: Boolean = false,
    val browseError: String? = null,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val activeSearchQuery: String = "",
    val isAllSearchSelected: Boolean = true,
    val searchFilter: SearchFilter = SearchFilter.SONGS,
    val searchResults: List<YTItem> = emptyList(),
    val searchSuggestions: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMoreSearch: Boolean = false,
    val hasMoreSearch: Boolean = false,
    val searchError: String? = null,
    val activeAlbumPage: AlbumPage? = null,
    val isLoadingAlbum: Boolean = false,
    val albumError: String? = null,
    val activePlaylistPage: PlaylistPage? = null,
    val activePlaylistItems: List<YTItem> = emptyList(),
    val isLoadingPlaylist: Boolean = false,
    val isLoadingMorePlaylist: Boolean = false,
    val hasMorePlaylist: Boolean = false,
    val playlistError: String? = null,
    val activeArtistPage: ArtistPage? = null,
    val isLoadingArtist: Boolean = false,
    val artistError: String? = null,
    val isLyricsQueueSheetOpen: Boolean = false,
    val lyricsQueueInitialTab: Int = 0, // 0 = Lyrics, 1 = Radio
    val radioQueue: List<StreamMetadata> = emptyList(),
    val isLoadingRadio: Boolean = false,
    val isLoadingMoreRadio: Boolean = false,
    val hasMoreRadio: Boolean = false,
    val radioError: String? = null,
    val lyricsData: MusicLyricsData = MusicLyricsData(),
    val isLoadingLyrics: Boolean = false,
    val lyricsVideoId: String? = null,
    val communityPlaylists: List<CommunityPlaylist> = emptyList(),
    val isLoadingCommunity: Boolean = false,
    val communityError: String? = null,
    val quickPicks: List<CommunityTrack> = emptyList(),
    val quickPicksSeedTitle: String? = null,
    val quickPicksCachedAt: Long? = null,
    val isLoadingQuickPicks: Boolean = false,
    val quickPicksError: String? = null,
    val similarArtists: List<SimilarArtist> = emptyList(),
    val similarArtistsSeedName: String? = null,
    val similarArtistsCachedAt: Long? = null,
    val isLoadingSimilarArtists: Boolean = false,
    val similarArtistsError: String? = null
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
    val librarySelectedTab: Int = -1, // -1 = Hub, 0 = Downloads, 1 = Liked, 2 = Playlists, 3 = History, 4 = Local Device
    val activeMedia: StreamMetadata? = null,
    val isPlayerExpanded: Boolean = false,
    val isFullscreen: Boolean = false,
    val channelOverlay: ChannelOverlayState? = null,
    val downloadSheetTarget: StreamMetadata? = null,
    val isResolvingDownloadTarget: Boolean = false,
    val isScanningDirectory: Boolean = false,
    val diskFiles: List<LocalMediaFile> = emptyList(),
    val bookmarkedUrls: Set<String> = emptySet(),
    val displayDownloadPath: String = "Music/downloads",
    val savedCookieCount: Int = 0,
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
    val autoPlayNext: Boolean = true,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val queueSourceLabel: String = "Playing from Radio",
    val exploreSections: List<Section> = emptyList(),
    val exploreChartsSections: List<Section> = emptyList(),
    val isLoadingExplore: Boolean = false,
    val exploreError: String? = null,
    val musicState: MusicUiState = MusicUiState()
)

class StreamVaultViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MyApp
    private val repository = app.mediaRepository
    private val ytMusicRepository = app.ytMusicRepository
    private val personalizedRepository = app.personalizedRepository
    private val userPlaylistsStore = UserPlaylistsStore(application)
    private val equalizerController = EqualizerController(application)
    val playerController = ExoPlayerController(application)

    val userPlaylists: StateFlow<List<UserPlaylist>> = userPlaylistsStore.playlists
    val equalizerState: StateFlow<EqualizerState> = equalizerController.state

    private var sleepTimerJob: Job? = null
    private val _sleepTimerRemainingSec = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingSec: StateFlow<Long?> = _sleepTimerRemainingSec.asStateFlow()

    private val _uiState = MutableStateFlow(StreamVaultUiState())
    val uiState: StateFlow<StreamVaultUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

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
            repository.musicSearchHistoryFlow.collect { historyItems ->
                updateMusic { it.copy(searchHistory = historyItems) }
            }
        }
        viewModelScope.launch {
            YouTubeAuthStore.authVersion.drop(1).collect {
                loadMusicHome(forceRefresh = true)
            }
        }
        // Reactive offline-first Room cache observers for Quick Picks & Fans might also like
        viewModelScope.launch {
            personalizedRepository.quickPicksFlow.collect { entities ->
                updateMusic {
                    it.copy(
                        quickPicks = entities.map { e ->
                            CommunityTrack(
                                videoId = e.videoId,
                                title = e.title,
                                artist = e.artist,
                                thumbnailUrl = e.thumbnailUrl
                            )
                        },
                        quickPicksSeedTitle = entities.firstOrNull()?.seedTitle?.takeIf { s -> s.isNotBlank() },
                        quickPicksCachedAt = entities.maxOfOrNull { e -> e.cachedAt }
                    )
                }
            }
        }
        viewModelScope.launch {
            personalizedRepository.similarArtistsFlow.collect { entities ->
                updateMusic {
                    it.copy(
                        similarArtists = entities.map { e ->
                            SimilarArtist(
                                browseId = e.browseId,
                                name = e.name,
                                subscribersText = e.subscribersText,
                                thumbnailUrl = e.thumbnailUrl
                            )
                        },
                        similarArtistsSeedName = entities.firstOrNull()?.seedArtistName?.takeIf { s -> s.isNotBlank() },
                        similarArtistsCachedAt = entities.maxOfOrNull { e -> e.cachedAt }
                    )
                }
            }
        }
        viewModelScope.launch {
            history
                .map { entries ->
                    entries.firstOrNull {
                        it.uploader.isNotBlank() && !it.uploader.equals("YouTube Music", ignoreCase = true)
                    }?.uploader?.substringBefore(",")?.trim()?.takeIf { it.isNotBlank() }
                }
                .distinctUntilChanged()
                .collect { topArtist ->
                    if (topArtist != lastCommunityArtist) {
                        lastCommunityArtist = topArtist
                        loadCommunityPlaylists(topArtist)
                    }
                    if (topArtist != null && topArtist != lastSimilarArtistsSeed) {
                        lastSimilarArtistsSeed = topArtist
                        loadSimilarArtists(topArtist)
                    }
                }
        }
        viewModelScope.launch {
            history
                .map { entries ->
                    entries.firstOrNull { it.videoId.isNotBlank() }?.let { it.videoId to it.title }
                }
                .distinctUntilChanged()
                .collect { seed ->
                    val seedId = seed?.first ?: return@collect
                    if (seedId != lastQuickPicksSeedVideoId) {
                        lastQuickPicksSeedVideoId = seedId
                        loadQuickPicks(seedId, seed.second)
                    }
                }
        }
        // Wire background MediaStyle notification controls to live player & queue
        MediaPlaybackBridge.onPlayPause = { playerController.togglePlayPause() }
        MediaPlaybackBridge.onNext = { playNextInQueue() }
        MediaPlaybackBridge.onPrevious = { playPreviousInQueue() }
        MediaPlaybackBridge.onSeekTo = { pos -> playerController.seekTo(pos) }
        MediaPlaybackBridge.onStop = { closePlayer() }

        // Attach hardware/software Equalizer as soon as ExoPlayer acquires an audio session
        attachEqualizerListener()
        viewModelScope.launch {
            preferences.collect { prefs ->
                playerController.setCrossfadeSeconds(prefs.crossfadeSeconds)
                playerController.setSkipSilenceEnabled(prefs.skipSilence)
            }
        }
        viewModelScope.launch {
            var lastSyncKey = ""
            var lastSyncTimeMs = 0L
            while (true) {
                val media = _uiState.value.activeMedia
                if (media != null) {
                    syncEqualizerSession()
                    playerController.syncProgress()
                    val pState = playerController.state.value
                    val key = "${media.sourceUrl}|${pState.isPlaying}|${pState.isBuffering}|${_uiState.value.queueSourceLabel}"
                    val now = System.currentTimeMillis()
                    if (key != lastSyncKey || now - lastSyncTimeMs >= 3000L) {
                        lastSyncKey = key
                        lastSyncTimeMs = now
                        MediaPlaybackBridge.syncAndShow(
                            context = getApplication(),
                            metadata = media,
                            sourceLabel = _uiState.value.queueSourceLabel,
                            isPlaying = pState.isPlaying,
                            isBuffering = pState.isBuffering,
                            positionMs = pState.currentPositionMs,
                            durationMs = pState.durationMs,
                            speed = pState.playbackSpeed
                        )
                    }
                } else if (lastSyncKey.isNotEmpty()) {
                    lastSyncKey = ""
                    MediaPlaybackBridge.stop(getApplication())
                }
                delay(400L)
            }
        }
        viewModelScope.launch {
            allDownloads.collect { list ->
                com.example.player.DownloadNotificationTracker.sync(getApplication(), list)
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
                    when (state.repeatMode) {
                        RepeatMode.ONE -> {
                            playerController.seekTo(0L)
                            playerController.togglePlayPause()
                        }
                        RepeatMode.ALL -> {
                            if (state.playbackQueue.size > 1) {
                                playNextInQueue()
                            } else if (state.playbackQueue.size == 1) {
                                playerController.seekTo(0L)
                                playerController.togglePlayPause()
                            }
                        }
                        RepeatMode.OFF -> {
                            if (state.autoPlayNext) {
                                if (state.isShuffleEnabled && state.playbackQueue.size > 1) {
                                    playNextInQueue()
                                } else if (state.currentQueueIndex in 0 until state.playbackQueue.lastIndex) {
                                    playQueueIndex(state.currentQueueIndex + 1)
                                }
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            playerController.state
                .map { it.errorSequence }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    val pState = playerController.state.value
                    val media = _uiState.value.activeMedia ?: return@collect
                    if (pState.httpStatusCode == 403 &&
                        media.localFilePath.isNullOrBlank() &&
                        media.sourceUrl.isNotBlank() &&
                        http403RetriedUrls.add(media.sourceUrl)
                    ) {
                        repository.invalidateStreamCache(media.sourceUrl, media.isAudioOnly)
                        _events.emit("Link expired — refreshing stream...")
                        playFromUrl(
                            url = media.sourceUrl,
                            preview = media,
                            startPositionMs = pState.currentPositionMs,
                            queue = _uiState.value.playbackQueue,
                            preferAudio = media.isAudioOnly,
                            forceRefresh = true
                        )
                    }
                }
        }
        // Hydrate cached Music Home off the main thread so startup stays jank-free and shows content immediately
        viewModelScope.launch {
            val cachedHome = withContext(Dispatchers.IO) {
                MusicHomeCache.load(application)
            }
            if (cachedHome != null) {
                _uiState.update { state ->
                    state.copy(
                        exploreSections = cachedHome.sections,
                        musicState = state.musicState.copy(
                            chips = if (cachedHome.chips.isNotEmpty()) cachedHome.chips else state.musicState.chips,
                            sections = cachedHome.sections,
                            isLoadingHome = false,
                            homeError = null
                        )
                    )
                }
            }
            loadMusicHome(silentRefresh = cachedHome != null)
        }
    }

    @OptIn(UnstableApi::class)
    private fun attachEqualizerListener() {
        playerController.exoPlayer.addListener(object : androidx.media3.common.Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId > 0) equalizerController.attachToSession(audioSessionId)
            }
        })
    }

    @OptIn(UnstableApi::class)
    private fun syncEqualizerSession() {
        val sid = playerController.exoPlayer.audioSessionId
        if (sid > 0) equalizerController.attachToSession(sid)
    }

    private val http403RetriedUrls = mutableSetOf<String>()

    private var searchNextPage: Page? = null
    private var selectedKioskNextPage: Page? = null
    private var selectedKioskId: String? = null
    private var suggestionJob: Job? = null
    private var lyricsJob: Job? = null
    private var channelTabHandlers: Map<String, ListLinkHandler> = emptyMap()
    private var channelNextPage: Page? = null

    // InnerTubeX YouTube Music pagination tokens
    private var musicHomeContinuation: PageContinuation? = null
    private var musicSearchContinuation: PageContinuation? = null
    private var musicPlaylistContinuation: PageContinuation? = null
    private var musicQueueContinuation: PageContinuation? = null
    private var activeLyricsBrowseId: String? = null
    private var lastLoadedRadioVideoId: String? = null
    private var pendingAlbumBrowseId: String? = null
    private var pendingPlaylistId: String? = null
    private var pendingArtistChannelId: String? = null
    private var pendingBrowseLink: BrowseLink? = null

    suspend fun resolveDirectStreamUrl(url: String): Result<String> =
        repository.resolveDirectStreamUrl(url)

    fun loadHomeFeed(forceRefresh: Boolean = false) {
        val current = _uiState.value
        if (!forceRefresh && !current.homeFeed.isEmpty && current.exploreSections.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingHomeFeed = forceRefresh || it.homeFeed.isEmpty,
                    isLoadingExplore = forceRefresh || it.exploreSections.isEmpty(),
                    exploreError = null
                )
            }
            coroutineScope {
                val newPipeDeferred = async {
                    if (forceRefresh || current.homeFeed.isEmpty) {
                        repository.buildHomeFeed()
                    } else {
                        current.homeFeed
                    }
                }
                val musicHomeDeferred = async {
                    if (forceRefresh || current.exploreSections.isEmpty()) {
                        ytMusicRepository.getHome()
                    } else {
                        null
                    }
                }
                val chartsDeferred = async {
                    if (forceRefresh || current.exploreChartsSections.isEmpty()) {
                        ytMusicRepository.getCharts(YtMusicRepository.INDIA_COUNTRY_CODE)
                    } else {
                        null
                    }
                }

                val feed = newPipeDeferred.await()
                val homeRes = musicHomeDeferred.await()
                val chartsRes = chartsDeferred.await()

                val homePage = homeRes?.getOrNull()
                val chartsPage = chartsRes?.getOrNull()
                val homeSections = homePage?.sections?.filter { s -> s.items.isNotEmpty() }
                val chartSections = chartsPage?.sections?.filter { s -> s.items.isNotEmpty() }

                if (homePage != null) {
                    musicHomeContinuation = homePage.continuation
                }

                _uiState.update { state ->
                    val nextExplore = homeSections ?: state.exploreSections
                    val nextCharts = chartSections ?: state.exploreChartsSections
                    val ms = state.musicState
                    val syncedMusic = if (homePage != null && (forceRefresh || ms.sections.isEmpty())) {
                        val nextChips = if (homePage.chips.isNotEmpty()) homePage.chips else ms.chips
                        if (nextExplore.isNotEmpty()) {
                            MusicHomeCache.save(getApplication(), nextChips, nextExplore)
                        }
                        ms.copy(
                            chips = nextChips,
                            sections = nextExplore,
                            hasMoreHome = homePage.continuation != null,
                            isLoadingHome = false,
                            homeError = if (nextExplore.isEmpty()) "No YouTube Music shelves returned." else null
                        )
                    } else {
                        ms
                    }
                    val finalMusic = if (chartSections != null && (forceRefresh || syncedMusic.chartsSections.isEmpty())) {
                        syncedMusic.copy(
                            chartsSections = nextCharts,
                            isLoadingCharts = false,
                            chartsError = null
                        )
                    } else {
                        syncedMusic
                    }
                    state.copy(
                        isLoadingHomeFeed = false,
                        homeFeed = feed,
                        isLoadingExplore = false,
                        exploreSections = nextExplore,
                        exploreChartsSections = nextCharts,
                        exploreError = if (nextExplore.isEmpty() && nextCharts.isEmpty()) {
                            homeRes?.exceptionOrNull()?.message ?: chartsRes?.exceptionOrNull()?.message
                        } else null,
                        musicState = finalMusic
                    )
                }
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
        if (destination == AppDestination.HOME) {
            loadMusicHome()
        }
        _uiState.update {
            it.copy(
                currentDestination = destination,
                isPlayerExpanded = false,
                isFullscreen = false,
                isSearchScreenOpen = false,
                channelOverlay = null,
                musicState = it.musicState.copy(isSearchOpen = false)
            )
        }
        if (destination == AppDestination.LIBRARY && _uiState.value.librarySelectedTab == 0) {
            refreshMyYtAppDirectory()
        }
    }

    fun selectLibraryTab(tab: Int) {
        val clamped = tab.coerceIn(-1, 4)
        _uiState.update { it.copy(librarySelectedTab = clamped) }
        if (clamped == 0) {
            refreshMyYtAppDirectory()
        }
    }

    fun openLibraryDownloads() {
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.LIBRARY,
                librarySelectedTab = 0,
                isPlayerExpanded = false,
                isFullscreen = false,
                isSearchScreenOpen = false,
                channelOverlay = null
            )
        }
        refreshMyYtAppDirectory()
    }

    // ---- Dedicated YouTube-Style Search Screen ----

    fun openSearchScreen() {
        openMusicSearch()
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

    // ---- Direct YouTube Music Artist Navigation (legacy YouTube channel overlay removed) ----

    fun openChannel(item: StreamMetadata) {
        val rawUrl = item.uploaderUrl.orEmpty()
        val channelId = extractYtChannelId(rawUrl)
        if (!channelId.isNullOrBlank()) {
            _uiState.update { it.copy(isPlayerExpanded = false, isFullscreen = false, channelOverlay = null) }
            openArtistFromDiscover(channelId)
            return
        }
        val artistQuery = item.uploader
            .substringBefore(",")
            .substringBefore("&")
            .substringBefore("feat.")
            .substringBefore("ft.")
            .trim()
        if (artistQuery.isBlank() || artistQuery.equals("YouTube Music", ignoreCase = true)) {
            viewModelScope.launch { _events.emit("Artist profile not available") }
            return
        }
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.HOME,
                isPlayerExpanded = false,
                isFullscreen = false,
                isSearchScreenOpen = false,
                channelOverlay = null
            )
        }
        loadMusicHome()
        updateMusic {
            it.copy(
                isLoadingArtist = true,
                activeArtistPage = null,
                artistError = null,
                activeAlbumPage = null,
                activePlaylistPage = null
            )
        }
        viewModelScope.launch {
            val found = ytMusicRepository.search(artistQuery, SearchFilter.ARTISTS)
                .getOrNull()
                ?.items
                ?.filterIsInstance<com.metrolist.innertubex.pages.ArtistItem>()
                ?.firstOrNull()
            if (found != null && found.id.isNotBlank()) {
                openArtist(found.id)
            } else {
                updateMusic {
                    it.copy(
                        isLoadingArtist = false,
                        artistError = "Could not find $artistQuery on YouTube Music."
                    )
                }
            }
        }
    }

    fun openChannel(url: String, name: String, avatarUrl: String? = null) {
        openChannel(
            StreamMetadata(
                id = "",
                sourceUrl = "",
                title = name,
                uploader = name,
                uploaderUrl = url,
                uploaderAvatarUrl = avatarUrl,
                isAudioOnly = true
            )
        )
    }

    fun openArtistByName(artistName: String) {
        val clean = artistName.trim()
        if (clean.isBlank() || clean.equals("YouTube Music", ignoreCase = true)) {
            viewModelScope.launch { _events.emit("Artist profile not available") }
            return
        }
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.HOME,
                isPlayerExpanded = false,
                isFullscreen = false,
                isSearchScreenOpen = false,
                channelOverlay = null
            )
        }
        loadMusicHome(silentRefresh = _uiState.value.musicState.sections.isNotEmpty())
        updateMusic {
            it.copy(
                isLoadingArtist = true,
                activeArtistPage = null,
                artistError = null,
                activeAlbumPage = null,
                activePlaylistPage = null
            )
        }
        viewModelScope.launch {
            val found = ytMusicRepository.search(clean, SearchFilter.ARTISTS)
                .getOrNull()
                ?.items
                ?.filterIsInstance<com.metrolist.innertubex.pages.ArtistItem>()
                ?.firstOrNull()
            if (found != null && found.id.isNotBlank()) {
                openArtist(found.id)
            } else {
                updateMusic {
                    it.copy(
                        isLoadingArtist = false,
                        artistError = "Could not find $clean on YouTube Music."
                    )
                }
            }
        }
    }

    // ---- Local User Playlists ----

    fun createPlaylist(name: String, initialSong: StreamMetadata? = null) {
        val created = userPlaylistsStore.createPlaylist(name, initialSong)
        viewModelScope.launch {
            _events.emit(
                if (initialSong != null) "Saved to \"${created.name}\""
                else "Created playlist \"${created.name}\""
            )
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        userPlaylistsStore.renamePlaylist(playlistId, newName)
    }

    fun deletePlaylist(playlistId: String) {
        userPlaylistsStore.deletePlaylist(playlistId)
        viewModelScope.launch { _events.emit("Playlist deleted") }
    }

    fun addSongToPlaylist(playlistId: String, song: StreamMetadata) {
        val added = userPlaylistsStore.addSongToPlaylist(playlistId, song)
        val plName = userPlaylists.value.firstOrNull { it.id == playlistId }?.name ?: "playlist"
        viewModelScope.launch {
            _events.emit(if (added) "Added to \"$plName\"" else "Already in \"$plName\"")
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        userPlaylistsStore.removeSongFromPlaylist(playlistId, songId)
    }

    private var lastCommunityArtist: String? = "__INIT__"
    private var communityFetchJob: Job? = null
    private var lastSimilarArtistsSeed: String? = null
    private var similarArtistsFetchJob: Job? = null
    private var lastQuickPicksSeedVideoId: String? = null
    private var quickPicksFetchJob: Job? = null

    fun refreshCommunityPlaylists() {
        val topArtist = history.value.firstOrNull {
            it.uploader.isNotBlank() && !it.uploader.equals("YouTube Music", ignoreCase = true)
        }?.uploader?.substringBefore(",")?.trim()?.takeIf { it.isNotBlank() }
        lastCommunityArtist = topArtist
        loadCommunityPlaylists(topArtist)
    }

    fun refreshSimilarArtists() {
        val topArtist = history.value.firstOrNull {
            it.uploader.isNotBlank() && !it.uploader.equals("YouTube Music", ignoreCase = true)
        }?.uploader?.substringBefore(",")?.trim()?.takeIf { it.isNotBlank() }
            ?: _uiState.value.musicState.similarArtistsSeedName
        if (topArtist.isNullOrBlank()) return
        lastSimilarArtistsSeed = topArtist
        loadSimilarArtists(topArtist)
    }

    fun refreshQuickPicks() {
        val latest = history.value.firstOrNull { it.videoId.isNotBlank() }
        val seedId = latest?.videoId ?: return
        lastQuickPicksSeedVideoId = seedId
        loadQuickPicks(seedId, latest.title)
    }

    private fun loadSimilarArtists(artistName: String) {
        similarArtistsFetchJob?.cancel()
        similarArtistsFetchJob = viewModelScope.launch {
            updateMusic { it.copy(isLoadingSimilarArtists = true, similarArtistsError = null) }
            personalizedRepository.refreshSimilarArtists(artistName)
                .onSuccess { fetched ->
                    updateMusic { state ->
                        state.copy(
                            similarArtists = if (fetched.isNotEmpty()) fetched else state.similarArtists,
                            similarArtistsSeedName = if (fetched.isNotEmpty()) artistName else state.similarArtistsSeedName,
                            isLoadingSimilarArtists = false,
                            similarArtistsError = null
                        )
                    }
                }
                .onFailure { err ->
                    updateMusic { state ->
                        state.copy(
                            isLoadingSimilarArtists = false,
                            similarArtistsError = if (state.similarArtists.isEmpty()) {
                                err.localizedMessage ?: "Failed to load similar artists"
                            } else null
                        )
                    }
                }
        }
    }

    private fun loadQuickPicks(seedVideoId: String, seedTitle: String?) {
        quickPicksFetchJob?.cancel()
        quickPicksFetchJob = viewModelScope.launch {
            updateMusic { it.copy(isLoadingQuickPicks = true, quickPicksError = null) }
            personalizedRepository.refreshQuickPicks(seedVideoId, seedTitle)
                .onSuccess { fetched ->
                    updateMusic { state ->
                        state.copy(
                            quickPicks = if (fetched.isNotEmpty()) fetched else state.quickPicks,
                            quickPicksSeedTitle = if (fetched.isNotEmpty()) seedTitle?.takeIf { s -> s.isNotBlank() } else state.quickPicksSeedTitle,
                            isLoadingQuickPicks = false,
                            quickPicksError = null
                        )
                    }
                }
                .onFailure { err ->
                    updateMusic { state ->
                        state.copy(
                            isLoadingQuickPicks = false,
                            quickPicksError = if (state.quickPicks.isEmpty()) {
                                err.localizedMessage ?: "Failed to load quick picks"
                            } else null
                        )
                    }
                }
        }
    }

    fun playAllQuickPicks(startTrack: CommunityTrack? = null) {
        val tracks = _uiState.value.musicState.quickPicks
        if (tracks.isEmpty()) return
        val queue = tracks.map { track ->
            StreamMetadata(
                id = track.videoId,
                sourceUrl = "https://music.youtube.com/watch?v=${track.videoId}",
                title = track.title.ifBlank { "Untitled Song" },
                uploader = track.artist.ifBlank { "YouTube Music" },
                thumbnailUrl = track.thumbnailUrl.takeIf { it.isNotBlank() },
                isAudioOnly = true
            )
        }
        val target = startTrack?.let { st -> queue.firstOrNull { it.id == st.videoId } } ?: queue.first()
        _uiState.update {
            it.copy(
                queueSourceLabel = "Playing from Quick picks",
                isPlayerExpanded = true
            )
        }
        playMetadata(target, startPositionMs = 0L, queue = queue, preferAudio = true)
    }

    fun clearPersonalizedCache() {
        viewModelScope.launch {
            personalizedRepository.clearAll()
            lastQuickPicksSeedVideoId = null
            lastSimilarArtistsSeed = null
            updateMusic {
                it.copy(
                    quickPicks = emptyList(),
                    quickPicksSeedTitle = null,
                    quickPicksCachedAt = null,
                    quickPicksError = null,
                    similarArtists = emptyList(),
                    similarArtistsSeedName = null,
                    similarArtistsCachedAt = null,
                    similarArtistsError = null
                )
            }
            _events.emit("Local discovery cache cleared")
        }
    }

    private fun loadCommunityPlaylists(artistQuery: String?) {
        communityFetchJob?.cancel()
        communityFetchJob = viewModelScope.launch {
            updateMusic { it.copy(isLoadingCommunity = true, communityError = null) }
            runCatching {
                ytMusicRepository.fetchCommunityPlaylists(artistQuery)
            }.onSuccess { playlists ->
                updateMusic {
                    it.copy(
                        communityPlaylists = playlists,
                        isLoadingCommunity = false,
                        communityError = null
                    )
                }
            }.onFailure { err ->
                updateMusic {
                    it.copy(
                        isLoadingCommunity = false,
                        communityError = err.localizedMessage ?: "Failed to load community picks"
                    )
                }
            }
        }
    }

    fun playCommunityTrack(track: CommunityTrack) {
        if (track.videoId.isBlank()) return
        val meta = StreamMetadata(
            id = track.videoId,
            sourceUrl = "https://music.youtube.com/watch?v=${track.videoId}",
            title = track.title.ifBlank { "Untitled Song" },
            uploader = track.artist.ifBlank { "YouTube Music" },
            thumbnailUrl = track.thumbnailUrl.takeIf { it.isNotBlank() },
            isAudioOnly = true
        )
        playRelatedWithRadio(meta)
    }

    fun playCommunityPlaylist(playlist: CommunityPlaylist, startRadio: Boolean = false) {
        if (playlist.tracks.isNotEmpty() && !startRadio) {
            val queue = playlist.tracks.map { track ->
                StreamMetadata(
                    id = track.videoId,
                    sourceUrl = "https://music.youtube.com/watch?v=${track.videoId}",
                    title = track.title.ifBlank { "Untitled Song" },
                    uploader = track.artist.ifBlank { "YouTube Music" },
                    thumbnailUrl = track.thumbnailUrl.takeIf { it.isNotBlank() },
                    isAudioOnly = true
                )
            }
            _uiState.update {
                it.copy(
                    queueSourceLabel = "Playing from ${playlist.title}",
                    isPlayerExpanded = true
                )
            }
            playMetadata(queue.first(), startPositionMs = 0L, queue = queue, preferAudio = true)
            return
        }
        viewModelScope.launch {
            val page = ytMusicRepository.getPlaylist(playlist.browseId).getOrNull()
            val songs = page?.items?.items?.filterIsInstance<SongItem>().orEmpty()
            if (songs.isNotEmpty()) {
                if (startRadio) {
                    startRadioFromSong(songs.first())
                } else {
                    val queue = songs.map { it.toStreamMetadata().copy(isAudioOnly = true) }
                    _uiState.update {
                        it.copy(
                            queueSourceLabel = "Playing from ${playlist.title}",
                            isPlayerExpanded = true
                        )
                    }
                    playMetadata(queue.first(), startPositionMs = 0L, queue = queue, preferAudio = true)
                }
            } else if (playlist.tracks.isNotEmpty()) {
                playCommunityTrack(playlist.tracks.first())
            } else {
                _events.emit("Unable to load tracks for ${playlist.title}")
            }
        }
    }

    fun saveCommunityPlaylist(playlist: CommunityPlaylist) {
        viewModelScope.launch {
            val page = ytMusicRepository.getPlaylist(playlist.browseId).getOrNull()
            val fetchedSongs = page?.items?.items?.filterIsInstance<SongItem>().orEmpty()
            val metaSongs = if (fetchedSongs.isNotEmpty()) {
                fetchedSongs.map { it.toStreamMetadata().copy(isAudioOnly = true) }
            } else {
                playlist.tracks.map { track ->
                    StreamMetadata(
                        id = track.videoId,
                        sourceUrl = "https://music.youtube.com/watch?v=${track.videoId}",
                        title = track.title.ifBlank { "Untitled Song" },
                        uploader = track.artist.ifBlank { "YouTube Music" },
                        thumbnailUrl = track.thumbnailUrl.takeIf { it.isNotBlank() },
                        isAudioOnly = true
                    )
                }
            }
            if (metaSongs.isEmpty()) {
                _events.emit("No songs to save")
                return@launch
            }
            val saved = userPlaylistsStore.createPlaylistWithSongs(playlist.title.ifBlank { "Community Playlist" }, metaSongs)
            _events.emit("Saved \"${saved.name}\" (${saved.songs.size} songs) to Library")
        }
    }

    fun saveSongsAsPlaylist(name: String, songs: List<SongItem>) {
        if (songs.isEmpty()) {
            viewModelScope.launch { _events.emit("No songs to save") }
            return
        }
        val cleanName = name.trim().ifBlank { "Saved Playlist" }
        val metaSongs = songs.map { it.toStreamMetadata().copy(isAudioOnly = true) }
        val saved = userPlaylistsStore.createPlaylistWithSongs(cleanName, metaSongs)
        viewModelScope.launch {
            _events.emit("Saved \"${saved.name}\" (${saved.songs.size} songs) to Library")
        }
    }

    fun playUserPlaylist(playlist: UserPlaylist, startIndex: Int = 0, shuffle: Boolean = false) {
        if (playlist.songs.isEmpty()) return
        val ordered = if (shuffle) playlist.songs.shuffled() else playlist.songs
        val idx = if (shuffle) 0 else startIndex.coerceIn(0, ordered.lastIndex)
        val target = ordered[idx].copy(isAudioOnly = true)
        _uiState.update {
            it.copy(
                queueSourceLabel = "Playing from ${playlist.name}",
                isPlayerExpanded = true,
                isShuffleEnabled = shuffle
            )
        }
        playMetadata(target, startPositionMs = 0L, queue = ordered.map { it.copy(isAudioOnly = true) }, preferAudio = true)
        val videoId = YtMusicRepository.extractVideoId(target.sourceUrl.ifBlank { target.id })
        if (videoId.isNotBlank()) {
            loadRadioAndLyrics(
                videoId = videoId,
                replacePlaybackQueue = false,
                appendToPlaybackQueue = false,
                trackTitle = target.title,
                trackArtist = target.uploader,
                trackDurationMs = target.durationSec * 1000L
            )
        }
    }

    // ---- Equalizer ----

    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerController.setEnabled(enabled)
    }

    fun applyEqualizerPreset(preset: EqPreset) {
        equalizerController.applyPreset(preset)
    }

    fun setEqualizerBandLevel(bandIndex: Short, levelMb: Short) {
        equalizerController.setBandLevel(bandIndex, levelMb)
    }

    private fun extractYtChannelId(url: String): String? {
        if (url.isBlank()) return null
        val trimmed = url.trim()
        if (trimmed.startsWith("UC") && trimmed.length >= 16 && !trimmed.contains("/")) {
            return trimmed
        }
        val marker = "/channel/"
        val idx = trimmed.indexOf(marker)
        if (idx >= 0) {
            return trimmed.substring(idx + marker.length)
                .substringBefore("/")
                .substringBefore("?")
                .takeIf { it.isNotBlank() }
        }
        return null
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
        queue: List<StreamMetadata>? = null,
        preferAudio: Boolean = false,
        forceRefresh: Boolean = false
    ) {
        val normalized = FormatUtils.normalizeUrl(url)
        if (!forceRefresh) {
            http403RetriedUrls.remove(normalized)
        }
        val previewItem = preview ?: StreamMetadata(
            id = normalized.hashCode().toString(),
            sourceUrl = normalized,
            title = "Resolving stream...",
            uploader = "Tubexd",
            isAudioOnly = preferAudio
        )
        val resolvedQueue = when {
            !queue.isNullOrEmpty() -> queue
            else -> listOf(previewItem)
        }
        val resolvedIndex = resolvedQueue.indexOfFirst {
            it.sourceUrl == normalized || it.id == previewItem.id
        }.let { if (it >= 0) it else 0 }

        // 0ms instant start when next track URL was already preloaded in memory cache
        val cachedUrl = if (!forceRefresh && preview != null) {
            repository.getCachedStreamUrl(normalized, preferAudio)
        } else null

        val nextVideoId = YtMusicRepository.extractVideoId(normalized.ifBlank { previewItem.id })
        if (nextVideoId.isNotBlank() && _uiState.value.musicState.lyricsVideoId != nextVideoId) {
            resetLyricsForTrack(nextVideoId)
        }

        if (!cachedUrl.isNullOrBlank()) {
            val instantMedia = previewItem.copy(
                directPlayUrl = cachedUrl,
                isAudioOnly = previewItem.isAudioOnly || preferAudio
            )
            _uiState.update {
                it.copy(
                    isResolvingStream = false,
                    searchError = null,
                    activeMedia = instantMedia,
                    playbackQueue = resolvedQueue.map { entry ->
                        if (entry.sourceUrl == normalized) instantMedia else entry
                    },
                    currentQueueIndex = resolvedIndex,
                    isPlayerExpanded = true
                )
            }
            playerController.playRemoteUrl(cachedUrl, startPositionMs)
            val st = _uiState.value
            preloadNextTrackInQueue(
                queue = st.playbackQueue,
                currentIndex = st.currentQueueIndex,
                preferAudio = preferAudio || instantMedia.isAudioOnly
            )
            val seedId = YtMusicRepository.extractVideoId(instantMedia.sourceUrl.ifBlank { instantMedia.id })
            if (seedId.isNotBlank() && (instantMedia.isAudioOnly || preferAudio)) {
                startLyricsFetch(
                    videoId = seedId,
                    trackTitle = instantMedia.title,
                    trackArtist = instantMedia.uploader,
                    trackDurationMs = instantMedia.durationSec * 1000L,
                    browseId = null
                )
            }
            if (st.autoPlayNext &&
                (instantMedia.isAudioOnly || preferAudio) &&
                st.currentQueueIndex >= 0 &&
                st.currentQueueIndex >= st.playbackQueue.lastIndex - 2
            ) {
                if (seedId.isNotBlank()) {
                    loadRadioAndLyrics(
                        videoId = seedId,
                        replacePlaybackQueue = false,
                        appendToPlaybackQueue = true,
                        trackTitle = instantMedia.title,
                        trackArtist = instantMedia.uploader,
                        trackDurationMs = instantMedia.durationSec * 1000L
                    )
                }
            }
            viewModelScope.launch { repository.recordWatchHistory(instantMedia) }
            return
        }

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
            val result = repository.resolveStreamAndRelated(
                url = normalized,
                preferAudio = preferAudio,
                forceRefresh = forceRefresh
            )
            result.fold(
                onSuccess = { data ->
                    val resolvedInfo = data.metadata
                    val streamUrl = data.streamUrl ?: resolvedInfo?.directPlayUrl
                    val baseInfo = resolvedInfo ?: previewItem.copy(
                        directPlayUrl = streamUrl,
                        isAudioOnly = previewItem.isAudioOnly || preferAudio
                    )
                    val mergedInfo = baseInfo.copy(
                        directPlayUrl = streamUrl,
                        uploaderAvatarUrl = baseInfo.uploaderAvatarUrl ?: previewItem.uploaderAvatarUrl,
                        uploaderUrl = baseInfo.uploaderUrl ?: previewItem.uploaderUrl,
                        isUploaderVerified = baseInfo.isUploaderVerified || previewItem.isUploaderVerified,
                        metaText = baseInfo.metaText ?: previewItem.metaText,
                        durationLabel = baseInfo.durationLabel ?: previewItem.durationLabel,
                        isLive = baseInfo.isLive || previewItem.isLive,
                        isAudioOnly = baseInfo.isAudioOnly || previewItem.isAudioOnly || preferAudio
                    )
                    val newPipeRelated = data.related.map { it.copy(isAudioOnly = mergedInfo.isAudioOnly || preferAudio) }

                    if (streamUrl.isNullOrBlank()) {
                        _uiState.update { it.copy(isResolvingStream = false, activeMedia = mergedInfo) }
                        _events.emit("No direct playable stream URL found — try another track.")
                    } else {
                        _uiState.update { current ->
                            if (current.activeMedia?.sourceUrl != normalized) {
                                return@update current
                            }
                            var updatedQueue = current.playbackQueue.map { entry ->
                                if (entry.sourceUrl == normalized) mergedInfo else entry
                            }
                            // Immediately enrich queue with real NewPipe related songs when starting a single song
                            if (current.autoPlayNext && updatedQueue.size <= 1 && newPipeRelated.isNotEmpty()) {
                                val existingIds = updatedQueue.map { it.id }.toSet()
                                updatedQueue = updatedQueue + newPipeRelated.filter { it.id !in existingIds }
                            }
                            current.copy(
                                isResolvingStream = false,
                                activeMedia = mergedInfo,
                                playbackQueue = updatedQueue,
                                isPlayerExpanded = true
                            )
                        }
                        if (newPipeRelated.isNotEmpty() && _uiState.value.activeMedia?.sourceUrl == normalized) {
                            updateMusic { ms ->
                                if (ms.radioQueue.isEmpty() || ms.radioQueue.firstOrNull()?.id != newPipeRelated.firstOrNull()?.id) {
                                    ms.copy(
                                        radioQueue = (ms.radioQueue + newPipeRelated).distinctBy { it.id },
                                        radioError = null
                                    )
                                } else ms
                            }
                        }
                        if (_uiState.value.activeMedia?.sourceUrl == normalized) {
                            playerController.playRemoteUrl(streamUrl, startPositionMs)
                            val st = _uiState.value
                            preloadNextTrackInQueue(
                                queue = st.playbackQueue,
                                currentIndex = st.currentQueueIndex,
                                preferAudio = preferAudio || mergedInfo.isAudioOnly
                            )
                            val seedId = YtMusicRepository.extractVideoId(mergedInfo.sourceUrl.ifBlank { mergedInfo.id })
                            if (seedId.isNotBlank() && (mergedInfo.isAudioOnly || preferAudio)) {
                                startLyricsFetch(
                                    videoId = seedId,
                                    trackTitle = mergedInfo.title,
                                    trackArtist = mergedInfo.uploader,
                                    trackDurationMs = mergedInfo.durationSec * 1000L,
                                    browseId = activeLyricsBrowseId
                                )
                            }
                            // Infinite Auto-Play: fetch more Radio tracks when near the end of the queue
                            if (st.autoPlayNext &&
                                (mergedInfo.isAudioOnly || preferAudio) &&
                                st.currentQueueIndex >= 0 &&
                                st.currentQueueIndex >= st.playbackQueue.lastIndex - 2
                            ) {
                                if (seedId.isNotBlank()) {
                                    loadRadioAndLyrics(
                                        videoId = seedId,
                                        replacePlaybackQueue = false,
                                        appendToPlaybackQueue = true,
                                        trackTitle = mergedInfo.title,
                                        trackArtist = mergedInfo.uploader,
                                        trackDurationMs = mergedInfo.durationSec * 1000L
                                    )
                                }
                            }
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
        queue: List<StreamMetadata>? = null,
        preferAudio: Boolean = true
    ) {
        val audioItem = item.copy(isAudioOnly = true)
        val audioQueue = queue?.map { it.copy(isAudioOnly = true) }
        if (!audioItem.localFilePath.isNullOrBlank()) {
            playOfflineMetadata(audioItem, startPositionMs, audioQueue)
        } else {
            playFromUrl(
                url = audioItem.sourceUrl,
                preview = audioItem,
                startPositionMs = startPositionMs,
                queue = audioQueue,
                preferAudio = true
            )
        }
    }

    fun playQueueIndex(index: Int) {
        val queue = _uiState.value.playbackQueue
        if (index !in queue.indices) return
        val next = queue[index]
        playMetadata(item = next, startPositionMs = 0L, queue = queue, preferAudio = true)
    }

    fun playNextInQueue() {
        val state = _uiState.value
        val queue = state.playbackQueue
        if (queue.isEmpty()) return
        if (state.isShuffleEnabled && queue.size > 1) {
            val candidates = queue.indices.filter { it != state.currentQueueIndex }
            playQueueIndex(candidates.random())
        } else if (state.currentQueueIndex + 1 in queue.indices) {
            playQueueIndex(state.currentQueueIndex + 1)
        } else if (state.repeatMode == RepeatMode.ALL) {
            playQueueIndex(0)
        }
    }

    fun playPreviousInQueue() {
        val state = _uiState.value
        if (playerController.state.value.currentPositionMs > 3_000L) {
            playerController.seekTo(0L)
            return
        }
        if (state.currentQueueIndex - 1 in state.playbackQueue.indices) {
            playQueueIndex(state.currentQueueIndex - 1)
        } else if (state.repeatMode == RepeatMode.ALL && state.playbackQueue.isNotEmpty()) {
            playQueueIndex(state.playbackQueue.lastIndex)
        }
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update { state ->
            val next = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            state.copy(repeatMode = next)
        }
    }

    fun toggleAutoPlayNext() {
        val nextEnabled = !_uiState.value.autoPlayNext
        _uiState.update { it.copy(autoPlayNext = nextEnabled) }
        // If user just turned Auto-play ON near end of queue, immediately top up radio tracks
        if (nextEnabled) {
            val st = _uiState.value
            val active = st.activeMedia
            if (active != null &&
                active.isAudioOnly &&
                active.localFilePath.isNullOrBlank() &&
                st.currentQueueIndex >= st.playbackQueue.lastIndex - 2
            ) {
                val seedId = YtMusicRepository.extractVideoId(active.sourceUrl.ifBlank { active.id })
                if (seedId.isNotBlank()) {
                    loadRadioAndLyrics(
                        videoId = seedId,
                        replacePlaybackQueue = false,
                        appendToPlaybackQueue = true
                    )
                }
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        _uiState.update { state ->
            val list = state.playbackQueue
            if (fromIndex !in list.indices || toIndex !in list.indices) return@update state
            val mutable = list.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            val updatedCurrent = when (state.currentQueueIndex) {
                fromIndex -> toIndex
                in (toIndex until fromIndex) -> state.currentQueueIndex + 1
                in (fromIndex + 1..toIndex) -> state.currentQueueIndex - 1
                else -> state.currentQueueIndex
            }
            state.copy(
                playbackQueue = mutable,
                currentQueueIndex = updatedCurrent
            )
        }
    }

    fun removeQueueItem(index: Int) {
        _uiState.update { state ->
            val list = state.playbackQueue
            if (index !in list.indices || list.size <= 1) return@update state
            if (index == state.currentQueueIndex) return@update state
            val mutable = list.toMutableList()
            mutable.removeAt(index)
            val updatedCurrent = if (index < state.currentQueueIndex) {
                state.currentQueueIndex - 1
            } else {
                state.currentQueueIndex
            }
            state.copy(
                playbackQueue = mutable,
                currentQueueIndex = updatedCurrent
            )
        }
    }

    fun enqueueNext(item: StreamMetadata) {
        val normalizedItem = item.copy(isAudioOnly = item.isAudioOnly || _uiState.value.activeMedia?.isAudioOnly == true)
        _uiState.update { state ->
            if (state.playbackQueue.isEmpty()) {
                return@update state.copy(
                    playbackQueue = listOf(normalizedItem),
                    currentQueueIndex = 0
                )
            }
            val mutable = state.playbackQueue.toMutableList()
            val existingIdx = mutable.indexOfFirst { it.id == normalizedItem.id || it.sourceUrl == normalizedItem.sourceUrl }
            var currentIdx = state.currentQueueIndex
            if (existingIdx == currentIdx) {
                return@update state
            }
            if (existingIdx >= 0) {
                mutable.removeAt(existingIdx)
                if (existingIdx < currentIdx) currentIdx -= 1
            }
            val insertAt = (currentIdx + 1).coerceIn(0, mutable.size)
            mutable.add(insertAt, normalizedItem)
            state.copy(
                playbackQueue = mutable,
                currentQueueIndex = currentIdx
            )
        }
        _events.tryEmit("Added to Up Next")
    }

    private fun preloadNextTrackInQueue(
        queue: List<StreamMetadata>,
        currentIndex: Int,
        preferAudio: Boolean
    ) {
        val next = queue.getOrNull(currentIndex + 1) ?: return
        if (!next.localFilePath.isNullOrBlank() || next.sourceUrl.isBlank()) return
        viewModelScope.launch {
            repository.preloadNextStreamUrl(
                urlOrId = next.sourceUrl,
                preferAudio = next.isAudioOnly || preferAudio
            )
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
            isAudioOnly = entity.formatType == "AUDIO_MP3" || entity.formatType == FormatType.AUDIO_M4A.name,
            fileSizeLabel = if (entity.fileSizeBytes > 0) FormatUtils.formatBytes(entity.fileSizeBytes) else null
        )
        playOfflineMetadata(metadata)
    }

    fun playOfflineQueue(
        entities: List<DownloadEntity>,
        startIndex: Int = 0,
        shuffle: Boolean = false
    ) {
        val valid = entities.filter { !it.filePath.isNullOrBlank() }
        if (valid.isEmpty()) {
            _events.tryEmit("No playable offline downloads found.")
            return
        }
        val mapped = valid.map { entity ->
            StreamMetadata(
                id = entity.processId,
                sourceUrl = entity.videoUrl,
                localFilePath = entity.filePath,
                title = entity.title,
                uploader = entity.uploader,
                thumbnailUrl = entity.thumbnailUrl,
                durationSec = entity.durationSec,
                isAudioOnly = entity.formatType == "AUDIO_MP3" || entity.formatType == FormatType.AUDIO_M4A.name,
                fileSizeLabel = if (entity.fileSizeBytes > 0) FormatUtils.formatBytes(entity.fileSizeBytes) else null
            )
        }
        val ordered = if (shuffle) mapped.shuffled() else mapped
        val targetIndex = if (shuffle) 0 else startIndex.coerceIn(0, ordered.lastIndex)
        val first = ordered[targetIndex]
        _uiState.update {
            it.copy(
                playbackQueue = ordered,
                currentQueueIndex = targetIndex,
                isShuffleEnabled = shuffle,
                queueSourceLabel = if (shuffle) "Downloads (Shuffle)" else "Downloads"
            )
        }
        playOfflineMetadata(first, queue = ordered)
    }

    fun playLocalMediaFile(file: LocalMediaFile) {
        val metadata = StreamMetadata(
            id = file.absolutePath.hashCode().toString(),
            sourceUrl = file.absolutePath,
            localFilePath = file.absolutePath,
            title = file.displayName,
            uploader = "Saved in Tubexd",
            isAudioOnly = file.isAudio,
            fileSizeLabel = FormatUtils.formatBytes(file.sizeBytes)
        )
        playOfflineMetadata(metadata)
    }

    fun playDeviceAudioQueue(tracks: List<StreamMetadata>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val ordered = if (shuffle) {
            tracks.shuffled()
        } else {
            tracks
        }
        val safeIndex = if (shuffle) 0 else startIndex.coerceIn(0, ordered.lastIndex)
        val first = ordered[safeIndex]
        _uiState.update {
            it.copy(
                isShuffleEnabled = shuffle,
                queueSourceLabel = "Playing from Local Device"
            )
        }
        playOfflineMetadata(first, queue = ordered)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun playOfflineMetadata(
        item: StreamMetadata,
        startPositionMs: Long = 0L,
        queue: List<StreamMetadata>? = null
    ) {
        val path = item.localFilePath ?: return
        val started = if (path.startsWith(MEDIA3_DOWNLOAD_URI_PREFIX)) {
            val downloadId = path.removePrefix(MEDIA3_DOWNLOAD_URI_PREFIX)
            val download = MusicDownloadManagerHolder.getDownload(getApplication(), downloadId)
            if (download != null) {
                playerController.playMedia3Download(
                    uri = download.request.uri,
                    customCacheKey = download.request.customCacheKey,
                    startPositionMs = startPositionMs
                )
                true
            } else {
                false
            }
        } else {
            playerController.playLocalFile(path, startPositionMs)
        }
        if (started) {
            resetLyricsForTrack(item.id)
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
        MediaPlaybackBridge.stop(getApplication())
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
        videoQuality: VideoQualityPreset
    ) {
        repository.enqueueDownload(
            DownloadRequestConfig(
                metadata = metadata,
                formatType = formatType,
                videoQuality = videoQuality,
                audioQuality = preferences.value.audioQuality
            )
        )
        _uiState.update {
            it.copy(
                downloadSheetTarget = null,
                isResolvingDownloadTarget = false
            )
        }
        val formatLabel = when (formatType) {
            FormatType.AUDIO_M4A -> "M4A Audio"
            FormatType.VIDEO_MP4 -> "MP4 (${videoQuality.badge})"
        }
        _events.tryEmit("Started $formatLabel: ${metadata.title.take(36)}")
    }

    fun quickDownload(metadata: StreamMetadata, formatType: FormatType) {
        val prefs = preferences.value
        startDownload(
            metadata = metadata,
            formatType = formatType,
            videoQuality = prefs.defaultVideoQuality
        )
    }

    fun downloadSongList(songs: List<SongItem>) {
        if (songs.isEmpty()) {
            _events.tryEmit("No songs to download")
            return
        }
        val prefs = preferences.value
        val uniqueSongs = songs.distinctBy { it.id }
        uniqueSongs.forEach { song ->
            val meta = song.toStreamMetadata().copy(isAudioOnly = true)
            repository.enqueueDownload(
                DownloadRequestConfig(
                    metadata = meta,
                    formatType = FormatType.AUDIO_M4A,
                    videoQuality = prefs.defaultVideoQuality,
                    audioQuality = prefs.audioQuality
                )
            )
        }
        _events.tryEmit(
            if (uniqueSongs.size == 1) "Started download: ${uniqueSongs.first().title.take(36)}"
            else "Queued ${uniqueSongs.size} songs for download"
        )
    }

    fun setDownloadFilter(filter: DownloadFilter) {
        _uiState.update { it.copy(downloadFilter = filter) }
    }

    fun cancelDownload(processId: String) {
        repository.cancelDownload(processId)
        _events.tryEmit("Download cancelled")
    }

    fun cancelAllDownloads() {
        val active = allDownloads.value.filter {
            it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PROCESSING.name
        }
        if (active.isEmpty()) return
        active.forEach { repository.cancelDownload(it.processId) }
        _events.tryEmit(if (active.size == 1) "Download stopped" else "${active.size} downloads stopped")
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
        val format = if (entity.formatType == FormatType.AUDIO_M4A.name || entity.formatType == "AUDIO_MP3") {
            FormatType.AUDIO_M4A
        } else {
            FormatType.VIDEO_MP4
        }
        viewModelScope.launch {
            repository.deleteDownload(entity, deleteLocalFile = false)
            startDownload(
                metadata = metadata,
                formatType = format,
                videoQuality = prefs.defaultVideoQuality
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

    fun setPlayerStyle(style: com.example.data.model.PlayerStyle) {
        viewModelScope.launch { repository.setPlayerStyle(style) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 12)
        playerController.setCrossfadeSeconds(clamped)
        viewModelScope.launch { repository.setCrossfadeSeconds(clamped) }
    }

    fun setSkipSilence(enabled: Boolean) {
        playerController.setSkipSilenceEnabled(enabled)
        viewModelScope.launch { repository.setSkipSilence(enabled) }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setLiquidGlassEnabled(enabled) }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes == null || minutes <= 0) {
            _sleepTimerRemainingSec.value = null
            _events.tryEmit("Sleep timer turned off")
            return
        }
        val totalSeconds = minutes * 60L
        _sleepTimerRemainingSec.value = totalSeconds
        _events.tryEmit("Sleep timer set for $minutes min")
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                _sleepTimerRemainingSec.value = remaining
            }
            _sleepTimerRemainingSec.value = null
            playerController.pause()
            _events.tryEmit("Sleep timer paused playback")
        }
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

    fun setAudioQuality(preset: com.example.data.model.AudioQualityPreset) {
        viewModelScope.launch { repository.setAudioQuality(preset) }
    }

    fun setEmbedThumbnail(embed: Boolean) {
        viewModelScope.launch { repository.setEmbedThumbnail(embed) }
    }

    fun saveCookiesFromManager() {
        val file = YouTubeCookieManager.saveCookiesToFile(getApplication())
        val count = YouTubeCookieManager.getCookieCount(getApplication())
        _uiState.update { it.copy(savedCookieCount = count) }
        if (file != null && count > 0) {
            _events.tryEmit("Saved $count YouTube cookies privately")
        } else {
            _events.tryEmit("No YouTube cookies found yet — sign in first.")
        }
    }

    fun clearYouTubeCookies() {
        YouTubeCookieManager.clearCookies(getApplication())
        _uiState.update { it.copy(savedCookieCount = 0) }
        _events.tryEmit("Cleared saved YouTube cookies")
    }

    fun activeDownloadIds(downloads: List<DownloadEntity>): Set<String> {
        return downloads.filter {
            it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PROCESSING.name
        }.map { it.processId }.toSet()
    }

    // ---- InnerTubeX YouTube Music Features ----

    private inline fun updateMusic(crossinline transform: (MusicUiState) -> MusicUiState) {
        _uiState.update { it.copy(musicState = transform(it.musicState)) }
    }

    fun loadMusicHome(
        params: String? = _uiState.value.musicState.selectedChipParams,
        forceRefresh: Boolean = false,
        silentRefresh: Boolean = false
    ) {
        val ms = _uiState.value.musicState
        if (ms.isLoadingHome) return
        if (!forceRefresh && !silentRefresh && ms.sections.isNotEmpty() && params == ms.selectedChipParams) return
        musicHomeContinuation = null
        viewModelScope.launch {
            fetchMusicHomeInternal(params = params, forceRefresh = forceRefresh, silentRefresh = silentRefresh)
        }
    }

    suspend fun refreshMusicFeedSuspend(
        subTab: Int,
        cookie: String? = null,
        forceRefresh: Boolean = true
    ) {
        // cookie parameter is kept in sync with YouTubeAuthStore (attached dynamically by YtMusicRepository interceptor)
        when (subTab) {
            1 -> {
                val ms = _uiState.value.musicState
                if (ms.isLoadingCharts) return
                fetchMusicChartsInternal(
                    countryCode = YtMusicRepository.INDIA_COUNTRY_CODE,
                    forceRefresh = forceRefresh,
                    keepExisting = true
                )
            }
            2 -> {
                val ms = _uiState.value.musicState
                if (ms.isLoadingMoods) return
                fetchMusicMoodsInternal(
                    forceRefresh = forceRefresh,
                    keepExisting = true
                )
            }
            else -> {
                val ms = _uiState.value.musicState
                if (!forceRefresh && ms.isLoadingHome) return
                musicHomeContinuation = null
                fetchMusicHomeInternal(
                    params = ms.selectedChipParams,
                    forceRefresh = forceRefresh,
                    silentRefresh = ms.sections.isNotEmpty()
                )
            }
        }
    }

    private suspend fun fetchMusicHomeInternal(
        params: String?,
        forceRefresh: Boolean,
        silentRefresh: Boolean
    ) {
        if (!silentRefresh) {
            updateMusic {
                it.copy(
                    selectedChipParams = params,
                    isLoadingHome = true,
                    homeError = null,
                    sections = if (forceRefresh || params != it.selectedChipParams) emptyList() else it.sections
                )
            }
        } else {
            updateMusic { it.copy(selectedChipParams = params, isLoadingHome = true, homeError = null) }
        }
        val result = ytMusicRepository.getHome(params)
        result.fold(
            onSuccess = { page ->
                musicHomeContinuation = page.continuation
                val filteredSections = page.sections.filter { s -> s.items.isNotEmpty() }
                val nextChips = if (page.chips.isNotEmpty()) page.chips else _uiState.value.musicState.chips
                if (params == null && filteredSections.isNotEmpty()) {
                    MusicHomeCache.save(getApplication(), nextChips, filteredSections)
                }
                updateMusic { current ->
                    current.copy(
                        chips = if (page.chips.isNotEmpty()) page.chips else current.chips,
                        sections = if (filteredSections.isNotEmpty() || !silentRefresh) filteredSections else current.sections,
                        isLoadingHome = false,
                        hasMoreHome = page.continuation != null,
                        homeError = if (filteredSections.isEmpty() && current.sections.isEmpty()) "No YouTube Music shelves returned." else null
                    )
                }
            },
            onFailure = { err ->
                updateMusic {
                    it.copy(
                        isLoadingHome = false,
                        hasMoreHome = false,
                        homeError = if (it.sections.isEmpty()) {
                            err.message ?: "Unable to load YouTube Music right now."
                        } else null
                    )
                }
            }
        )
    }

    fun selectMusicChip(params: String?) {
        val current = _uiState.value.musicState.selectedChipParams
        val next = if (current == params) null else params
        loadMusicHome(params = next, forceRefresh = true)
    }

    fun loadMoreMusicHomeSections() {
        val ms = _uiState.value.musicState
        val cont = musicHomeContinuation ?: return
        if (ms.isLoadingHome || ms.isLoadingMoreHome || !ms.hasMoreHome) return
        viewModelScope.launch {
            updateMusic { it.copy(isLoadingMoreHome = true) }
            val result = ytMusicRepository.getMoreHomeSections(cont)
            result.fold(
                onSuccess = { page ->
                    musicHomeContinuation = page.continuation
                    updateMusic { current ->
                        current.copy(
                            sections = current.sections + page.sections.filter { s -> s.items.isNotEmpty() },
                            isLoadingMoreHome = false,
                            hasMoreHome = page.continuation != null
                        )
                    }
                },
                onFailure = {
                    updateMusic { it.copy(isLoadingMoreHome = false, hasMoreHome = false) }
                }
            )
        }
    }

    fun openMusicSearch() {
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.HOME,
                isSearchScreenOpen = false,
                isPlayerExpanded = false,
                channelOverlay = null,
                musicState = it.musicState.copy(
                    isSearchOpen = true,
                    activeAlbumPage = null,
                    albumError = null,
                    activePlaylistPage = null,
                    playlistError = null,
                    activeArtistPage = null,
                    artistError = null,
                    activeBrowsePage = null,
                    browseError = null
                )
            )
        }
    }

    fun closeMusicSearch() {
        suggestionJob?.cancel()
        updateMusic { it.copy(isSearchOpen = false, searchSuggestions = emptyList()) }
    }

    fun updateMusicSearchQuery(query: String) {
        updateMusic { it.copy(searchQuery = query, searchError = null) }
        suggestionJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty() || YtMusicRepository.isAlbumBrowseId(trimmed) || YtMusicRepository.isPlaylistId(trimmed)) {
            updateMusic { it.copy(searchSuggestions = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(200L)
            val list = repository.getSearchSuggestions(trimmed).take(6)
            if (_uiState.value.musicState.searchQuery.trim() == trimmed) {
                updateMusic { it.copy(searchSuggestions = list) }
            }
        }
    }

    fun removeMusicSearchHistoryItem(query: String) {
        viewModelScope.launch { repository.removeMusicSearchHistory(query) }
    }

    fun clearMusicSearchHistory() {
        viewModelScope.launch { repository.clearMusicSearchHistory() }
    }

    fun clearMusicSearch() {
        suggestionJob?.cancel()
        musicSearchContinuation = null
        updateMusic {
            it.copy(
                searchQuery = "",
                activeSearchQuery = "",
                searchResults = emptyList(),
                searchSuggestions = emptyList(),
                hasMoreSearch = false,
                isLoadingMoreSearch = false,
                searchError = null
            )
        }
    }

    fun selectMusicSearchAll() {
        val q = _uiState.value.musicState.activeSearchQuery
            .ifBlank { _uiState.value.musicState.searchQuery }
            .trim()
        updateMusic { it.copy(isAllSearchSelected = true) }
        if (q.isNotBlank()) {
            submitMusicSearch(q, SearchFilter.SONGS, forceAll = true)
        }
    }

    fun selectMusicSearchFilter(filter: SearchFilter) {
        val q = _uiState.value.musicState.activeSearchQuery
            .ifBlank { _uiState.value.musicState.searchQuery }
            .trim()
        updateMusic { it.copy(isAllSearchSelected = false, searchFilter = filter) }
        if (q.isNotBlank()) {
            submitMusicSearch(q, filter, forceAll = false)
        }
    }

    fun submitMusicSearch(
        rawQuery: String = _uiState.value.musicState.searchQuery,
        filter: SearchFilter = _uiState.value.musicState.searchFilter,
        forceAll: Boolean = _uiState.value.musicState.isAllSearchSelected
    ) {
        val query = rawQuery.trim()
        if (query.isBlank()) return
        if (YtMusicRepository.isAlbumBrowseId(query)) {
            openAlbum(query)
            return
        }
        if (YtMusicRepository.isPlaylistId(query)) {
            openPlaylist(query)
            return
        }
        suggestionJob?.cancel()
        musicSearchContinuation = null
        viewModelScope.launch {
            repository.addMusicSearchHistory(query)
            updateMusic {
                it.copy(
                    searchQuery = query,
                    activeSearchQuery = query,
                    isAllSearchSelected = forceAll,
                    searchFilter = filter,
                    isSearching = true,
                    searchResults = emptyList(),
                    searchSuggestions = emptyList(),
                    hasMoreSearch = false,
                    searchError = null
                )
            }
            if (forceAll) {
                coroutineScope {
                    val songsDeferred = async { ytMusicRepository.search(query, SearchFilter.SONGS) }
                    val artistsDeferred = async { ytMusicRepository.search(query, SearchFilter.ARTISTS) }
                    val albumsDeferred = async { ytMusicRepository.search(query, SearchFilter.ALBUMS) }

                    val songsResult = songsDeferred.await()
                    val artistsResult = artistsDeferred.await()
                    val albumsResult = albumsDeferred.await()

                    val songsPage = songsResult.getOrNull()
                    val songsList = songsPage?.let { p ->
                        if (p.items.isNotEmpty()) p.items else p.sections.flatMap { it.items }
                    }.orEmpty()
                    val artistsList = artistsResult.getOrNull()?.let { p ->
                        if (p.items.isNotEmpty()) p.items else p.sections.flatMap { it.items }
                    }.orEmpty()
                    val albumsList = albumsResult.getOrNull()?.let { p ->
                        if (p.items.isNotEmpty()) p.items else p.sections.flatMap { it.items }
                    }.orEmpty()

                    val merged = mutableListOf<YTItem>()
                    val seenIds = HashSet<String>()
                    fun addItem(item: YTItem) {
                        if (seenIds.add(item.id)) merged.add(item)
                    }
                    // Top songs first, then artists, albums, and remaining songs
                    songsList.take(4).forEach(::addItem)
                    artistsList.take(2).forEach(::addItem)
                    albumsList.take(2).forEach(::addItem)
                    songsList.drop(4).forEach(::addItem)
                    artistsList.drop(2).forEach(::addItem)
                    albumsList.drop(2).forEach(::addItem)

                    if (merged.isEmpty() && songsResult.isFailure) {
                        updateMusic {
                            it.copy(
                                isSearching = false,
                                hasMoreSearch = false,
                                searchError = songsResult.exceptionOrNull()?.message ?: "Music search failed. Please retry."
                            )
                        }
                    } else {
                        musicSearchContinuation = songsPage?.continuation
                        updateMusic {
                            it.copy(
                                isSearching = false,
                                searchResults = merged,
                                hasMoreSearch = songsPage?.continuation != null,
                                searchError = if (merged.isEmpty()) "No results found for \"$query\"." else null
                            )
                        }
                    }
                }
            } else {
                val result = ytMusicRepository.search(query, filter)
                result.fold(
                    onSuccess = { page ->
                        val items = if (page.items.isNotEmpty()) {
                            page.items
                        } else {
                            page.sections.flatMap { it.items }
                        }
                        musicSearchContinuation = page.continuation
                        updateMusic {
                            it.copy(
                                isSearching = false,
                                searchResults = items,
                                hasMoreSearch = page.continuation != null,
                                searchError = if (items.isEmpty()) "No results found for \"$query\"." else null
                            )
                        }
                    },
                    onFailure = { err ->
                        updateMusic {
                            it.copy(
                                isSearching = false,
                                hasMoreSearch = false,
                                searchError = err.message ?: "Music search failed. Please retry."
                            )
                        }
                    }
                )
            }
        }
    }

    fun loadMoreMusicSearch() {
        val ms = _uiState.value.musicState
        val cont = musicSearchContinuation ?: return
        if (ms.isSearching || ms.isLoadingMoreSearch || !ms.hasMoreSearch) return
        viewModelScope.launch {
            updateMusic { it.copy(isLoadingMoreSearch = true) }
            val result = ytMusicRepository.moreSearchResults(cont)
            result.fold(
                onSuccess = { page ->
                    musicSearchContinuation = page.continuation
                    updateMusic { current ->
                        current.copy(
                            isLoadingMoreSearch = false,
                            searchResults = current.searchResults + page.items,
                            hasMoreSearch = page.continuation != null
                        )
                    }
                },
                onFailure = {
                    updateMusic { it.copy(isLoadingMoreSearch = false, hasMoreSearch = false) }
                }
            )
        }
    }

    fun openAlbum(browseId: String) {
        if (browseId.isBlank()) return
        pendingAlbumBrowseId = browseId
        viewModelScope.launch {
            updateMusic {
                it.copy(
                    isLoadingAlbum = true,
                    activeAlbumPage = null,
                    albumError = null,
                    activePlaylistPage = null,
                    activeArtistPage = null
                )
            }
            val result = ytMusicRepository.getAlbum(browseId)
            if (pendingAlbumBrowseId != browseId) return@launch
            result.fold(
                onSuccess = { page ->
                    updateMusic {
                        it.copy(
                            isLoadingAlbum = false,
                            activeAlbumPage = page,
                            albumError = null
                        )
                    }
                },
                onFailure = { err ->
                    updateMusic {
                        it.copy(
                            isLoadingAlbum = false,
                            albumError = err.message ?: "Could not load album."
                        )
                    }
                }
            )
        }
    }

    fun retryAlbum() {
        pendingAlbumBrowseId?.let { openAlbum(it) }
    }

    fun closeAlbum() {
        pendingAlbumBrowseId = null
        updateMusic {
            it.copy(activeAlbumPage = null, isLoadingAlbum = false, albumError = null)
        }
    }

    fun openPlaylist(playlistId: String) {
        if (playlistId.isBlank()) return
        pendingPlaylistId = playlistId
        musicPlaylistContinuation = null
        viewModelScope.launch {
            updateMusic {
                it.copy(
                    isLoadingPlaylist = true,
                    activePlaylistPage = null,
                    activePlaylistItems = emptyList(),
                    hasMorePlaylist = false,
                    playlistError = null,
                    activeAlbumPage = null,
                    activeArtistPage = null
                )
            }
            val result = ytMusicRepository.getPlaylist(playlistId)
            if (pendingPlaylistId != playlistId) return@launch
            result.fold(
                onSuccess = { page ->
                    musicPlaylistContinuation = page.items.continuation
                    updateMusic {
                        it.copy(
                            isLoadingPlaylist = false,
                            activePlaylistPage = page,
                            activePlaylistItems = page.items.items,
                            hasMorePlaylist = page.items.continuation != null,
                            playlistError = null
                        )
                    }
                },
                onFailure = { err ->
                    updateMusic {
                        it.copy(
                            isLoadingPlaylist = false,
                            playlistError = err.message ?: "Could not load playlist."
                        )
                    }
                }
            )
        }
    }

    fun retryPlaylist() {
        pendingPlaylistId?.let { openPlaylist(it) }
    }

    fun loadMorePlaylistItems() {
        val ms = _uiState.value.musicState
        val cont = musicPlaylistContinuation ?: return
        if (ms.isLoadingPlaylist || ms.isLoadingMorePlaylist || !ms.hasMorePlaylist) return
        viewModelScope.launch {
            updateMusic { it.copy(isLoadingMorePlaylist = true) }
            val result = ytMusicRepository.getMorePlaylistItems(cont)
            result.fold(
                onSuccess = { page ->
                    musicPlaylistContinuation = page.continuation
                    updateMusic { current ->
                        current.copy(
                            isLoadingMorePlaylist = false,
                            activePlaylistItems = current.activePlaylistItems + page.items,
                            hasMorePlaylist = page.continuation != null
                        )
                    }
                },
                onFailure = {
                    updateMusic { it.copy(isLoadingMorePlaylist = false, hasMorePlaylist = false) }
                }
            )
        }
    }

    fun closePlaylist() {
        pendingPlaylistId = null
        musicPlaylistContinuation = null
        updateMusic {
            it.copy(
                activePlaylistPage = null,
                activePlaylistItems = emptyList(),
                isLoadingPlaylist = false,
                isLoadingMorePlaylist = false,
                hasMorePlaylist = false,
                playlistError = null
            )
        }
    }

    fun openArtist(channelId: String) {
        if (channelId.isBlank()) return
        pendingArtistChannelId = channelId
        viewModelScope.launch {
            updateMusic {
                it.copy(
                    isLoadingArtist = true,
                    activeArtistPage = null,
                    artistError = null,
                    activeAlbumPage = null,
                    activePlaylistPage = null
                )
            }
            val result = ytMusicRepository.getArtist(channelId)
            if (pendingArtistChannelId != channelId) return@launch
            result.fold(
                onSuccess = { page ->
                    updateMusic {
                        it.copy(
                            isLoadingArtist = false,
                            activeArtistPage = page,
                            artistError = null
                        )
                    }
                },
                onFailure = { err ->
                    updateMusic {
                        it.copy(
                            isLoadingArtist = false,
                            artistError = err.message ?: "Could not load artist page."
                        )
                    }
                }
            )
        }
    }

    fun retryArtist() {
        pendingArtistChannelId?.let { openArtist(it) }
    }

    fun closeArtist() {
        pendingArtistChannelId = null
        updateMusic {
            it.copy(activeArtistPage = null, isLoadingArtist = false, artistError = null)
        }
    }

    // ---- India Charts, Moods & Genres, Browse Links, and Shuffle ----

    fun selectMusicSubTab(tab: Int) {
        updateMusic { it.copy(musicSubTab = tab) }
        when (tab) {
            1 -> loadMusicCharts(forceRefresh = false)
            2 -> loadMusicMoods(forceRefresh = false)
        }
    }

    fun loadMusicCharts(countryCode: String = YtMusicRepository.INDIA_COUNTRY_CODE, forceRefresh: Boolean = false) {
        val ms = _uiState.value.musicState
        if (ms.isLoadingCharts) return
        if (!forceRefresh && ms.chartsSections.isNotEmpty()) return
        viewModelScope.launch {
            fetchMusicChartsInternal(countryCode = countryCode, forceRefresh = forceRefresh, keepExisting = false)
        }
    }

    private suspend fun fetchMusicChartsInternal(
        countryCode: String,
        forceRefresh: Boolean,
        keepExisting: Boolean
    ) {
        updateMusic {
            it.copy(
                isLoadingCharts = true,
                chartsError = null,
                chartsSections = if (forceRefresh && !keepExisting) emptyList() else it.chartsSections
            )
        }
        val result = ytMusicRepository.getCharts(countryCode)
        result.fold(
            onSuccess = { page ->
                val sections = page.sections.filter { s -> s.items.isNotEmpty() }
                updateMusic {
                    it.copy(
                        chartsSections = if (sections.isNotEmpty() || !keepExisting) sections else it.chartsSections,
                        isLoadingCharts = false,
                        chartsError = if (sections.isEmpty() && it.chartsSections.isEmpty()) "No India charts available right now." else null
                    )
                }
                _uiState.update { state ->
                    if (sections.isNotEmpty()) state.copy(exploreChartsSections = sections) else state
                }
            },
            onFailure = { err ->
                updateMusic {
                    it.copy(
                        isLoadingCharts = false,
                        chartsError = if (it.chartsSections.isEmpty()) {
                            err.message ?: "Could not load India charts."
                        } else null
                    )
                }
            }
        )
    }

    fun loadMusicMoods(forceRefresh: Boolean = false) {
        val ms = _uiState.value.musicState
        if (ms.isLoadingMoods) return
        if (!forceRefresh && ms.moodsSections.isNotEmpty()) return
        viewModelScope.launch {
            fetchMusicMoodsInternal(forceRefresh = forceRefresh, keepExisting = false)
        }
    }

    private suspend fun fetchMusicMoodsInternal(
        forceRefresh: Boolean,
        keepExisting: Boolean
    ) {
        updateMusic {
            it.copy(
                isLoadingMoods = true,
                moodsError = null,
                moodsSections = if (forceRefresh && !keepExisting) emptyList() else it.moodsSections
            )
        }
        val result = ytMusicRepository.getMoodsAndGenres()
        result.fold(
            onSuccess = { page ->
                val sections = page.sections.filter { s -> s.items.isNotEmpty() }
                updateMusic {
                    it.copy(
                        moodsSections = if (sections.isNotEmpty() || !keepExisting) sections else it.moodsSections,
                        isLoadingMoods = false,
                        moodsError = if (sections.isEmpty() && it.moodsSections.isEmpty()) "No moods or genres returned." else null
                    )
                }
            },
            onFailure = { err ->
                updateMusic {
                    it.copy(
                        isLoadingMoods = false,
                        moodsError = if (it.moodsSections.isEmpty()) {
                            err.message ?: "Could not load moods and genres."
                        } else null
                    )
                }
            }
        )
    }

    fun openMusicBrowseLink(link: BrowseLink) {
        if (link.id.isBlank()) return
        pendingBrowseLink = link
        viewModelScope.launch {
            updateMusic {
                it.copy(
                    isLoadingBrowse = true,
                    activeBrowsePage = null,
                    activeBrowseTitle = link.title,
                    browseError = null,
                    activeAlbumPage = null,
                    activePlaylistPage = null,
                    activeArtistPage = null
                )
            }
            val result = ytMusicRepository.browsePage(link.id, link.params)
            if (pendingBrowseLink?.id != link.id || pendingBrowseLink?.params != link.params) return@launch
            result.fold(
                onSuccess = { page ->
                    updateMusic {
                        it.copy(
                            isLoadingBrowse = false,
                            activeBrowsePage = page,
                            activeBrowseTitle = page.title?.takeIf { t -> t.isNotBlank() } ?: link.title,
                            browseError = if (page.sections.all { s -> s.items.isEmpty() }) "No items found in ${link.title}." else null
                        )
                    }
                },
                onFailure = { err ->
                    updateMusic {
                        it.copy(
                            isLoadingBrowse = false,
                            browseError = err.message ?: "Could not load ${link.title}."
                        )
                    }
                }
            )
        }
    }

    fun retryMusicBrowsePage() {
        pendingBrowseLink?.let { openMusicBrowseLink(it) }
    }

    fun closeMusicBrowsePage() {
        pendingBrowseLink = null
        updateMusic {
            it.copy(
                activeBrowsePage = null,
                activeBrowseTitle = null,
                isLoadingBrowse = false,
                browseError = null
            )
        }
    }

    fun shuffleMusicSongs(songs: List<SongItem>) {
        if (songs.isEmpty()) return
        val shuffled = songs.shuffled()
        playMusicSong(shuffled.first(), shuffled)
    }

    fun openAlbumFromDiscover(browseId: String) {
        _uiState.update { it.copy(currentDestination = AppDestination.HOME, isSearchScreenOpen = false, channelOverlay = null) }
        loadMusicHome()
        openAlbum(browseId)
    }

    fun openPlaylistFromDiscover(playlistId: String) {
        _uiState.update { it.copy(currentDestination = AppDestination.HOME, isSearchScreenOpen = false, channelOverlay = null) }
        loadMusicHome()
        openPlaylist(playlistId)
    }

    fun openArtistFromDiscover(channelId: String) {
        _uiState.update { it.copy(currentDestination = AppDestination.HOME, isSearchScreenOpen = false, channelOverlay = null) }
        loadMusicHome()
        openArtist(channelId)
    }

    fun openBrowseLinkFromDiscover(link: BrowseLink) {
        _uiState.update { it.copy(currentDestination = AppDestination.HOME, isSearchScreenOpen = false, channelOverlay = null) }
        loadMusicHome()
        openMusicBrowseLink(link)
    }

    fun playMusicSong(song: SongItem, queue: List<SongItem> = emptyList(), startRadioIfSingle: Boolean = false) {
        val meta = song.toStreamMetadata().copy(isAudioOnly = true)
        val metaQueue = if (queue.size > 1) queue.map { it.toStreamMetadata().copy(isAudioOnly = true) } else listOf(meta)
        val shouldFillRadio = _uiState.value.autoPlayNext && (startRadioIfSingle || queue.size <= 1)
        _uiState.update {
            it.copy(
                queueSourceLabel = if (shouldFillRadio) "Playing from Radio" else "Playing from Queue",
                isPlayerExpanded = true
            )
        }
        playMetadata(meta, startPositionMs = 0L, queue = metaQueue, preferAudio = true)
        loadRadioAndLyrics(
            videoId = song.id,
            replacePlaybackQueue = shouldFillRadio,
            appendToPlaybackQueue = false,
            trackTitle = meta.title,
            trackArtist = meta.uploader,
            trackDurationMs = meta.durationSec * 1000L
        )
    }

    fun startRadioFromSong(song: SongItem) {
        val meta = song.toStreamMetadata().copy(isAudioOnly = true)
        _uiState.update {
            it.copy(
                queueSourceLabel = "Playing from Radio",
                isPlayerExpanded = true
            )
        }
        playMetadata(meta, startPositionMs = 0L, queue = listOf(meta), preferAudio = true)
        loadRadioAndLyrics(
            videoId = song.id,
            replacePlaybackQueue = true,
            appendToPlaybackQueue = false,
            trackTitle = meta.title,
            trackArtist = meta.uploader,
            trackDurationMs = meta.durationSec * 1000L
        )
    }

    fun playRelatedWithRadio(item: StreamMetadata) {
        val audioItem = item.copy(isAudioOnly = true)
        val seedId = YtMusicRepository.extractVideoId(audioItem.sourceUrl.ifBlank { audioItem.id })
        _uiState.update { it.copy(queueSourceLabel = "Playing from Radio") }
        playMetadata(audioItem, startPositionMs = 0L, queue = listOf(audioItem), preferAudio = true)
        if (seedId.isNotBlank()) {
            loadRadioAndLyrics(
                videoId = seedId,
                replacePlaybackQueue = _uiState.value.autoPlayNext,
                appendToPlaybackQueue = false,
                trackTitle = audioItem.title,
                trackArtist = audioItem.uploader,
                trackDurationMs = audioItem.durationSec * 1000L
            )
        }
    }

    fun openLyricsQueueSheet(initialTab: Int = 0) {
        val media = _uiState.value.activeMedia ?: return
        val videoId = YtMusicRepository.extractVideoId(media.sourceUrl.ifBlank { media.id })
        updateMusic {
            it.copy(
                isLyricsQueueSheetOpen = true,
                lyricsQueueInitialTab = initialTab
            )
        }
        if (videoId.isNotBlank()) {
            loadRadioAndLyrics(
                videoId = videoId,
                replacePlaybackQueue = false,
                appendToPlaybackQueue = false,
                trackTitle = media.title,
                trackArtist = media.uploader,
                trackDurationMs = media.durationSec * 1000L
            )
        }
    }

    fun openLyricsForSong(song: SongItem, initialTab: Int = 0) {
        val meta = song.toStreamMetadata().copy(isAudioOnly = true)
        _uiState.update { it.copy(queueSourceLabel = "Playing from Radio") }
        playMetadata(meta, startPositionMs = 0L, queue = listOf(meta), preferAudio = true)
        updateMusic {
            it.copy(
                isLyricsQueueSheetOpen = true,
                lyricsQueueInitialTab = initialTab
            )
        }
        loadRadioAndLyrics(
            videoId = song.id,
            replacePlaybackQueue = initialTab == 0 || initialTab == 2,
            trackTitle = meta.title,
            trackArtist = meta.uploader,
            trackDurationMs = meta.durationSec * 1000L
        )
    }

    fun closeLyricsQueueSheet() {
        updateMusic { it.copy(isLyricsQueueSheetOpen = false) }
    }

    private fun resetLyricsForTrack(videoId: String?) {
        lyricsJob?.cancel()
        lyricsJob = null
        activeLyricsBrowseId = null
        updateMusic {
            if (videoId != null && it.lyricsVideoId == videoId && it.lyricsData.hasAny) it
            else it.copy(
                lyricsVideoId = videoId,
                lyricsData = MusicLyricsData(),
                isLoadingLyrics = false
            )
        }
    }

    private fun startLyricsFetch(
        videoId: String,
        trackTitle: String,
        trackArtist: String,
        trackDurationMs: Long,
        browseId: String? = null
    ) {
        if (videoId.isBlank()) return
        val currentMs = _uiState.value.musicState
        if (currentMs.lyricsVideoId == videoId && (currentMs.isLoadingLyrics || currentMs.lyricsData.hasAny)) {
            return
        }
        lyricsJob?.cancel()
        updateMusic {
            it.copy(
                isLoadingLyrics = true,
                lyricsVideoId = videoId,
                lyricsData = MusicLyricsData()
            )
        }
        lyricsJob = viewModelScope.launch {
            val lyrics = ytMusicRepository.getLyrics(
                videoId = videoId,
                lyricsBrowseId = browseId,
                trackTitle = trackTitle,
                artistName = trackArtist,
                durationMs = trackDurationMs
            )
            updateMusic { current ->
                if (current.lyricsVideoId != videoId) current
                else current.copy(lyricsData = lyrics, isLoadingLyrics = false)
            }
        }
    }

    private fun loadRadioAndLyrics(
        videoId: String,
        replacePlaybackQueue: Boolean,
        appendToPlaybackQueue: Boolean = false,
        trackTitle: String = "",
        trackArtist: String = "",
        trackDurationMs: Long = 0L
    ) {
        if (videoId.isBlank()) return
        val ms = _uiState.value.musicState
        val needRadio = lastLoadedRadioVideoId != videoId || ms.radioQueue.isEmpty() || replacePlaybackQueue || appendToPlaybackQueue
        val needLyrics = ms.lyricsVideoId != videoId || !ms.lyricsData.hasAny

        if (!needRadio && !needLyrics) return
        if (appendToPlaybackQueue && ms.isLoadingRadio) return

        viewModelScope.launch {
            if (needRadio) {
                if (!appendToPlaybackQueue) {
                    musicQueueContinuation = null
                    activeLyricsBrowseId = null
                }
                updateMusic { it.copy(isLoadingRadio = true, radioError = null) }
            }
            if (needLyrics) {
                val activeSnapshot = _uiState.value.activeMedia
                val isCurrentTrack = activeSnapshot != null &&
                    YtMusicRepository.extractVideoId(activeSnapshot.sourceUrl.ifBlank { activeSnapshot.id }) == videoId
                val resolvedTitle = trackTitle.ifBlank { if (isCurrentTrack) activeSnapshot?.title.orEmpty() else "" }
                val resolvedArtist = trackArtist.ifBlank { if (isCurrentTrack) activeSnapshot?.uploader.orEmpty() else "" }
                val resolvedDurationMs = if (trackDurationMs > 0L) trackDurationMs else if (isCurrentTrack) (activeSnapshot?.durationSec ?: 0L) * 1000L else 0L
                startLyricsFetch(
                    videoId = videoId,
                    trackTitle = resolvedTitle,
                    trackArtist = resolvedArtist,
                    trackDurationMs = resolvedDurationMs,
                    browseId = activeLyricsBrowseId
                )
            }

            var browseIdForLyrics = activeLyricsBrowseId
            if (needRadio) {
                // Primary: direct YouTube Music RDAMVM radio queue with optional auth cookie
                val directRadioList = ytMusicRepository.fetchRadioSongs(videoId)
                    .distinctBy { it.id }

                if (directRadioList.isNotEmpty()) {
                    lastLoadedRadioVideoId = videoId
                    updateMusic {
                        it.copy(
                            radioQueue = if (appendToPlaybackQueue) {
                                (it.radioQueue + directRadioList).distinctBy { entry -> entry.id }
                            } else {
                                directRadioList
                            },
                            isLoadingRadio = false,
                            hasMoreRadio = false,
                            radioError = null
                        )
                    }
                    if (replacePlaybackQueue) {
                        var updatedQueueSnapshot: List<StreamMetadata> = emptyList()
                        var updatedIndexSnapshot = -1
                        _uiState.update { state ->
                            val active = state.activeMedia ?: return@update state
                            val activeId = YtMusicRepository.extractVideoId(active.sourceUrl.ifBlank { active.id })
                            if (activeId != videoId) return@update state
                            val mergedQueue = (listOf(active.copy(isAudioOnly = true)) + directRadioList.filterNot { it.id == active.id })
                            updatedQueueSnapshot = mergedQueue
                            updatedIndexSnapshot = 0
                            state.copy(
                                playbackQueue = mergedQueue,
                                currentQueueIndex = 0,
                                queueSourceLabel = "Playing from Radio"
                            )
                        }
                        if (updatedQueueSnapshot.size > 1) {
                            preloadNextTrackInQueue(updatedQueueSnapshot, updatedIndexSnapshot, preferAudio = true)
                        }
                    } else if (appendToPlaybackQueue) {
                        var updatedQueueSnapshot: List<StreamMetadata> = emptyList()
                        var updatedIndexSnapshot = -1
                        _uiState.update { state ->
                            val existingIds = state.playbackQueue.map { it.id }.toSet()
                            val fresh = directRadioList.filter { it.id !in existingIds }
                            if (fresh.isEmpty()) return@update state
                            val merged = state.playbackQueue + fresh
                            updatedQueueSnapshot = merged
                            updatedIndexSnapshot = state.currentQueueIndex
                            state.copy(playbackQueue = merged)
                        }
                        if (updatedQueueSnapshot.size > updatedIndexSnapshot + 1) {
                            preloadNextTrackInQueue(updatedQueueSnapshot, updatedIndexSnapshot, preferAudio = true)
                        }
                    }
                } else {
                    val queueResult = ytMusicRepository.getWatchQueue(videoId)
                    val wq = queueResult.getOrNull()
                    val wqList = wq?.items?.items
                        ?.map { it.toStreamMetadata().copy(isAudioOnly = true) }
                        ?.distinctBy { it.id }
                        .orEmpty()

                    if (wq != null && wqList.isNotEmpty()) {
                        lastLoadedRadioVideoId = videoId
                        musicQueueContinuation = wq.items.continuation
                        browseIdForLyrics = wq.lyricsBrowseId
                        activeLyricsBrowseId = wq.lyricsBrowseId
                        updateMusic {
                            it.copy(
                                radioQueue = if (appendToPlaybackQueue) {
                                    (it.radioQueue + wqList).distinctBy { entry -> entry.id }
                                } else {
                                    wqList
                                },
                                isLoadingRadio = false,
                                hasMoreRadio = wq.items.continuation != null,
                                radioError = null
                            )
                        }
                        if (replacePlaybackQueue) {
                            var updatedQueueSnapshot: List<StreamMetadata> = emptyList()
                            var updatedIndexSnapshot = -1
                            _uiState.update { state ->
                                val active = state.activeMedia ?: return@update state
                                val activeId = YtMusicRepository.extractVideoId(active.sourceUrl.ifBlank { active.id })
                                if (activeId != videoId) return@update state
                                val mergedQueue = (listOf(active.copy(isAudioOnly = true)) + wqList.filterNot { it.id == active.id })
                                updatedQueueSnapshot = mergedQueue
                                updatedIndexSnapshot = 0
                                state.copy(
                                    playbackQueue = mergedQueue,
                                    currentQueueIndex = 0,
                                    queueSourceLabel = "Playing from Radio"
                                )
                            }
                            if (updatedQueueSnapshot.size > 1) {
                                preloadNextTrackInQueue(updatedQueueSnapshot, updatedIndexSnapshot, preferAudio = true)
                            }
                        } else if (appendToPlaybackQueue) {
                            var updatedQueueSnapshot: List<StreamMetadata> = emptyList()
                            var updatedIndexSnapshot = -1
                            _uiState.update { state ->
                                val existingIds = state.playbackQueue.map { it.id }.toSet()
                                val fresh = wqList.filter { it.id !in existingIds }
                                if (fresh.isEmpty()) return@update state
                                val merged = state.playbackQueue + fresh
                                updatedQueueSnapshot = merged
                                updatedIndexSnapshot = state.currentQueueIndex
                                state.copy(playbackQueue = merged)
                            }
                            if (updatedQueueSnapshot.size > updatedIndexSnapshot + 1) {
                                preloadNextTrackInQueue(updatedQueueSnapshot, updatedIndexSnapshot, preferAudio = true)
                            }
                        }
                    } else {
                        if (wq?.lyricsBrowseId != null) {
                            browseIdForLyrics = wq.lyricsBrowseId
                            activeLyricsBrowseId = wq.lyricsBrowseId
                        }
                        val fallbackRelated = repository.fetchRelatedSongsWithNewPipe(videoId)
                        if (fallbackRelated.isNotEmpty()) {
                            lastLoadedRadioVideoId = videoId
                            updateMusic {
                                it.copy(
                                    radioQueue = if (appendToPlaybackQueue) {
                                        (it.radioQueue + fallbackRelated).distinctBy { entry -> entry.id }
                                    } else {
                                        fallbackRelated
                                    },
                                    isLoadingRadio = false,
                                    hasMoreRadio = false,
                                    radioError = null
                                )
                            }
                            if (replacePlaybackQueue) {
                                _uiState.update { state ->
                                    val active = state.activeMedia ?: return@update state
                                    val activeId = YtMusicRepository.extractVideoId(active.sourceUrl.ifBlank { active.id })
                                    if (activeId != videoId) return@update state
                                    val merged = listOf(active.copy(isAudioOnly = true)) + fallbackRelated.filterNot { it.id == active.id }
                                    state.copy(playbackQueue = merged, currentQueueIndex = 0, queueSourceLabel = "Playing from Related")
                                }
                            } else if (appendToPlaybackQueue) {
                                _uiState.update { state ->
                                    val existingIds = state.playbackQueue.map { it.id }.toSet()
                                    val fresh = fallbackRelated.filter { it.id !in existingIds }
                                    if (fresh.isEmpty()) state else state.copy(playbackQueue = state.playbackQueue + fresh)
                                }
                            }
                        } else {
                            updateMusic {
                                it.copy(
                                    isLoadingRadio = false,
                                    hasMoreRadio = false,
                                    radioError = queueResult.exceptionOrNull()?.message ?: "Unable to load related songs."
                                )
                            }
                        }
                    }
                }
            }

            // Retry plain YT Music lyrics if radio call returned a browseId and lyrics are still empty
            if (needLyrics && !browseIdForLyrics.isNullOrBlank()) {
                val cur = _uiState.value.musicState
                if (cur.lyricsVideoId == videoId && !cur.lyricsData.hasAny && !cur.isLoadingLyrics) {
                    val ytFallback = ytMusicRepository.getLyrics(
                        videoId = videoId,
                        lyricsBrowseId = browseIdForLyrics
                    )
                    if (ytFallback.hasAny) {
                        updateMusic { current ->
                            if (current.lyricsVideoId != videoId || current.lyricsData.hasAny) current
                            else current.copy(lyricsData = ytFallback, isLoadingLyrics = false)
                        }
                    }
                }
            }
        }
    }

    fun loadMoreRadioQueue() {
        val ms = _uiState.value.musicState
        val cont = musicQueueContinuation ?: return
        if (ms.isLoadingRadio || ms.isLoadingMoreRadio || !ms.hasMoreRadio) return
        viewModelScope.launch {
            updateMusic { it.copy(isLoadingMoreRadio = true) }
            val result = ytMusicRepository.getMoreQueue(cont)
            result.fold(
                onSuccess = { page ->
                    musicQueueContinuation = page.continuation
                    val more = page.items.map { it.toStreamMetadata().copy(isAudioOnly = true) }
                    updateMusic { current ->
                        current.copy(
                            radioQueue = (current.radioQueue + more).distinctBy { it.id },
                            isLoadingMoreRadio = false,
                            hasMoreRadio = page.continuation != null
                        )
                    }
                    if (_uiState.value.autoPlayNext && more.isNotEmpty()) {
                        _uiState.update { state ->
                            val existingIds = state.playbackQueue.map { it.id }.toSet()
                            val fresh = more.filter { it.id !in existingIds }
                            if (fresh.isEmpty()) state else state.copy(playbackQueue = state.playbackQueue + fresh)
                        }
                    }
                },
                onFailure = {
                    updateMusic { it.copy(isLoadingMoreRadio = false, hasMoreRadio = false) }
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        MediaPlaybackBridge.onPlayPause = null
        MediaPlaybackBridge.onNext = null
        MediaPlaybackBridge.onPrevious = null
        MediaPlaybackBridge.onSeekTo = null
        MediaPlaybackBridge.onStop = null
        MediaPlaybackBridge.stop(getApplication())
        equalizerController.release()
        playerController.release()
    }
}
