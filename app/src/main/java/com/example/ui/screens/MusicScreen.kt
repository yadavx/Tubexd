package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HistoryEntity
import com.example.data.model.FormatType
import com.example.data.model.StreamMetadata
import com.example.data.repository.YtMusicRepository.Companion.subtitleText
import com.example.data.repository.YtMusicRepository.Companion.toStreamMetadata
import com.example.engine.YouTubeAuthStore
import com.example.engine.YtAccountInfo
import com.example.ui.MusicUiState
import com.example.ui.components.AppIcons
import com.example.ui.components.AsMusicLogoMark
import com.example.ui.components.LocalNowPlayingTrackState
import com.example.ui.components.MusicHomeSkeleton
import com.example.ui.components.MusicListSkeleton
import com.example.ui.components.ThreeBarWaveAnimation
import com.example.ui.theme.AlbumMaskShape
import com.example.ui.theme.ArtistMaskShape
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.PlaylistMaskShape
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem
import kotlinx.coroutines.delay
import java.util.Calendar

private val MusicSearchFilterTabs = listOf(
    SearchFilter.SONGS to "Songs",
    SearchFilter.ARTISTS to "Artists",
    SearchFilter.ALBUMS to "Albums",
    SearchFilter.COMMUNITY_PLAYLISTS to "Playlists"
)

@Composable
fun MusicScreen(
    musicState: MusicUiState,
    bottomContentPadding: PaddingValues,
    onRefreshHome: () -> Unit,
    onPullRefreshSuspend: (suspend (subTab: Int, cookie: String?, forceRefresh: Boolean) -> Unit)? = null,
    onLoadMoreHome: () -> Unit,
    onSelectChip: (String?) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectSearchFilter: (SearchFilter) -> Unit,
    onSelectSearchAll: () -> Unit = {},
    onAddSongToPlaylist: (SongItem) -> Unit = {},
    onSubmitSearch: (String) -> Unit,
    onLoadMoreSearch: () -> Unit,
    onRemoveSearchHistory: (String) -> Unit = {},
    onClearSearchHistory: () -> Unit = {},
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onStartRadio: (SongItem) -> Unit,
    onOpenLyricsForSong: (SongItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onCloseAlbum: () -> Unit,
    onRetryAlbum: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onClosePlaylist: () -> Unit,
    onRetryPlaylist: () -> Unit,
    onLoadMorePlaylist: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onCloseArtist: () -> Unit,
    onRetryArtist: () -> Unit,
    onSelectSubTab: (Int) -> Unit = {},
    onRefreshCharts: () -> Unit = {},
    onRefreshMoods: () -> Unit = {},
    onOpenBrowseLink: (BrowseLink) -> Unit = {},
    onCloseBrowsePage: () -> Unit = {},
    onRetryBrowsePage: () -> Unit = {},
    onShuffleSongs: (List<SongItem>) -> Unit = {},
    onDownloadMedia: (StreamMetadata, FormatType) -> Unit,
    onDownloadSongs: (List<SongItem>) -> Unit = {},
    onSaveCollectionAsPlaylist: (String, List<SongItem>) -> Unit = { _, _ -> },
    recentHistory: List<HistoryEntity> = emptyList(),
    accountInfo: YtAccountInfo? = null,
    onPlayHistory: (HistoryEntity, List<HistoryEntity>) -> Unit = { _, _ -> },
    onOpenSettings: (() -> Unit)? = null,
    onOpenYouTubeLogin: (() -> Unit)? = null,
    onOpenArtistByName: (String) -> Unit = {},
    onRetryCommunity: () -> Unit = {},
    onPlayCommunityTrack: (CommunityTrack) -> Unit = {},
    onPlayCommunityPlaylist: (CommunityPlaylist) -> Unit = {},
    onRadioCommunityPlaylist: (CommunityPlaylist) -> Unit = {},
    onSaveCommunityPlaylist: (CommunityPlaylist) -> Unit = {},
    onRefreshQuickPicks: () -> Unit = {},
    onPlayAllQuickPicks: (CommunityTrack?) -> Unit = {},
    onRefreshSimilarArtists: () -> Unit = {},
    onClearPersonalizedCache: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var sheetSong by remember { mutableStateOf<SongItem?>(null) }
    var showDiscoveryCacheSheet by remember { mutableStateOf(false) }

    // Ordered BackHandler: Browse / Album / Playlist / Artist -> Music Search
    val showingBrowse = musicState.isLoadingBrowse || musicState.activeBrowsePage != null || musicState.browseError != null
    val showingAlbum = musicState.isLoadingAlbum || musicState.activeAlbumPage != null || musicState.albumError != null
    val showingPlaylist = musicState.isLoadingPlaylist || musicState.activePlaylistPage != null || musicState.playlistError != null
    val showingArtist = musicState.isLoadingArtist || musicState.activeArtistPage != null || musicState.artistError != null

    BackHandler(enabled = showingBrowse || showingAlbum || showingPlaylist || showingArtist || musicState.isSearchOpen) {
        when {
            showingAlbum -> onCloseAlbum()
            showingPlaylist -> onClosePlaylist()
            showingArtist -> onCloseArtist()
            showingBrowse -> onCloseBrowsePage()
            musicState.isSearchOpen -> onCloseSearch()
        }
    }

    val openItem: (YTItem, List<SongItem>) -> Unit = { item, siblingSongs ->
        when (item) {
            is SongItem -> onPlaySong(item, siblingSongs)
            is AlbumItem -> onOpenAlbum(item.id)
            is PlaylistItem -> onOpenPlaylist(item.playlistId ?: item.id)
            is ArtistItem -> onOpenArtist(item.id)
            is BrowseLink -> onOpenBrowseLink(item)
            else -> Unit
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            showingAlbum -> MusicAlbumView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseAlbum,
                onRetry = onRetryAlbum,
                onPlaySong = onPlaySong,
                onStartRadio = onStartRadio,
                onOpenArtist = onOpenArtist,
                onDownloadAll = onDownloadSongs,
                onSaveAsPlaylist = onSaveCollectionAsPlaylist,
                onSongMore = { sheetSong = it }
            )

            showingPlaylist -> MusicPlaylistView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onClosePlaylist,
                onRetry = onRetryPlaylist,
                onLoadMore = onLoadMorePlaylist,
                onItemClick = openItem,
                onPlayAll = { songs ->
                    songs.firstOrNull()?.let { onPlaySong(it, songs) }
                },
                onDownloadAll = onDownloadSongs,
                onSaveAsPlaylist = onSaveCollectionAsPlaylist,
                onSongMore = { sheetSong = it }
            )

            showingArtist -> MusicArtistView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseArtist,
                onRetry = onRetryArtist,
                onItemClick = openItem,
                onPlayAll = { songs ->
                    songs.firstOrNull()?.let { onPlaySong(it, songs) }
                },
                onShuffle = onShuffleSongs,
                onStartRadio = onStartRadio,
                onDownloadAll = onDownloadSongs,
                onSaveAsPlaylist = onSaveCollectionAsPlaylist,
                onOpenBrowseLink = onOpenBrowseLink,
                onSongMore = { sheetSong = it }
            )

            showingBrowse -> MusicBrowseView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseBrowsePage,
                onRetry = onRetryBrowsePage,
                onItemClick = openItem,
                onOpenBrowseLink = onOpenBrowseLink,
                onPlayAll = { songs ->
                    songs.firstOrNull()?.let { onPlaySong(it, songs) }
                },
                onDownloadAll = onDownloadSongs,
                onSaveAsPlaylist = onSaveCollectionAsPlaylist,
                onSongMore = { sheetSong = it }
            )

            musicState.isSearchOpen -> MusicSearchView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseSearch,
                onQueryChange = onSearchQueryChange,
                onClearQuery = onClearSearch,
                onSelectFilter = onSelectSearchFilter,
                onSelectAll = onSelectSearchAll,
                onAddSongToPlaylist = onAddSongToPlaylist,
                onSubmit = onSubmitSearch,
                onLoadMore = onLoadMoreSearch,
                onRemoveHistory = onRemoveSearchHistory,
                onClearHistory = onClearSearchHistory,
                onItemClick = openItem,
                onSongMore = { sheetSong = it }
            )

            else -> MusicHomeView(
                state = musicState,
                recentHistory = recentHistory,
                accountInfo = accountInfo,
                bottomContentPadding = bottomContentPadding,
                onRefresh = {
                    when (musicState.musicSubTab) {
                        1 -> onRefreshCharts()
                        2 -> onRefreshMoods()
                        else -> {
                            onRefreshHome()
                            onRetryCommunity()
                        }
                    }
                },
                onPullRefreshSuspend = onPullRefreshSuspend,
                onLoadMore = onLoadMoreHome,
                onSelectSubTab = onSelectSubTab,
                onSelectChip = onSelectChip,
                onOpenSettings = onOpenSettings,
                onOpenYouTubeLogin = onOpenYouTubeLogin,
                onOpenBrowseLink = onOpenBrowseLink,
                onPlayHistory = onPlayHistory,
                onOpenArtistByName = onOpenArtistByName,
                onRetryCommunity = onRetryCommunity,
                onPlayCommunityTrack = onPlayCommunityTrack,
                onPlayCommunityPlaylist = onPlayCommunityPlaylist,
                onRadioCommunityPlaylist = onRadioCommunityPlaylist,
                onSaveCommunityPlaylist = onSaveCommunityPlaylist,
                onRefreshQuickPicks = onRefreshQuickPicks,
                onPlayAllQuickPicks = onPlayAllQuickPicks,
                onRefreshSimilarArtists = onRefreshSimilarArtists,
                onOpenSimilarArtist = { artist -> onOpenArtist(artist.browseId) },
                onOpenCacheInfo = { showDiscoveryCacheSheet = true },
                onOpenPlaylist = onOpenPlaylist,
                onPlayAll = { songs ->
                    songs.firstOrNull()?.let { onPlaySong(it, songs) }
                },
                onItemClick = openItem,
                onSongMore = { sheetSong = it }
            )
        }
    }

    if (showDiscoveryCacheSheet) {
        PersonalizedCacheSheet(
            quickPicksCount = musicState.quickPicks.size,
            quickPicksSeedTitle = musicState.quickPicksSeedTitle,
            quickPicksCachedAt = musicState.quickPicksCachedAt,
            similarArtistsCount = musicState.similarArtists.size,
            similarArtistsSeedName = musicState.similarArtistsSeedName,
            similarArtistsCachedAt = musicState.similarArtistsCachedAt,
            onRefreshAll = {
                onRefreshQuickPicks()
                onRefreshSimilarArtists()
            },
            onClearCache = onClearPersonalizedCache,
            onDismiss = { showDiscoveryCacheSheet = false }
        )
    }

    sheetSong?.let { song ->
        val albumId = song.album?.id?.takeIf { it.isNotBlank() }
        val artistId = song.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }
        MusicSongActionsSheet(
            song = song,
            onDismiss = { sheetSong = null },
            onPlay = {
                sheetSong = null
                onPlaySong(song, listOf(song))
            },
            onStartRadio = {
                sheetSong = null
                onStartRadio(song)
            },
            onOpenLyrics = {
                sheetSong = null
                onOpenLyricsForSong(song)
            },
            onOpenAlbum = albumId?.let { id ->
                {
                    sheetSong = null
                    onOpenAlbum(id)
                }
            },
            onOpenArtist = artistId?.let { id ->
                {
                    sheetSong = null
                    onOpenArtist(id)
                }
            },
            onDownloadM4a = {
                sheetSong = null
                onDownloadMedia(song.toStreamMetadata().copy(isAudioOnly = true), FormatType.AUDIO_M4A)
            },
            onDownloadMp4 = {
                sheetSong = null
                onDownloadMedia(song.toStreamMetadata(), FormatType.VIDEO_MP4)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicHomeView(
    state: MusicUiState,
    recentHistory: List<HistoryEntity>,
    accountInfo: YtAccountInfo?,
    bottomContentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onPullRefreshSuspend: (suspend (subTab: Int, cookie: String?, forceRefresh: Boolean) -> Unit)?,
    onLoadMore: () -> Unit,
    onSelectSubTab: (Int) -> Unit,
    onSelectChip: (String?) -> Unit,
    onOpenSettings: (() -> Unit)?,
    onOpenYouTubeLogin: (() -> Unit)?,
    onOpenBrowseLink: (BrowseLink) -> Unit,
    onPlayHistory: (HistoryEntity, List<HistoryEntity>) -> Unit,
    onOpenArtistByName: (String) -> Unit,
    onRetryCommunity: () -> Unit,
    onPlayCommunityTrack: (CommunityTrack) -> Unit,
    onPlayCommunityPlaylist: (CommunityPlaylist) -> Unit,
    onRadioCommunityPlaylist: (CommunityPlaylist) -> Unit,
    onSaveCommunityPlaylist: (CommunityPlaylist) -> Unit,
    onRefreshQuickPicks: () -> Unit,
    onPlayAllQuickPicks: (CommunityTrack?) -> Unit,
    onRefreshSimilarArtists: () -> Unit,
    onOpenSimilarArtist: (com.example.data.repository.SimilarArtist) -> Unit,
    onOpenCacheInfo: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onPlayAll: (List<SongItem>) -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val homeListState = rememberLazyListState()
    val chartsListState = rememberLazyListState()
    val moodsListState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = homeListState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 2
        }
    }
    LaunchedEffect(shouldLoadMore, state.musicSubTab, state.hasMoreHome, state.sections.size) {
        if (state.musicSubTab == 0 && shouldLoadMore && state.hasMoreHome) onLoadMore()
    }

    val subTabs = remember { listOf("Home", "Charts", "Moods") }
    val bgColor = MaterialTheme.colorScheme.background
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    var showAllListenAgain by remember { mutableStateOf(false) }
    val pullState = rememberPullToRefreshState()

    val scrollableHeader: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp)
                .testTag("home_header"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .height(58.dp)
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsMusicLogoMark(
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(46.dp)
                    )
                    Text(
                        text = "MUSIC",
                        fontFamily = BrandFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("home_app_title")
                    )
                }
                if (onOpenSettings != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeaderProfileIconButton(
                            accountInfo = accountInfo,
                            onClick = {
                                if (accountInfo != null) {
                                    onOpenSettings.invoke()
                                } else {
                                    onOpenYouTubeLogin?.invoke() ?: onOpenSettings.invoke()
                                }
                            }
                        )
                        Surface(
                            shape = CircleShape,
                            shadowElevation = 0.dp,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            IconButton(
                                onClick = { onOpenSettings.invoke() },
                                modifier = Modifier.testTag("music_settings_button")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Settings,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(subTabs, key = { idx, _ -> "subtab_$idx" }) { idx, label ->
                    val selected = state.musicSubTab == idx
                    val tabBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = tween(200),
                        label = "subtab_bg_$idx"
                    )
                    val tabFg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        animationSpec = tween(200),
                        label = "subtab_fg_$idx"
                    )
                    val tabCorner by animateDpAsState(
                        targetValue = if (selected) 24.dp else 12.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "subtab_corner_$idx"
                    )
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(tabCorner))
                            .clickable { onSelectSubTab(idx) }
                            .testTag("music_subtab_${label.lowercase()}"),
                        color = Color.Transparent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                color = tabBg,
                                shadowElevation = 0.dp,
                                shape = RoundedCornerShape(tabCorner)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = tabFg,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                if (state.musicSubTab == 0 && state.chips.isNotEmpty()) {
                    items(state.chips, key = { "${it.id}_${it.params.orEmpty()}" }) { chip ->
                        val selected = state.selectedChipParams != null && state.selectedChipParams == chip.params
                        val chipCorner by animateDpAsState(
                            targetValue = if (selected) 24.dp else 12.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "chip_corner_${chip.id}"
                        )
                        val chipBg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            animationSpec = tween(180),
                            label = "chip_bg_${chip.id}"
                        )
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(chipCorner))
                                .clickable { onSelectChip(chip.params) }
                                .testTag("music_chip_${chip.title.lowercase().replace(" ", "_")}"),
                            color = Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    color = chipBg,
                                    shadowElevation = 0.dp,
                                    shape = RoundedCornerShape(chipCorner)
                                ) {
                                    Text(
                                        text = chip.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.TopCenter
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            state = pullState,
            onRefresh = {
                if (isRefreshing) return@PullToRefreshBox
                scope.launch {
                    isRefreshing = true
                    try {
                        val cookie = YouTubeAuthStore.getCookies(context)
                        if (onPullRefreshSuspend != null) {
                            onPullRefreshSuspend(state.musicSubTab, cookie, true)
                        } else {
                            onRefresh()
                        }
                    } finally {
                        isRefreshing = false
                    }
                }
            },
            indicator = {
                PullToRefreshDefaults.Indicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                    isRefreshing = isRefreshing,
                    state = pullState,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            // Full header now scrolls naturally inside each LazyColumn
            when (state.musicSubTab) {
                1 -> {
                    when {
                        state.isLoadingCharts && state.chartsSections.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                            scrollableHeader()
                            MusicListSkeleton(
                                topPadding = 8.dp,
                                bottomPadding = bottomContentPadding.calculateBottomPadding() + 20.dp,
                                itemCount = 9,
                                showRanks = true
                            )
                        }
                        !state.chartsError.isNullOrBlank() && state.chartsSections.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                            scrollableHeader()
                            CenteredError(state.chartsError, onRefresh)
                        }
                        else -> LazyColumn(
                            state = chartsListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(
                                top = 0.dp,
                                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                            )
                        ) {
                            item(key = "charts_scrollable_header") {
                                scrollableHeader()
                            }
                            itemsIndexed(
                                items = state.chartsSections,
                                key = { idx, s -> "charts_tab_${idx}_${s.title.orEmpty()}" }
                            ) { _, section ->
                                val isSongChart = section.items.isNotEmpty() && section.items.all { it is SongItem }
                                MusicSectionBlock(
                                    section = section,
                                    subtitleLabel = "India Top Charts",
                                    showRankNumbers = isSongChart,
                                    onItemClick = onItemClick,
                                    onSongMore = onSongMore,
                                    onOpenBrowseLink = onOpenBrowseLink,
                                    onPlayAllSongs = onPlayAll,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }

                2 -> {
                    when {
                        state.isLoadingMoods && state.moodsSections.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                            scrollableHeader()
                            MusicListSkeleton(
                                topPadding = 8.dp,
                                bottomPadding = bottomContentPadding.calculateBottomPadding() + 20.dp,
                                itemCount = 9,
                                showRanks = false
                            )
                        }
                        !state.moodsError.isNullOrBlank() && state.moodsSections.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                            scrollableHeader()
                            CenteredError(state.moodsError, onRefresh)
                        }
                        else -> LazyColumn(
                            state = moodsListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(
                                top = 0.dp,
                                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                            )
                        ) {
                            item(key = "moods_scrollable_header") {
                                scrollableHeader()
                            }
                            itemsIndexed(
                                items = state.moodsSections,
                                key = { idx, s -> "moods_tab_${idx}_${s.title.orEmpty()}" }
                            ) { _, section ->
                                MusicSectionBlock(
                                    section = section,
                                    onItemClick = onItemClick,
                                    onSongMore = onSongMore,
                                    onOpenBrowseLink = onOpenBrowseLink,
                                    onPlayAllSongs = onPlayAll,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }

                else -> {
                    when {
                        state.isLoadingHome && state.sections.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                            scrollableHeader()
                            MusicHomeSkeleton(
                                topPadding = 8.dp,
                                bottomPadding = bottomContentPadding.calculateBottomPadding() + 20.dp
                            )
                        }
                        !state.homeError.isNullOrBlank() && state.sections.isEmpty() -> Column(modifier = Modifier.fillMaxSize()) {
                            scrollableHeader()
                            CenteredError(state.homeError, onRefresh)
                        }
                        else -> LazyColumn(
                            state = homeListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp),
                            contentPadding = PaddingValues(
                                top = 0.dp,
                                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                            )
                        ) {
                            item(key = "home_scrollable_header") {
                                scrollableHeader()
                            }
                            if (recentHistory.isNotEmpty() && state.selectedChipParams == null) {
                                item(key = "home_listen_again") {
                                    val nowPlaying = LocalNowPlayingTrackState.current
                                    val topFour = remember(recentHistory) { recentHistory.take(4) }
                                    val rows = remember(topFour) { topFour.chunked(2) }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp, bottom = 10.dp)
                                            .animateItem()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Listen again",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            TextButton(
                                                onClick = { showAllListenAgain = true },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("listen_again_see_all")
                                            ) {
                                                Text(
                                                    text = "See all",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rows.forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    rowItems.forEach { hist ->
                                                        val isCurrentTrack = nowPlaying.matches(id = hist.videoId)
                                                        Surface(
                                                            shape = RoundedCornerShape(16.dp),
                                                            shadowElevation = 0.dp,
                                                            color = if (isCurrentTrack) {
                                                                MaterialTheme.colorScheme.primaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceContainerLow
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(60.dp)
                                                                .clip(RoundedCornerShape(16.dp))
                                                                .clickable { onPlayHistory(hist, recentHistory) }
                                                                .testTag("listen_again_${hist.videoId}")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .padding(end = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier.size(60.dp),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    MusicArtwork(
                                                                        url = hist.thumbnailUrl,
                                                                        contentDescription = hist.title,
                                                                        maskShape = RoundedCornerShape(
                                                                            topStart = 16.dp,
                                                                            bottomStart = 16.dp,
                                                                            topEnd = 4.dp,
                                                                            bottomEnd = 4.dp
                                                                        ),
                                                                        modifier = Modifier.fillMaxSize()
                                                                    )
                                                                    if (isCurrentTrack) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .fillMaxSize()
                                                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                                                                            contentAlignment = Alignment.Center
                                                                        ) {
                                                                            ThreeBarWaveAnimation(
                                                                                isPlaying = nowPlaying.isPlaying,
                                                                                color = MaterialTheme.colorScheme.primary,
                                                                                barWidth = 3.dp,
                                                                                maxHeight = 16.dp
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                                Spacer(modifier = Modifier.width(10.dp))
                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.Center
                                                                ) {
                                                                    Text(
                                                                        text = hist.title,
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                                                                        color = if (isCurrentTrack) {
                                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                                        } else {
                                                                            MaterialTheme.colorScheme.onSurface
                                                                        },
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Text(
                                                                        text = hist.uploader,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = if (isCurrentTrack) {
                                                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                                                        } else {
                                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                                        },
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    repeat(2 - rowItems.size) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (recentHistory.isNotEmpty() && state.selectedChipParams == null) {
                                item(key = "home_keep_listening") {
                                    KeepListeningShelf(
                                        recentHistory = recentHistory,
                                        onSongClick = { hist -> onPlayHistory(hist, recentHistory) },
                                        onArtistClick = onOpenArtistByName,
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            if (state.selectedChipParams == null && (state.isLoadingQuickPicks || state.quickPicks.isNotEmpty() || state.quickPicksError != null)) {
                                item(key = "home_quick_picks") {
                                    QuickPicksShelf(
                                        tracks = state.quickPicks,
                                        seedTitle = state.quickPicksSeedTitle,
                                        cachedAt = state.quickPicksCachedAt,
                                        isLoading = state.isLoadingQuickPicks,
                                        errorMessage = state.quickPicksError,
                                        onTrackClick = { track -> onPlayAllQuickPicks(track) },
                                        onPlayAll = { onPlayAllQuickPicks(null) },
                                        onRefresh = onRefreshQuickPicks,
                                        onOpenCacheInfo = onOpenCacheInfo,
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            if (state.selectedChipParams == null && (state.isLoadingCommunity || state.communityPlaylists.isNotEmpty() || state.communityError != null)) {
                                item(key = "home_from_the_community") {
                                    FromTheCommunityShelf(
                                        playlists = state.communityPlaylists,
                                        isLoading = state.isLoadingCommunity,
                                        errorMessage = state.communityError,
                                        onRetry = onRetryCommunity,
                                        onOpenPlaylist = onOpenPlaylist,
                                        onTrackClick = onPlayCommunityTrack,
                                        onPlaylistPlay = onPlayCommunityPlaylist,
                                        onPlaylistRadio = onRadioCommunityPlaylist,
                                        onPlaylistSave = onSaveCommunityPlaylist,
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            if (state.selectedChipParams == null && (state.isLoadingSimilarArtists || state.similarArtists.isNotEmpty() || state.similarArtistsError != null)) {
                                item(key = "home_fans_also_like") {
                                    FansAlsoLikeShelf(
                                        artists = state.similarArtists,
                                        seedArtistName = state.similarArtistsSeedName,
                                        isLoading = state.isLoadingSimilarArtists,
                                        errorMessage = state.similarArtistsError,
                                        onArtistClick = onOpenSimilarArtist,
                                        onRefresh = onRefreshSimilarArtists,
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            itemsIndexed(
                                items = state.sections,
                                key = { idx, s -> "music_sec_${idx}_${s.title.orEmpty()}" }
                            ) { _, section ->
                                MusicSectionBlock(
                                    section = section,
                                    onItemClick = onItemClick,
                                    onSongMore = onSongMore,
                                    onOpenBrowseLink = onOpenBrowseLink,
                                    onPlayAllSongs = onPlayAll,
                                    modifier = Modifier.animateItem()
                                )
                            }
                            if (state.isLoadingMoreHome) {
                                item(key = "music_loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAllListenAgain) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showAllListenAgain = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Listen again",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${recentHistory.size} recently played songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (recentHistory.isNotEmpty()) {
                            Button(
                                onClick = {
                                    showAllListenAgain = false
                                    onPlayHistory(recentHistory.first(), recentHistory)
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("listen_again_sheet_play_all")
                            ) {
                                Icon(AppIcons.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play all")
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = recentHistory,
                            key = { idx, item -> "all_la_${idx}_${item.videoUrl}" }
                        ) { _, hist ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        showAllListenAgain = false
                                        onPlayHistory(hist, recentHistory)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MusicArtwork(
                                        url = hist.thumbnailUrl,
                                        contentDescription = hist.title,
                                        maskShape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hist.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = hist.uploader,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = AppIcons.PlayArrow,
                                        contentDescription = "Play ${hist.title}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderProfileIconButton(
    accountInfo: YtAccountInfo?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fullName = accountInfo?.name?.trim()?.takeIf { it.isNotBlank() }
    val avatarUrl = accountInfo?.avatarUrl?.takeIf { it.isNotBlank() }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("music_profile_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (accountInfo != null) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                avatarUrl != null -> AsyncImage(
                    model = avatarUrl.toHdArtworkUrl(targetSize = 256),
                    contentDescription = fullName ?: "Account photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
                fullName != null -> Text(
                    text = fullName.first().uppercaseChar().toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                else -> Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Sign in",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private val QuickMusicSuggestions = listOf(
    "Arijit Singh",
    "Lo-fi chill",
    "Hindi hits",
    "Workout",
    "Punjabi",
    "90s Bollywood",
    "Indie pop",
    "Devotional"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusicSearchView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onSelectAll: () -> Unit,
    onAddSongToPlaylist: (SongItem) -> Unit,
    onSubmit: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 4
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMoreSearch, state.searchResults.size) {
        if (shouldLoadMore && state.hasMoreSearch) onLoadMore()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Rounded Pill Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("music_search_back")
            ) {
                Icon(
                    imageVector = AppIcons.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = "Search songs, artists, albums, playlists...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    onSubmit(state.searchQuery)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_search_input")
                        )
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = onClearQuery) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_input),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = {
                    focusManager.clearFocus()
                    onSubmit(state.searchQuery)
                },
                modifier = Modifier.testTag("music_search_submit")
            ) {
                Icon(
                    imageVector = AppIcons.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Filtered Search Chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "filter_all") {
                val selected = state.isAllSearchSelected
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectAll() }
                        .testTag("music_filter_all"),
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "All",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
            items(MusicSearchFilterTabs, key = { it.first.name }) { (filter, label) ->
                val selected = !state.isAllSearchSelected && state.searchFilter == filter
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectFilter(filter) }
                        .testTag("music_filter_${label.lowercase()}"),
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        val siblingSongs = remember(state.searchResults) {
            state.searchResults.filterIsInstance<SongItem>()
        }

        when {
            state.isSearching -> MusicListSkeleton(
                topPadding = 6.dp,
                bottomPadding = bottomContentPadding.calculateBottomPadding() + 18.dp,
                itemCount = 8,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            state.searchQuery.isNotBlank() && state.searchSuggestions.isNotEmpty() -> LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(
                    top = 4.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 18.dp
                )
            ) {
                item(key = "live_suggestions_label") {
                    Text(
                        text = "Suggestions",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                items(
                    items = state.searchSuggestions,
                    key = { "sug_$it" }
                ) { suggestion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                focusManager.clearFocus()
                                onSubmit(suggestion)
                            }
                            .padding(start = 16.dp, end = 4.dp)
                            .testTag("music_suggestion_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onQueryChange(suggestion) }) {
                            Icon(
                                imageVector = Icons.Rounded.NorthWest,
                                contentDescription = "Use suggestion",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            !state.searchError.isNullOrBlank() && state.searchResults.isEmpty() -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.searchError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            state.searchResults.isEmpty() -> LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                )
            ) {
                if (state.searchHistory.isNotEmpty()) {
                    item(key = "history_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Recent",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onClearHistory() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("music_clear_history"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    items(
                        items = state.searchHistory,
                        key = { "hist_$it" }
                    ) { query ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    focusManager.clearFocus()
                                    onSubmit(query)
                                }
                                .padding(start = 16.dp, end = 4.dp)
                                .testTag("music_history_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = query,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRemoveHistory(query) },
                                modifier = Modifier.testTag("music_history_remove")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                item(key = "quick_suggestions_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Suggestions",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            QuickMusicSuggestions.forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            focusManager.clearFocus()
                                            onSubmit(tag)
                                        }
                                        .testTag("music_quick_sug_${tag.lowercase().replace(" ", "_")}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            0.6.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Search YouTube Music for Songs, Artists, Albums, or Playlists.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            else -> {
                val showTopSong = state.isAllSearchSelected || state.searchFilter == SearchFilter.SONGS
                val topSong = if (showTopSong) state.searchResults.firstOrNull { it is SongItem } as? SongItem else null
                val remainingItems = if (topSong != null) {
                    state.searchResults.filterNot { it.id == topSong.id && it is SongItem }
                } else {
                    state.searchResults
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(
                        top = 10.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 18.dp
                    )
                ) {
                    if (topSong != null) {
                        item(key = "top_song_${topSong.id}") {
                            SearchTopSongCard(
                                song = topSong,
                                onPlay = { onItemClick(topSong, siblingSongs) },
                                onAdd = { onAddSongToPlaylist(topSong) },
                                onMore = { onSongMore(topSong) },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                    itemsIndexed(
                        items = remainingItems,
                        key = { idx, item -> "ms_${idx}_${item.id}" }
                    ) { _, item ->
                        MusicGenericRow(
                            item = item,
                            onClick = { onItemClick(item, siblingSongs) },
                            onSongMore = onSongMore
                        )
                    }
                    if (state.isLoadingMoreSearch) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTopSongCard(
    song: SongItem,
    onPlay: () -> Unit,
    onAdd: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = nowPlaying.matches(id = song.id)
    val cardBg = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val onCard = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onPlay)
            .testTag("search_top_song_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    MusicArtwork(
                        url = song.thumbnail,
                        contentDescription = song.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.48f)),
                            contentAlignment = Alignment.Center
                        ) {
                            ThreeBarWaveAnimation(
                                isPlaying = nowPlaying.isPlaying,
                                color = Color.White,
                                maxHeight = 20.dp
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isActive && nowPlaying.isPlaying) "NOW PLAYING" else "TOP SONG",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onCard,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val artistText = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
                    val dur = song.durationSeconds?.let { FormatUtils.formatDuration(it.toLong()) }.orEmpty()
                    val sub = listOfNotNull(artistText, dur.takeIf { it.isNotBlank() }).joinToString(" • ")
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isActive) {
                    ThreeBarWaveAnimation(
                        isPlaying = nowPlaying.isPlaying,
                        color = MaterialTheme.colorScheme.primary,
                        maxHeight = 16.dp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onPlay,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("search_top_song_play_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isActive && nowPlaying.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isActive && nowPlaying.isPlaying) "Playing" else "Play top song",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isActive && nowPlaying.isPlaying) "Playing" else "Play",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Surface(
                    onClick = onAdd,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("search_top_song_add_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add to playlist",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Surface(
                    onClick = onMore,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("search_top_song_more_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.MoreVert,
                            contentDescription = "More song options",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveHeroBackdrop(
    imageUrl: String?,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(380.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        if (!imageUrl.isNullOrBlank()) {
            val hdUrl = imageUrl.toHdArtworkUrl(1080)
            // Sharp full-width hero image filling the entire backdrop
            AsyncImage(
                model = hdUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Exact same full-size image blurred and progressively masked with DstIn
            // so top stays crystal sharp and bottom melts smoothly with ZERO horizontal seam
            AsyncImage(
                model = hdUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.34f to Color.Transparent,
                                0.60f to Color.Black.copy(alpha = 0.72f),
                                0.84f to Color.Black,
                                1.0f to Color.Black
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .blur(
                        radius = 24.dp,
                        edgeTreatment = BlurredEdgeTreatment.Rectangle
                    )
            )
        }
        // Subtle top scrim for crisp back button contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    )
                )
        )
        // Smooth multi-stop bottom mask fade into Material 3 background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.32f to Color.Transparent,
                        0.55f to bgColor.copy(alpha = 0.34f),
                        0.76f to bgColor.copy(alpha = 0.80f),
                        0.92f to bgColor.copy(alpha = 0.96f),
                        1.0f to bgColor
                    )
                )
        )
    }
}

@Composable
private fun ExpressiveCollapsingTopBar(
    title: String,
    isCollapsed: Boolean,
    onBack: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    val topBarAlpha by animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "collapsing_bar_alpha"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(bgColor.copy(alpha = topBarAlpha * 0.97f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isCollapsed) {
                    Color.Transparent
                } else {
                    Color.Black.copy(alpha = 0.42f)
                },
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(testTag)
                ) {
                    Icon(
                        imageVector = AppIcons.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = if (isCollapsed) MaterialTheme.colorScheme.onBackground else Color.White
                    )
                }
            }
            AnimatedVisibility(
                visible = isCollapsed,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140)),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp, end = 12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isCollapsed) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private val ExpressiveStartSegmentShape = RoundedCornerShape(
    topStart = 28.dp,
    bottomStart = 28.dp,
    topEnd = 6.dp,
    bottomEnd = 6.dp
)
private val ExpressiveMiddleSegmentShape = RoundedCornerShape(6.dp)
private val ExpressiveEndSegmentShape = RoundedCornerShape(
    topStart = 6.dp,
    bottomStart = 6.dp,
    topEnd = 28.dp,
    bottomEnd = 28.dp
)

@Composable
private fun HeroTonalIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    shape: androidx.compose.ui.graphics.Shape = ExpressiveMiddleSegmentShape
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .height(48.dp)
            .width(52.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun MusicAlbumView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onStartRadio: (SongItem) -> Unit,
    onOpenArtist: (String) -> Unit,
    onDownloadAll: (List<SongItem>) -> Unit,
    onSaveAsPlaylist: (String, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val albumPage = state.activeAlbumPage
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 230
        }
    }
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when {
            state.isLoadingAlbum -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = "Album", onBack = onBack)
                    CenteredLoader()
                }
            }
            albumPage == null -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = "Album", onBack = onBack)
                    CenteredError(state.albumError ?: "Could not load album.", onRetry)
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 24.dp)
                ) {
                    item(key = "album_hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor)
                        ) {
                            ExpressiveHeroBackdrop(imageUrl = albumPage.album.thumbnail)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 248.dp, start = 20.dp, end = 20.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = albumPage.album.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val artistText = albumPage.album.subtitleText()
                                if (artistText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val firstArtistId = albumPage.album.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                        modifier = if (firstArtistId != null) {
                                            Modifier.clickable { onOpenArtist(firstArtistId) }
                                        } else Modifier
                                    ) {
                                        Text(
                                            text = artistText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (firstArtistId != null) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!albumPage.description.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = albumPage.description!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (albumPage.songs.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { albumPage.songs.firstOrNull()?.let { onPlaySong(it, albumPage.songs) } },
                                            shape = ExpressiveStartSegmentShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.onBackground,
                                                contentColor = MaterialTheme.colorScheme.background
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("album_play_all_button")
                                        ) {
                                            Icon(AppIcons.PlayArrow, null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play all", fontWeight = FontWeight.SemiBold)
                                        }
                                        HeroTonalIconButton(
                                            icon = AppIcons.QueueMusic,
                                            contentDescription = "Start radio",
                                            onClick = { albumPage.songs.firstOrNull()?.let(onStartRadio) },
                                            testTag = "album_radio_button",
                                            shape = ExpressiveMiddleSegmentShape
                                        )
                                        HeroTonalIconButton(
                                            icon = AppIcons.Download,
                                            contentDescription = "Download album",
                                            onClick = { onDownloadAll(albumPage.songs) },
                                            testTag = "album_download_button",
                                            shape = ExpressiveMiddleSegmentShape
                                        )
                                        HeroTonalIconButton(
                                            icon = AppIcons.PlaylistAdd,
                                            contentDescription = "Save album as playlist",
                                            onClick = { onSaveAsPlaylist(albumPage.album.title, albumPage.songs) },
                                            testTag = "album_add_playlist_button",
                                            shape = ExpressiveEndSegmentShape
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                    itemsIndexed(albumPage.songs, key = { idx, s -> "alb_${idx}_${s.id}" }) { idx, song ->
                        MusicSongRow(
                            song = song,
                            trackNumber = idx + 1,
                            onClick = { onPlaySong(song, albumPage.songs) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
                ExpressiveCollapsingTopBar(
                    title = albumPage.album.title,
                    isCollapsed = isCollapsed,
                    onBack = onBack,
                    testTag = "music_album_back",
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun MusicPlaylistView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onPlayAll: (List<SongItem>) -> Unit,
    onDownloadAll: (List<SongItem>) -> Unit,
    onSaveAsPlaylist: (String, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val page = state.activePlaylistPage
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 4
        }
    }
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 230
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMorePlaylist, state.activePlaylistItems.size) {
        if (shouldLoadMore && state.hasMorePlaylist) onLoadMore()
    }
    val songs = remember(state.activePlaylistItems) {
        state.activePlaylistItems.filterIsInstance<SongItem>()
    }

    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when {
            state.isLoadingPlaylist -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = "Playlist", onBack = onBack)
                    CenteredLoader()
                }
            }

            page == null -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = "Playlist", onBack = onBack)
                    CenteredError(state.playlistError ?: "Could not load playlist.", onRetry)
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 24.dp)
                ) {
                    item(key = "playlist_hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor)
                        ) {
                            ExpressiveHeroBackdrop(imageUrl = page.playlist.thumbnail)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 248.dp, start = 20.dp, end = 20.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = page.playlist.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(page.playlist.subtitleText(), page.countText).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                                    ) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!page.description.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = page.description!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (songs.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { onPlayAll(songs) },
                                            shape = ExpressiveStartSegmentShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.onBackground,
                                                contentColor = MaterialTheme.colorScheme.background
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("playlist_play_all_button")
                                        ) {
                                            Icon(AppIcons.PlayArrow, null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play all (${songs.size})", fontWeight = FontWeight.SemiBold)
                                        }
                                        HeroTonalIconButton(
                                            icon = AppIcons.Download,
                                            contentDescription = "Download playlist",
                                            onClick = { onDownloadAll(songs) },
                                            testTag = "playlist_download_button",
                                            shape = ExpressiveMiddleSegmentShape
                                        )
                                        HeroTonalIconButton(
                                            icon = AppIcons.PlaylistAdd,
                                            contentDescription = "Save playlist to library",
                                            onClick = { onSaveAsPlaylist(page.playlist.title, songs) },
                                            testTag = "playlist_add_playlist_button",
                                            shape = ExpressiveEndSegmentShape
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                    itemsIndexed(state.activePlaylistItems, key = { idx, item -> "pl_${idx}_${item.id}" }) { _, item ->
                        MusicGenericRow(
                            item = item,
                            onClick = { onItemClick(item, songs) },
                            onSongMore = onSongMore
                        )
                    }
                    if (state.isLoadingMorePlaylist) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
                ExpressiveCollapsingTopBar(
                    title = page.playlist.title,
                    isCollapsed = isCollapsed,
                    onBack = onBack,
                    testTag = "music_playlist_back",
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun MusicArtistView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onPlayAll: (List<SongItem>) -> Unit,
    onShuffle: (List<SongItem>) -> Unit,
    onStartRadio: (SongItem) -> Unit,
    onDownloadAll: (List<SongItem>) -> Unit,
    onSaveAsPlaylist: (String, List<SongItem>) -> Unit,
    onOpenBrowseLink: (BrowseLink) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val page = state.activeArtistPage
    var bioExpanded by remember(page?.artist?.id) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 230
        }
    }
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when {
            state.isLoadingArtist -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = "Artist", onBack = onBack)
                    CenteredLoader()
                }
            }

            page == null -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = "Artist", onBack = onBack)
                    CenteredError(state.artistError ?: "Could not load artist.", onRetry)
                }
            }

            else -> {
                val allArtistSongs = remember(page.sections) {
                    page.sections.flatMap { it.items.filterIsInstance<SongItem>() }.distinctBy { it.id }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 24.dp)
                ) {
                    item(key = "artist_hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor)
                        ) {
                            ExpressiveHeroBackdrop(imageUrl = page.artist.thumbnail)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 248.dp, start = 20.dp, end = 20.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = page.artist.title,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!page.subscriberCountText.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                                    ) {
                                        Text(
                                            text = page.subscriberCountText!!,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                if (allArtistSongs.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { onPlayAll(allArtistSongs) },
                                            shape = ExpressiveStartSegmentShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.onBackground,
                                                contentColor = MaterialTheme.colorScheme.background
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("artist_play_button")
                                        ) {
                                            Icon(AppIcons.PlayArrow, null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play", fontWeight = FontWeight.SemiBold)
                                        }
                                        HeroTonalIconButton(
                                            icon = AppIcons.Shuffle,
                                            contentDescription = stringResource(R.string.cd_shuffle),
                                            onClick = { onShuffle(allArtistSongs) },
                                            testTag = "artist_shuffle_button",
                                            shape = ExpressiveMiddleSegmentShape
                                        )
                                        HeroTonalIconButton(
                                            icon = AppIcons.QueueMusic,
                                            contentDescription = "Start radio",
                                            onClick = { onStartRadio(allArtistSongs.first()) },
                                            testTag = "artist_radio_button",
                                            shape = ExpressiveMiddleSegmentShape
                                        )
                                        HeroTonalIconButton(
                                            icon = AppIcons.Download,
                                            contentDescription = "Download songs",
                                            onClick = { onDownloadAll(allArtistSongs) },
                                            testTag = "artist_download_button",
                                            shape = ExpressiveMiddleSegmentShape
                                        )
                                        HeroTonalIconButton(
                                            icon = AppIcons.PlaylistAdd,
                                            contentDescription = "Save artist songs as playlist",
                                            onClick = { onSaveAsPlaylist("${page.artist.title} Mix", allArtistSongs) },
                                            testTag = "artist_add_playlist_button",
                                            shape = ExpressiveEndSegmentShape
                                        )
                                    }
                                }
                                if (!page.description.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = page.description!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = if (bioExpanded) Int.MAX_VALUE else 3,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { bioExpanded = !bioExpanded }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                    itemsIndexed(page.sections, key = { idx, s -> "art_sec_${idx}_${s.title.orEmpty()}" }) { _, section ->
                        MusicSectionBlock(
                            section = section,
                            onItemClick = onItemClick,
                            onSongMore = onSongMore,
                            onOpenBrowseLink = onOpenBrowseLink,
                            onPlayAllSongs = onPlayAll
                        )
                    }
                }
                ExpressiveCollapsingTopBar(
                    title = page.artist.title,
                    isCollapsed = isCollapsed,
                    onBack = onBack,
                    testTag = "music_artist_back",
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun MusicBrowseView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onOpenBrowseLink: (BrowseLink) -> Unit,
    onPlayAll: (List<SongItem>) -> Unit,
    onDownloadAll: (List<SongItem>) -> Unit,
    onSaveAsPlaylist: (String, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val page = state.activeBrowsePage
    val browseTitle = state.activeBrowseTitle ?: "Explore"
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 200
        }
    }
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when {
            state.isLoadingBrowse -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = browseTitle, onBack = onBack)
                    CenteredLoader()
                }
            }
            page == null -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SubPageTopBar(title = browseTitle, onBack = onBack)
                    CenteredError(state.browseError ?: "Could not load page.", onRetry)
                }
            }
            else -> {
                val allSongs = remember(page.sections) {
                    page.sections.flatMap { it.items.filterIsInstance<SongItem>() }.distinctBy { it.id }
                }
                val heroThumb = remember(page.sections) {
                    page.sections.asSequence()
                        .flatMap { it.items.asSequence() }
                        .mapNotNull { it.thumbnail?.takeIf { url -> url.isNotBlank() } }
                        .firstOrNull()
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 24.dp)
                ) {
                    item(key = "browse_hero") {
                        if (!heroThumb.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bgColor)
                            ) {
                                ExpressiveHeroBackdrop(imageUrl = heroThumb)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 258.dp, start = 20.dp, end = 20.dp, bottom = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = browseTitle,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (allSongs.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = { onPlayAll(allSongs) },
                                                shape = ExpressiveStartSegmentShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                                    contentColor = MaterialTheme.colorScheme.background
                                                ),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("browse_play_all_button")
                                            ) {
                                                Icon(AppIcons.PlayArrow, null, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Play all", fontWeight = FontWeight.SemiBold)
                                            }
                                            HeroTonalIconButton(
                                                icon = AppIcons.Download,
                                                contentDescription = "Download songs",
                                                onClick = { onDownloadAll(allSongs) },
                                                testTag = "browse_download_button",
                                                shape = ExpressiveMiddleSegmentShape
                                            )
                                            HeroTonalIconButton(
                                                icon = AppIcons.PlaylistAdd,
                                                contentDescription = "Save as playlist",
                                                onClick = { onSaveAsPlaylist(browseTitle, allSongs) },
                                                testTag = "browse_add_playlist_button",
                                                shape = ExpressiveEndSegmentShape
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        } else {
                            Spacer(modifier = Modifier.height(62.dp))
                            Text(
                                text = browseTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                            )
                        }
                    }
                    itemsIndexed(page.sections, key = { idx, s -> "br_sec_${idx}_${s.title.orEmpty()}" }) { _, section ->
                        MusicSectionBlock(
                            section = section,
                            onItemClick = onItemClick,
                            onSongMore = onSongMore,
                            onOpenBrowseLink = onOpenBrowseLink,
                            onPlayAllSongs = onPlayAll
                        )
                    }
                }
                ExpressiveCollapsingTopBar(
                    title = browseTitle,
                    isCollapsed = isCollapsed,
                    onBack = onBack,
                    testTag = "music_browse_back",
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun SubPageTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("music_subpage_back")) {
            Icon(
                imageVector = AppIcons.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun CenteredLoader() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun CenteredLoaderWithText(label: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CenteredError(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Button(onClick = onRetry, shape = RoundedCornerShape(50), modifier = Modifier.height(48.dp)) {
                Text("Retry")
            }
        }
    }
}
