package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.FormatType
import com.example.data.model.StreamMetadata
import com.example.ui.components.DownloadOptionsSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.ChannelScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MusicLyricsAndQueueSheet
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.PlayerOverlay
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShortsFeedScreen
import com.example.ui.screens.VideoQuickActionsSheet

@Composable
fun StreamVaultApp(
    viewModel: StreamVaultViewModel,
    isDarkTheme: Boolean,
    onFullscreenChanged: (Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val downloads by viewModel.allDownloads.collectAsStateWithLifecycle()
    val activeDownloadCount by viewModel.activeDownloadCount.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var overlayActionItem by remember { mutableStateOf<StreamMetadata?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(uiState.isFullscreen) {
        onFullscreenChanged(uiState.isFullscreen)
    }

    val ms = uiState.musicState
    val hasMusicSubOverlay = uiState.currentDestination == AppDestination.MUSIC && (
        ms.isSearchOpen ||
            ms.isLoadingBrowse || ms.activeBrowsePage != null || ms.browseError != null ||
            ms.isLoadingAlbum || ms.activeAlbumPage != null || ms.albumError != null ||
            ms.isLoadingPlaylist || ms.activePlaylistPage != null || ms.playlistError != null ||
            ms.isLoadingArtist || ms.activeArtistPage != null || ms.artistError != null
        )

    // Return to Discover on back press from secondary tabs
    BackHandler(
        enabled = !uiState.isPlayerExpanded &&
            !uiState.isSearchScreenOpen &&
            !hasMusicSubOverlay &&
            uiState.channelOverlay == null &&
            uiState.currentDestination != AppDestination.HOME
    ) {
        viewModel.selectDestination(AppDestination.HOME)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        val showFloatingBottomBar = !useRail && !uiState.isPlayerExpanded
        val showMiniPlayer = showFloatingBottomBar &&
            uiState.activeMedia != null &&
            uiState.currentDestination != AppDestination.SHORTS
        val floatingBarClearance = when {
            showMiniPlayer -> 148.dp
            showFloatingBottomBar -> 84.dp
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
                        activeDownloadCount = activeDownloadCount,
                        onSelect = viewModel::selectDestination,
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
                        AppDestination.HOME -> HomeScreen(
                            uiState = uiState,
                            engineStatus = engineStatus,
                            recentHistory = history,
                            isDarkTheme = isDarkTheme,
                            bottomContentPadding = bottomPad,
                            onOpenSearch = viewModel::openSearchScreen,
                            onSelectCategory = viewModel::selectCategory,
                            onPlayVideo = { item, queue -> viewModel.playMetadata(item, queue = queue) },
                            onChannelClick = viewModel::openChannel,
                            onOpenDownloadSheet = viewModel::openDownloadSheet,
                            onQuickAudioDownload = { viewModel.quickDownload(it, FormatType.AUDIO_MP3) },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onPasteAndDownloadUrl = viewModel::openDownloadSheetForUrl,
                            onPlayHistory = { hist, queue -> viewModel.playHistoryItem(hist, queue = queue) },
                            onRefreshFeed = { viewModel.loadHomeFeed(forceRefresh = true) },
                            onLoadMoreHome = viewModel::loadMoreHomeFeed,
                            onLoadMoreSelectedKiosk = viewModel::loadMoreSelectedKiosk,
                            onLoadMoreMusic = viewModel::loadMoreMusicShelf,
                            onLoadMoreGaming = viewModel::loadMoreGamingShelf,
                            onLoadMoreMovies = viewModel::loadMoreMoviesShelf,
                            onLoadMorePodcasts = viewModel::loadMorePodcastsShelf,
                            onLoadMoreLive = viewModel::loadMoreLiveShelf,
                            onRetryEngine = viewModel::retryEngineInit,
                            onToggleTheme = viewModel::cycleThemeQuick,
                            onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) },
                            onPlayExploreSong = { song, queue -> viewModel.playMusicSong(song, queue) },
                            onStartExploreRadio = viewModel::startRadioFromSong,
                            onOpenExploreLyrics = { song -> viewModel.openLyricsForSong(song, initialTab = 1) },
                            onOpenExploreAlbum = viewModel::openAlbumFromDiscover,
                            onOpenExplorePlaylist = viewModel::openPlaylistFromDiscover,
                            onOpenExploreArtist = viewModel::openArtistFromDiscover,
                            onOpenExploreBrowseLink = viewModel::openBrowseLinkFromDiscover
                        )

                        AppDestination.SHORTS -> ShortsFeedScreen(
                            shorts = uiState.shortsFeed,
                            isLoading = uiState.isLoadingShorts,
                            errorMessage = uiState.shortsError,
                            bookmarkedUrls = uiState.bookmarkedUrls,
                            bottomContentPadding = bottomPad,
                            resolveStreamUrl = viewModel::resolveDirectStreamUrl,
                            onRefresh = { viewModel.loadShorts(forceRefresh = true) },
                            onLoadMore = viewModel::loadMoreShorts,
                            onDownloadClick = viewModel::openDownloadSheet,
                            onQuickAudioClick = { viewModel.quickDownload(it, FormatType.AUDIO_MP3) },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onChannelClick = viewModel::openChannel
                        )

                        AppDestination.MUSIC -> MusicScreen(
                            musicState = uiState.musicState,
                            bottomContentPadding = bottomPad,
                            onRefreshHome = { viewModel.loadMusicHome(forceRefresh = true) },
                            onLoadMoreHome = viewModel::loadMoreMusicHomeSections,
                            onSelectChip = viewModel::selectMusicChip,
                            onOpenSearch = viewModel::openMusicSearch,
                            onCloseSearch = viewModel::closeMusicSearch,
                            onSearchQueryChange = viewModel::updateMusicSearchQuery,
                            onClearSearch = viewModel::clearMusicSearch,
                            onSelectSearchFilter = viewModel::selectMusicSearchFilter,
                            onSubmitSearch = { viewModel.submitMusicSearch(it) },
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
                            onOpenSettings = { viewModel.selectDestination(AppDestination.SETTINGS) }
                        )

                        AppDestination.DOWNLOADS -> DownloadsScreen(
                            downloads = downloads,
                            diskFiles = uiState.diskFiles,
                            isScanningDirectory = uiState.isScanningDirectory,
                            filter = uiState.downloadFilter,
                            displayDownloadPath = uiState.displayDownloadPath,
                            bottomContentPadding = bottomPad,
                            onSelectFilter = viewModel::setDownloadFilter,
                            onRefreshDirectory = viewModel::refreshMyYtAppDirectory,
                            onAddUrlDownload = viewModel::openDownloadSheetForUrl,
                            onPlayOffline = viewModel::playOfflineDownload,
                            onPlayLocalFile = viewModel::playLocalMediaFile,
                            onCancel = viewModel::cancelDownload,
                            onRetry = viewModel::retryDownload,
                            onDelete = viewModel::deleteDownload,
                            onDeleteLocalFile = viewModel::deleteLocalMediaFile,
                            onGoDiscover = { viewModel.selectDestination(AppDestination.HOME) }
                        )

                        AppDestination.LIBRARY -> LibraryScreen(
                            bookmarks = bookmarks,
                            history = history,
                            bottomContentPadding = bottomPad,
                            onPlayHistory = viewModel::playHistoryItem,
                            onDownload = viewModel::openDownloadSheet,
                            onRemoveBookmark = viewModel::toggleBookmark,
                            onRemoveHistory = viewModel::removeHistoryItem,
                            onClearHistory = viewModel::clearHistory,
                            onGoDiscover = { viewModel.selectDestination(AppDestination.HOME) }
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            preferences = preferences,
                            engineStatus = engineStatus,
                            isUpdatingEngine = uiState.isUpdatingEngine,
                            displayDownloadPath = uiState.displayDownloadPath,
                            savedCookieCount = uiState.savedCookieCount,
                            bottomContentPadding = bottomPad,
                            onSelectTheme = viewModel::setThemeMode,
                            onSelectVideoQuality = viewModel::setDefaultVideoQuality,
                            onSelectAudioQuality = viewModel::setDefaultAudioQuality,
                            onToggleEmbedThumbnail = viewModel::setEmbedThumbnail,
                            onToggleAria2c = viewModel::setUseAria2c,
                            onUpdateEngine = viewModel::updateYtDlpEngine,
                            onRetryInit = viewModel::retryEngineInit,
                            onSaveCookies = viewModel::saveCookiesFromManager,
                            onClearCookies = viewModel::clearYouTubeCookies,
                            onBack = { viewModel.selectDestination(AppDestination.HOME) }
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass Pill Bottom Bar & Mini Player Overlay
        if (showFloatingBottomBar) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            onClose = viewModel::closePlayer
                        )
                    }
                }
                AppBottomNavBar(
                    current = uiState.currentDestination,
                    isDarkTheme = isDarkTheme,
                    activeDownloadCount = activeDownloadCount,
                    onSelect = viewModel::selectDestination
                )
            }
        }

        // Dedicated Full-Screen YouTube-Style Search Screen (separate from Home!)
        AnimatedVisibility(
            visible = uiState.isSearchScreenOpen,
            enter = slideInVertically(initialOffsetY = { it / 6 }),
            exit = slideOutVertically(targetOffsetY = { it / 6 })
        ) {
            SearchScreen(
                query = uiState.searchQuery,
                activeQuery = uiState.activeSearchQuery,
                suggestions = uiState.searchSuggestions,
                recentSearches = uiState.recentSearches,
                results = uiState.searchResults,
                isSearching = uiState.isSearching,
                isLoadingMore = uiState.isLoadingMoreSearch,
                searchError = uiState.searchError,
                onBack = viewModel::closeSearchScreen,
                onQueryChange = viewModel::updateSearchQuery,
                onSubmitQuery = viewModel::submitInput,
                onClearQuery = viewModel::clearSearch,
                onRemoveRecentSearch = viewModel::removeRecentSearch,
                onLoadMore = viewModel::loadMoreSearchResults,
                onPlayVideo = { item, queue -> viewModel.playMetadata(item, queue = queue) },
                onMoreClick = { overlayActionItem = it },
                onChannelClick = viewModel::openChannel,
                onPasteAndDownloadUrl = viewModel::openDownloadSheetForUrl
            )
        }

        // Dedicated Real YouTube Channel View Screen
        AnimatedVisibility(
            visible = uiState.channelOverlay != null,
            enter = slideInVertically(initialOffsetY = { it / 5 }),
            exit = slideOutVertically(targetOffsetY = { it / 5 })
        ) {
            uiState.channelOverlay?.let { ch ->
                ChannelScreen(
                    channel = ch.details,
                    previewName = ch.previewName,
                    previewAvatarUrl = ch.previewAvatarUrl,
                    activeTabId = ch.activeTabId,
                    videos = ch.videos,
                    isLoadingChannel = ch.isLoadingChannel,
                    isLoadingTab = ch.isLoadingTab,
                    isLoadingMore = ch.isLoadingMore,
                    errorMessage = ch.errorMessage,
                    onBack = viewModel::closeChannel,
                    onRetry = viewModel::retryChannel,
                    onSelectTab = viewModel::selectChannelTab,
                    onLoadMore = viewModel::loadMoreChannelVideos,
                    onPlayVideo = { item, queue -> viewModel.playMetadata(item, queue = queue) },
                    onMoreClick = { overlayActionItem = it }
                )
            }
        }

        // Expanded Fullscreen / Slim YouTube-style Now Playing Overlay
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
                    onQuickAudioClick = { viewModel.quickDownload(media, FormatType.AUDIO_MP3) },
                    onToggleBookmark = { viewModel.toggleBookmark(media) },
                    queue = uiState.playbackQueue,
                    currentQueueIndex = uiState.currentQueueIndex,
                    autoPlayNext = uiState.autoPlayNext,
                    queueSourceLabel = uiState.queueSourceLabel,
                    lyricsData = uiState.musicState.lyricsData,
                    isLoadingLyrics = uiState.musicState.isLoadingLyrics,
                    relatedQueue = uiState.musicState.radioQueue,
                    isLoadingRelated = uiState.musicState.isLoadingRadio,
                    isLoadingMoreRelated = uiState.musicState.isLoadingMoreRadio,
                    hasMoreRelated = uiState.musicState.hasMoreRadio,
                    relatedError = uiState.musicState.radioError,
                    onToggleAutoPlayNext = viewModel::toggleAutoPlayNext,
                    onPlayQueueIndex = viewModel::playQueueIndex,
                    onMoveQueueItem = viewModel::moveQueueItem,
                    onRemoveQueueItem = viewModel::removeQueueItem,
                    onPlayRelatedItem = viewModel::playRelatedWithRadio,
                    onEnqueueNext = viewModel::enqueueNext,
                    onLoadMoreRelated = viewModel::loadMoreRadioQueue,
                    onPlayNext = viewModel::playNextInQueue,
                    onPlayPrevious = viewModel::playPreviousInQueue,
                    onChannelClick = { viewModel.openChannel(media) },
                    onOpenLyrics = { viewModel.openLyricsQueueSheet(initialTab = 1) },
                    onOpenRadio = { viewModel.openLyricsQueueSheet(initialTab = 0) }
                )
            }
        }

        // Shared Quick Actions Overflow Sheet for Search & Channel overlays
        overlayActionItem?.let { item ->
            VideoQuickActionsSheet(
                item = item,
                isBookmarked = uiState.bookmarkedUrls.contains(item.sourceUrl),
                onDismiss = { overlayActionItem = null },
                onPlay = {
                    overlayActionItem = null
                    val queue = uiState.channelOverlay?.videos?.takeIf { it.isNotEmpty() }
                        ?: uiState.searchResults.takeIf { it.isNotEmpty() }
                        ?: listOf(item)
                    viewModel.playMetadata(item, queue = queue)
                },
                onOpenChannel = if (!item.uploaderUrl.isNullOrBlank()) {
                    {
                        overlayActionItem = null
                        viewModel.openChannel(item)
                    }
                } else null,
                onDownloadVideo = {
                    overlayActionItem = null
                    viewModel.openDownloadSheet(item)
                },
                onDownloadAudio = {
                    overlayActionItem = null
                    viewModel.quickDownload(item, FormatType.AUDIO_MP3)
                },
                onToggleBookmark = {
                    overlayActionItem = null
                    viewModel.toggleBookmark(item)
                },
                onShare = {
                    overlayActionItem = null
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.sourceUrl}")
                    }
                    context.startActivity(Intent.createChooser(intent, "Share link"))
                }
            )
        }

        // Download Options Sheet
        uiState.downloadSheetTarget?.let { target ->
            DownloadOptionsSheet(
                target = target,
                isResolving = uiState.isResolvingDownloadTarget,
                preferences = preferences,
                displayDownloadPath = uiState.displayDownloadPath,
                onDismiss = viewModel::dismissDownloadSheet,
                onStartDownload = { format, videoQ, audioQ, embedThumb, useAria2c ->
                    viewModel.startDownload(
                        metadata = target,
                        formatType = format,
                        videoQuality = videoQ,
                        audioQuality = audioQ,
                        embedThumbnail = embedThumb,
                        useAria2c = useAria2c
                    )
                }
            )
        }
        // YT Music UP NEXT / LYRICS / RELATED Bottom Sheet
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
    }
}

@Composable
private fun AppBottomNavBar(
    current: AppDestination,
    isDarkTheme: Boolean,
    activeDownloadCount: Int,
    onSelect: (AppDestination) -> Unit
) {
    val bottomDestinations = remember {
        listOf(
            AppDestination.HOME,
            AppDestination.SHORTS,
            AppDestination.MUSIC,
            AppDestination.DOWNLOADS,
            AppDestination.LIBRARY
        )
    }
    val selectedIndex = bottomDestinations.indexOf(current).coerceAtLeast(0)
    val isShowingBottomTab = current in bottomDestinations

    val glassBase = Brush.verticalGradient(
        colors = if (isDarkTheme) {
            listOf(
                Color(0xFF232530).copy(alpha = 0.72f),
                Color(0xFF101118).copy(alpha = 0.80f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.78f),
                Color(0xFFECEFF6).copy(alpha = 0.68f)
            )
        }
    )
    val glassSheen = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = if (isDarkTheme) 0.16f else 0.62f),
            0.42f to Color.Transparent,
            1f to Color.White.copy(alpha = if (isDarkTheme) 0.06f else 0.28f)
        )
    )
    val glassRim = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = if (isDarkTheme) 0.36f else 0.92f),
            0.5f to Color.White.copy(alpha = if (isDarkTheme) 0.09f else 0.35f),
            1f to Color.White.copy(alpha = if (isDarkTheme) 0.20f else 0.65f)
        )
    )
    val activeLensFill = Brush.verticalGradient(
        colors = if (isDarkTheme) {
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.10f)
            )
        } else {
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.55f)
            )
        }
    )
    val activeLensRim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDarkTheme) 0.35f else 0.90f),
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.28f else 0.22f)
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .height(64.dp)
            .shadow(
                elevation = 18.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (isDarkTheme) 0.45f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (isDarkTheme) 0.55f else 0.24f)
            )
            .clip(CircleShape)
            .background(glassBase)
            .background(glassSheen)
            .border(BorderStroke(1.dp, glassRim), CircleShape)
            .padding(5.dp)
    ) {
        val tabWidth = maxWidth / bottomDestinations.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "liquid_glass_indicator"
        )

        // Sliding liquid glass capsule indicator
        if (isShowingBottomTab) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(activeLensFill)
                    .border(BorderStroke(0.8.dp, activeLensRim), CircleShape)
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomDestinations.forEach { dest ->
                val selected = current == dest
                val icon = when (dest) {
                    AppDestination.HOME -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
                    AppDestination.SHORTS -> if (selected) Icons.Rounded.Whatshot else Icons.Outlined.Whatshot
                    AppDestination.MUSIC -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
                    AppDestination.DOWNLOADS -> if (selected) Icons.Rounded.DownloadForOffline else Icons.Outlined.DownloadForOffline
                    AppDestination.LIBRARY -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
                    AppDestination.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                }
                val tint by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    },
                    label = "liquid_nav_tint"
                )
                val shortLabel = when (dest) {
                    AppDestination.DOWNLOADS -> "Saves"
                    else -> dest.label
                }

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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (dest == AppDestination.DOWNLOADS && activeDownloadCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(
                                            text = activeDownloadCount.toString(),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = dest.label,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = dest.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavigationRail(
    current: AppDestination,
    activeDownloadCount: Int,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        AppDestination.entries.forEach { dest ->
            val selected = current == dest
            val icon = when (dest) {
                AppDestination.HOME -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
                AppDestination.SHORTS -> if (selected) Icons.Rounded.Whatshot else Icons.Outlined.Whatshot
                AppDestination.MUSIC -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
                AppDestination.DOWNLOADS -> if (selected) Icons.Rounded.DownloadForOffline else Icons.Outlined.DownloadForOffline
                AppDestination.LIBRARY -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
                AppDestination.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(dest) },
                icon = {
                    if (dest == AppDestination.DOWNLOADS && activeDownloadCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                    Text(activeDownloadCount.toString(), color = Color.White)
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
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}
