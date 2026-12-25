package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.FormatType
import com.example.data.model.StreamMetadata
import com.example.engine.YouTubeAuthStore
import com.example.engine.YtAccountFetchResult
import com.example.engine.YtAccountInfo
import com.example.engine.fetchAndParseAccountInfo
import com.example.ui.components.DownloadOptionsSheet
import com.example.ui.components.LocalSongDownloadController
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SongDownloadController
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MusicLyricsAndQueueSheet
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.PlayerOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YouTubeLoginScreen

@Composable
fun StreamVaultApp(
    viewModel: StreamVaultViewModel,
    isDarkTheme: Boolean,
    onFullscreenChanged: (Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val downloads by viewModel.allDownloads.collectAsStateWithLifecycle()
    val activeDownloadCount by viewModel.activeDownloadCount.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showYouTubeLogin by remember { mutableStateOf(false) }
    var loginIsRelogin by remember { mutableStateOf(false) }
    var authRevision by remember { mutableIntStateOf(0) }
    var accountInfo by remember { mutableStateOf(YouTubeAuthStore.getAccountInfo(context)) }

    LaunchedEffect(authRevision) {
        val cookie = YouTubeAuthStore.getCookies(context)
        if (cookie.isNullOrBlank()) {
            accountInfo = null
        } else {
            val result = fetchAndParseAccountInfo(cookie)
            if (result is YtAccountFetchResult.Success) {
                accountInfo = result.info
                YouTubeAuthStore.saveAccountInfo(context, result.info)
            }
        }
    }

    // Request POST_NOTIFICATIONS on Android 13+ so background media controls appear
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            val isDownloadStart = message.startsWith("Started ")
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (isDownloadStart) "View" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && isDownloadStart) {
                viewModel.openLibraryDownloads()
            }
        }
    }

    val focusManager = LocalFocusManager.current
    LaunchedEffect(uiState.isPlayerExpanded) {
        if (uiState.isPlayerExpanded) {
            focusManager.clearFocus(force = true)
        }
    }

    LaunchedEffect(uiState.isFullscreen) {
        onFullscreenChanged(uiState.isFullscreen)
    }

    // Build live per-URL download map prioritizing active > completed > failed
    val downloadsByUrl = remember(downloads) {
        val priority = mapOf(
            DownloadStatus.DOWNLOADING.name to 4,
            DownloadStatus.PROCESSING.name to 4,
            DownloadStatus.QUEUED.name to 3,
            DownloadStatus.COMPLETED.name to 2,
            DownloadStatus.FAILED.name to 1,
            DownloadStatus.CANCELLED.name to 0
        )
        buildMap<String, DownloadEntity> {
            for (entity in downloads) {
                val existing = get(entity.videoUrl)
                val newScore = priority[entity.status] ?: 0
                val oldScore = existing?.let { priority[it.status] ?: 0 } ?: -1
                if (newScore > oldScore || (newScore == oldScore && entity.createdAt > (existing?.createdAt ?: 0L))) {
                    put(entity.videoUrl, entity)
                }
            }
        }
    }

    val songDownloadController = remember(downloadsByUrl) {
        SongDownloadController(
            byUrl = downloadsByUrl,
            onDownloadDirect = { metadata ->
                viewModel.quickDownload(metadata.copy(isAudioOnly = true), FormatType.AUDIO_M4A)
            },
            onPlayOffline = viewModel::playOfflineDownload,
            onRetry = viewModel::retryDownload,
            onCancel = viewModel::cancelDownload
        )
    }

    val ms = uiState.musicState
    val hasMusicSubOverlay = uiState.currentDestination == AppDestination.HOME && (
        ms.isSearchOpen ||
            ms.isLoadingBrowse || ms.activeBrowsePage != null || ms.browseError != null ||
            ms.isLoadingAlbum || ms.activeAlbumPage != null || ms.albumError != null ||
            ms.isLoadingPlaylist || ms.activePlaylistPage != null || ms.playlistError != null ||
            ms.isLoadingArtist || ms.activeArtistPage != null || ms.artistError != null
        )

    BackHandler(
        enabled = !showYouTubeLogin &&
            !uiState.isPlayerExpanded &&
            !uiState.isSearchScreenOpen &&
            !hasMusicSubOverlay &&
            uiState.channelOverlay == null &&
            uiState.currentDestination != AppDestination.HOME
    ) {
        viewModel.selectDestination(AppDestination.HOME)
    }

    CompositionLocalProvider(LocalSongDownloadController provides songDownloadController) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp
            val showBottomBar = !useRail && !uiState.isPlayerExpanded && !showYouTubeLogin
            val showMiniPlayer = showBottomBar && uiState.activeMedia != null
            val floatingBarClearance = when {
                showMiniPlayer -> 140.dp
                showBottomBar -> 74.dp
                else -> 0.dp
            }

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = floatingBarClearance)
                    )
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && !uiState.isPlayerExpanded) {
                        AppNavigationRail(
                            current = uiState.currentDestination,
                            isSearchActive = uiState.musicState.isSearchOpen,
                            activeDownloadCount = activeDownloadCount,
                            onSelect = viewModel::selectDestination,
                            onOpenSearch = viewModel::openSearchScreen,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        val bottomPad = PaddingValues(
                            bottom = innerPadding.calculateBottomPadding() + floatingBarClearance
                        )
                        when (uiState.currentDestination) {
                            AppDestination.HOME -> MusicScreen(
                                musicState = uiState.musicState,
                                recentHistory = history,
                                accountInfo = accountInfo,
                                bottomContentPadding = bottomPad,
                                onRefreshHome = { viewModel.loadMusicHome(forceRefresh = true) },
                                onLoadMoreHome = viewModel::loadMoreMusicHomeSections,
                                onSelectChip = viewModel::selectMusicChip,
                                onOpenSearch = viewModel::openSearchScreen,
                                onCloseSearch = viewModel::closeMusicSearch,
                                onSearchQueryChange = viewModel::updateMusicSearchQuery,
                                onClearSearch = viewModel::clearMusicSearch,
                                onSelectSearchFilter = viewModel::selectMusicSearchFilter,
                                onSubmitSearch = { viewModel.submitMusicSearch(it) },
                                onRemoveSearchHistory = viewModel::removeMusicSearchHistoryItem,
                                onClearSearchHistory = viewModel::clearMusicSearchHistory,
                                onLoadMoreSearch = viewModel::loadMoreMusicSearch,
                                onPlaySong = { song, queue -> viewModel.playMusicSong(song, queue) },
                                onStartRadio = viewModel::startRadioFromSong,
                                onOpenLyricsForSong = { song -> viewModel.openLyricsForSong(song, initialTab = 1) },
                                onOpenAlbum = viewModel::openAlbum,
                                onCloseAlbum = viewModel::closeAlbum,
                                onRetryAlbum = viewModel::retryAlbum,
                                onOpenPlaylist = viewModel::openPlaylist,
                                onClosePlaylist = viewModel::closePlaylist,
                                onRetryPlaylist = viewModel::retryPlaylist,
                                onLoadMorePlaylist = viewModel::loadMorePlaylistItems,
                                onOpenArtist = viewModel::openArtist,
                                onCloseArtist = viewModel::closeArtist,
                                onRetryArtist = viewModel::retryArtist,
                                onSelectSubTab = viewModel::selectMusicSubTab,
                                onRefreshCharts = { viewModel.loadMusicCharts(forceRefresh = true) },
                                onRefreshMoods = { viewModel.loadMusicMoods(forceRefresh = true) },
                                onOpenBrowseLink = viewModel::openMusicBrowseLink,
                                onCloseBrowsePage = viewModel::closeMusicBrowsePage,
                                onRetryBrowsePage = viewModel::retryMusicBrowsePage,
                                onShuffleSongs = viewModel::shuffleMusicSongs,
                                onDownloadMedia = { meta, format ->
                                    if (format.isAudio) {
                                        viewModel.quickDownload(meta, format)
                                    } else {
                                        viewModel.openDownloadSheet(meta)
                                    }
                                },
                                onPlayHistory = { hist, queue ->
                                    viewModel.playHistoryItem(
                                        item = hist,
                                        queue = queue.map { h ->
                                            StreamMetadata(
                                                id = h.videoId,
                                                sourceUrl = h.videoUrl,
                                                title = h.title,
                                                uploader = h.uploader,
                                                thumbnailUrl = h.thumbnailUrl,
                                                durationSec = h.durationSec,
                                                viewCount = h.viewCount,
                                                description = h.description,
                                                isAudioOnly = true
                                            )
                                        }
                                    )
                                },
                                onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) }
                            )

                            AppDestination.LIBRARY -> LibraryScreen(
                                selectedTab = uiState.librarySelectedTab,
                                onSelectTab = viewModel::selectLibraryTab,
                                downloads = downloads,
                                diskFiles = uiState.diskFiles,
                                isScanningDirectory = uiState.isScanningDirectory,
                                downloadFilter = uiState.downloadFilter,
                                activeDownloadCount = activeDownloadCount,
                                displayDownloadPath = uiState.displayDownloadPath,
                                bookmarks = bookmarks,
                                playlists = userPlaylists,
                                history = history,
                                bottomContentPadding = bottomPad,
                                onSelectDownloadFilter = viewModel::setDownloadFilter,
                                onRefreshDirectory = viewModel::refreshMyYtAppDirectory,
                                onAddUrlDownload = viewModel::openDownloadSheetForUrl,
                                onPlayOffline = viewModel::playOfflineDownload,
                                onPlayLocalFile = viewModel::playLocalMediaFile,
                                onCancelDownload = viewModel::cancelDownload,
                                onRetryDownload = viewModel::retryDownload,
                                onDeleteDownload = viewModel::deleteDownload,
                                onDeleteLocalFile = viewModel::deleteLocalMediaFile,
                                onPlayHistory = viewModel::playHistoryItem,
                                onRemoveBookmark = viewModel::toggleBookmark,
                                onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onPlayPlaylist = viewModel::playUserPlaylist,
                                onRemoveSongFromPlaylist = viewModel::removeSongFromPlaylist,
                                onRemoveHistory = viewModel::removeHistoryItem,
                                onClearHistory = viewModel::clearHistory,
                                onGoDiscover = { viewModel.selectDestination(AppDestination.HOME) },
                                onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) }
                            )

                            AppDestination.SETTINGS -> SettingsScreen(
                                preferences = preferences,
                                displayDownloadPath = uiState.displayDownloadPath,
                                bottomContentPadding = bottomPad,
                                onSelectTheme = viewModel::setThemeMode,
                                onSelectVideoQuality = viewModel::setDefaultVideoQuality,
                                onSelectAudioQuality = viewModel::setAudioQuality,
                                onOpenYouTubeLogin = {
                                    loginIsRelogin = YouTubeAuthStore.isLoggedIn(context)
                                    showYouTubeLogin = true
                                },
                                onYouTubeSignOut = {
                                    accountInfo = null
                                    authRevision++
                                    viewModel.loadMusicHome(forceRefresh = true)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Signed out of YouTube")
                                    }
                                },
                                onAccountInfoLoaded = { loaded -> accountInfo = loaded },
                                authRevision = authRevision,
                                onBack = { viewModel.selectDestination(AppDestination.HOME) }
                            )
                        }
                    }
                }
            }

            // Solid Material 3 Expressive full-rounded floating Mini Player + Switcher Navigation Pill
            if (showBottomBar) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showMiniPlayer) {
                        uiState.activeMedia?.let { active ->
                            MiniPlayerBar(
                                media = active,
                                playbackState = playbackState,
                                onExpand = viewModel::expandPlayer,
                                onTogglePlayPause = viewModel.playerController::togglePlayPause,
                                onPlayNext = viewModel::playNextInQueue,
                                onClose = viewModel::closePlayer
                            )
                        }
                    }
                    AppBottomNavBar(
                        current = uiState.currentDestination,
                        isSearchActive = uiState.musicState.isSearchOpen,
                        activeDownloadCount = activeDownloadCount,
                        onSelect = viewModel::selectDestination,
                        onOpenSearch = viewModel::openSearchScreen
                    )
                }
            }

            // Music-only app: legacy YouTube SearchScreen and ChannelScreen removed; artist links route directly to YouTube Music.

            // Expanded Fullscreen / Material 3 Blurred Now Playing Overlay
            AnimatedVisibility(
                visible = uiState.isPlayerExpanded && uiState.activeMedia != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                uiState.activeMedia?.let { media ->
                    PlayerOverlay(
                        media = media,
                        exoPlayer = viewModel.playerController.exoPlayer,
                        playbackState = playbackState,
                        isResolvingStream = uiState.isResolvingStream,
                        isFullscreen = uiState.isFullscreen,
                        isBookmarked = uiState.bookmarkedUrls.contains(media.sourceUrl),
                        onMinimize = viewModel::minimizePlayer,
                        onToggleFullscreen = viewModel::toggleFullscreen,
                        onTogglePlayPause = viewModel.playerController::togglePlayPause,
                        onSeekTo = viewModel.playerController::seekTo,
                        onSeekBy = viewModel.playerController::seekBy,
                        onChangeSpeed = viewModel.playerController::setPlaybackSpeed,
                        onDownloadClick = { viewModel.openDownloadSheet(media) },
                        onQuickAudioClick = { viewModel.quickDownload(media, FormatType.AUDIO_M4A) },
                        onToggleBookmark = { viewModel.toggleBookmark(media) },
                        queue = uiState.playbackQueue,
                        currentQueueIndex = uiState.currentQueueIndex,
                        autoPlayNext = uiState.autoPlayNext,
                        isShuffleEnabled = uiState.isShuffleEnabled,
                        repeatMode = uiState.repeatMode,
                        queueSourceLabel = uiState.queueSourceLabel,
                        lyricsData = uiState.musicState.lyricsData,
                        isLoadingLyrics = uiState.musicState.isLoadingLyrics,
                        relatedQueue = uiState.musicState.radioQueue,
                        isLoadingRelated = uiState.musicState.isLoadingRadio,
                        isLoadingMoreRelated = uiState.musicState.isLoadingMoreRadio,
                        hasMoreRelated = uiState.musicState.hasMoreRadio,
                        relatedError = uiState.musicState.radioError,
                        onToggleAutoPlayNext = viewModel::toggleAutoPlayNext,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeatMode = viewModel::cycleRepeatMode,
                        onPlayQueueIndex = viewModel::playQueueIndex,
                        onMoveQueueItem = viewModel::moveQueueItem,
                        onRemoveQueueItem = viewModel::removeQueueItem,
                        onPlayRelatedItem = viewModel::playRelatedWithRadio,
                        onEnqueueNext = viewModel::enqueueNext,
                        onLoadMoreRelated = viewModel::loadMoreRadioQueue,
                        onPlayNext = viewModel::playNextInQueue,
                        onPlayPrevious = viewModel::playPreviousInQueue,
                        onChannelClick = { viewModel.openChannel(media) },
                        onOpenArtistByName = viewModel::openArtistByName,
                        onOpenLyrics = { viewModel.openLyricsQueueSheet(initialTab = 1) },
                        onOpenRadio = { viewModel.openLyricsQueueSheet(initialTab = 0) },
                        playlists = userPlaylists,
                        onAddSongToPlaylist = viewModel::addSongToPlaylist,
                        onCreatePlaylistWithSong = { name, song -> viewModel.createPlaylist(name, song) },
                        equalizerState = equalizerState,
                        onToggleEqEnabled = viewModel::setEqualizerEnabled,
                        onSelectEqPreset = viewModel::applyEqualizerPreset,
                        onEqBandLevelChange = viewModel::setEqualizerBandLevel
                    )
                }
            }


            // Download Options Sheet (for MP4 quality selection or URL downloads)
            uiState.downloadSheetTarget?.let { target ->
                DownloadOptionsSheet(
                    target = target,
                    isResolving = uiState.isResolvingDownloadTarget,
                    preferences = preferences,
                    displayDownloadPath = uiState.displayDownloadPath,
                    onDismiss = viewModel::dismissDownloadSheet,
                    onStartDownload = { format, videoQ ->
                        viewModel.startDownload(
                            metadata = target,
                            formatType = format,
                            videoQuality = videoQ
                        )
                    }
                )
            }

            // UP NEXT (with merged Related) / LYRICS Bottom Sheet
            if (uiState.musicState.isLyricsQueueSheetOpen) {
                val active = uiState.activeMedia
                MusicLyricsAndQueueSheet(
                    activeTitle = active?.title ?: "Now Playing",
                    activeUploader = active?.uploader ?: "YouTube Music",
                    queue = uiState.playbackQueue,
                    currentQueueIndex = uiState.currentQueueIndex,
                    autoPlayNext = uiState.autoPlayNext,
                    queueSourceLabel = uiState.queueSourceLabel,
                    lyricsData = uiState.musicState.lyricsData,
                    isLoadingLyrics = uiState.musicState.isLoadingLyrics,
                    radioQueue = uiState.musicState.radioQueue,
                    isLoadingRadio = uiState.musicState.isLoadingRadio,
                    isLoadingMoreRadio = uiState.musicState.isLoadingMoreRadio,
                    hasMoreRadio = uiState.musicState.hasMoreRadio,
                    radioError = uiState.musicState.radioError,
                    currentPositionMs = playbackState.currentPositionMs,
                    initialTab = uiState.musicState.lyricsQueueInitialTab,
                    onToggleAutoPlay = viewModel::toggleAutoPlayNext,
                    onPlayQueueIndex = viewModel::playQueueIndex,
                    onMoveQueueItem = viewModel::moveQueueItem,
                    onRemoveQueueItem = viewModel::removeQueueItem,
                    onSeekTo = viewModel.playerController::seekTo,
                    onPlayRelatedItem = viewModel::playRelatedWithRadio,
                    onEnqueueNext = viewModel::enqueueNext,
                    onLoadMoreRadio = viewModel::loadMoreRadioQueue,
                    onDismiss = viewModel::closeLyricsQueueSheet
                )
            }

            // Full-screen YouTube Sign-In WebView
            if (showYouTubeLogin) {
                YouTubeLoginScreen(
                    isRelogin = loginIsRelogin,
                    onLoginSuccess = {
                        showYouTubeLogin = false
                        authRevision++
                        viewModel.loadMusicHome(forceRefresh = true)
                        scope.launch {
                            val cookie = YouTubeAuthStore.getCookies(context)
                            val fetchedName = if (!cookie.isNullOrBlank()) {
                                when (val res = fetchAndParseAccountInfo(cookie)) {
                                    is YtAccountFetchResult.Success -> {
                                        accountInfo = res.info
                                        YouTubeAuthStore.saveAccountInfo(context, res.info)
                                        res.info.name
                                    }
                                    is YtAccountFetchResult.Failure -> null
                                }
                            } else null
                            snackbarHostState.showSnackbar(
                                if (!fetchedName.isNullOrBlank()) {
                                    "Signed in as $fetchedName"
                                } else {
                                    "Signed in to YouTube"
                                }
                            )
                        }
                    },
                    onBack = {
                        showYouTubeLogin = false
                    }
                )
            }
        }
    }
}

/**
 * Slim Material 3 Expressive rounded pill NavigationBar with an animated
 * sliding pill switcher (Home | Library) + standalone rounded Search button.
 * When Search is active, Search is highlighted and neither Home nor Library is selected.
 */
@Composable
private fun AppBottomNavBar(
    current: AppDestination,
    isSearchActive: Boolean,
    activeDownloadCount: Int,
    onSelect: (AppDestination) -> Unit,
    onOpenSearch: () -> Unit
) {
    val bottomDestinations = remember {
        listOf(
            AppDestination.HOME,
            AppDestination.LIBRARY
        )
    }
    val selectedIndex = bottomDestinations.indexOf(current).coerceAtLeast(0)
    val showIndicator = !isSearchActive && current in bottomDestinations

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 4.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val tabWidth = maxWidth / bottomDestinations.size
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "m3_nav_switcher_offset"
                )

                // Solid M3 Expressive sliding pill switcher (hidden while Search is active)
                if (showIndicator) {
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bottomDestinations.forEach { dest ->
                        val selected = !isSearchActive && current == dest
                        val icon = when (dest) {
                            AppDestination.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                            AppDestination.LIBRARY -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
                            AppDestination.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                        }
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "m3_nav_tint"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelect(dest) }
                                )
                                .testTag("nav_tab_${dest.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (dest == AppDestination.LIBRARY && activeDownloadCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                                contentColor = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimary
                                                }
                                            ) {
                                                Text(
                                                    text = activeDownloadCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = dest.label,
                                            tint = contentColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = dest.label,
                                        tint = contentColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                }
            }
        }

        // Slim standalone rounded floating Search icon button (selected when Search is open)
        val searchBg by animateColorAsState(
            targetValue = if (isSearchActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            label = "m3_search_nav_bg"
        )
        val searchFg by animateColorAsState(
            targetValue = if (isSearchActive) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            label = "m3_search_nav_fg"
        )
        Surface(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenSearch)
                .testTag("nav_search_button"),
            shape = CircleShape,
            color = searchBg,
            tonalElevation = 3.dp,
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = searchFg,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

@Composable
private fun AppNavigationRail(
    current: AppDestination,
    isSearchActive: Boolean,
    activeDownloadCount: Int,
    onSelect: (AppDestination) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        NavigationRailItem(
            selected = isSearchActive,
            onClick = onOpenSearch,
            icon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = "Search") },
            label = { Text("Search") },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("rail_search_button")
        )
        AppDestination.entries.forEach { dest ->
            val selected = !isSearchActive && current == dest
            val icon = when (dest) {
                AppDestination.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                AppDestination.LIBRARY -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
                AppDestination.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(dest) },
                icon = {
                    if (dest == AppDestination.LIBRARY && activeDownloadCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text(activeDownloadCount.toString())
                                }
                            }
                        ) {
                            Icon(imageVector = icon, contentDescription = dest.label)
                        }
                    } else {
                        Icon(imageVector = icon, contentDescription = dest.label)
                    }
                },
                label = { Text(dest.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}
