package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !uiState.isPlayerExpanded) {
                    Column {
                        if (uiState.currentDestination != AppDestination.SHORTS) {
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
                            activeDownloadCount = activeDownloadCount,
                            onSelect = viewModel::selectDestination
                        )
                    }
                }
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
                    val bottomPad = PaddingValues(bottom = innerPadding.calculateBottomPadding())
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
                            onOpenExploreLyrics = { song -> viewModel.openLyricsForSong(song, initialTab = 0) },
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
                            onOpenLyricsForSong = { song -> viewModel.openLyricsForSong(song, initialTab = 0) },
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
                            onClearCookies = viewModel::clearYouTubeCookies
                        )
                    }
                }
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
                    onToggleAutoPlayNext = viewModel::toggleAutoPlayNext,
                    onPlayQueueIndex = viewModel::playQueueIndex,
                    onPlayNext = viewModel::playNextInQueue,
                    onPlayPrevious = viewModel::playPreviousInQueue,
                    onChannelClick = { viewModel.openChannel(media) },
                    onOpenLyrics = { viewModel.openLyricsQueueSheet(initialTab = 0) },
                    onOpenRadio = { viewModel.openLyricsQueueSheet(initialTab = 1) }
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
        // Time-Synced Lyrics & InnerTubeX Radio Queue Bottom Sheet
        if (uiState.musicState.isLyricsQueueSheetOpen) {
            val active = uiState.activeMedia
            MusicLyricsAndQueueSheet(
                activeTitle = active?.title ?: "Now Playing",
                activeUploader = active?.uploader ?: "YouTube Music",
                lyricsData = uiState.musicState.lyricsData,
                isLoadingLyrics = uiState.musicState.isLoadingLyrics,
                radioQueue = uiState.musicState.radioQueue,
                isLoadingRadio = uiState.musicState.isLoadingRadio,
                isLoadingMoreRadio = uiState.musicState.isLoadingMoreRadio,
                hasMoreRadio = uiState.musicState.hasMoreRadio,
                radioError = uiState.musicState.radioError,
                currentPositionMs = playbackState.currentPositionMs,
                initialTab = uiState.musicState.lyricsQueueInitialTab,
                onSeekTo = viewModel.playerController::seekTo,
                onPlayRadioItem = { item, queue ->
                    viewModel.playMetadata(item, queue = queue, preferAudio = true)
                },
                onLoadMoreRadio = viewModel::loadMoreRadioQueue,
                onDismiss = viewModel::closeLyricsQueueSheet
            )
        }
    }
}

@Composable
private fun AppBottomNavBar(
    current: AppDestination,
    activeDownloadCount: Int,
    onSelect: (AppDestination) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 4.dp
    ) {
        val bottomDestinations = listOf(
            AppDestination.HOME,
            AppDestination.SHORTS,
            AppDestination.MUSIC,
            AppDestination.DOWNLOADS,
            AppDestination.LIBRARY
        )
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
            NavigationBarItem(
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
                label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("nav_tab_${dest.name.lowercase()}")
            )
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
