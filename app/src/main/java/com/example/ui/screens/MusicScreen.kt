package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.engine.YtAccountInfo
import com.example.ui.MusicUiState
import com.example.ui.components.MusicHomeSkeleton
import com.example.ui.components.MusicListSkeleton
import com.example.ui.theme.AlbumMaskShape
import com.example.ui.theme.ArtistMaskShape
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.PlaylistMaskShape
import com.example.ui.theme.toHdArtworkUrl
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
    onLoadMoreHome: () -> Unit,
    onSelectChip: (String?) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectSearchFilter: (SearchFilter) -> Unit,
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
    recentHistory: List<HistoryEntity> = emptyList(),
    accountInfo: YtAccountInfo? = null,
    onPlayHistory: (HistoryEntity, List<HistoryEntity>) -> Unit = { _, _ -> },
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var sheetSong by remember { mutableStateOf<SongItem?>(null) }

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
                onSongMore = { sheetSong = it }
            )

            musicState.isSearchOpen -> MusicSearchView(
                state = musicState,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseSearch,
                onQueryChange = onSearchQueryChange,
                onClearQuery = onClearSearch,
                onSelectFilter = onSelectSearchFilter,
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
                        else -> onRefreshHome()
                    }
                },
                onLoadMore = onLoadMoreHome,
                onSelectSubTab = onSelectSubTab,
                onSelectChip = onSelectChip,
                onOpenSettings = onOpenSettings,
                onOpenBrowseLink = onOpenBrowseLink,
                onPlayHistory = onPlayHistory,
                onPlayAll = { songs ->
                    songs.firstOrNull()?.let { onPlaySong(it, songs) }
                },
                onItemClick = openItem,
                onSongMore = { sheetSong = it }
            )
        }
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

@Composable
private fun MusicHomeView(
    state: MusicUiState,
    recentHistory: List<HistoryEntity>,
    accountInfo: YtAccountInfo?,
    bottomContentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectSubTab: (Int) -> Unit,
    onSelectChip: (String?) -> Unit,
    onOpenSettings: (() -> Unit)?,
    onOpenBrowseLink: (BrowseLink) -> Unit,
    onPlayHistory: (HistoryEntity, List<HistoryEntity>) -> Unit,
    onPlayAll: (List<SongItem>) -> Unit,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val homeListState = rememberLazyListState()
    val chartsListState = rememberLazyListState()
    val moodsListState = rememberLazyListState()
    val activeListState = when (state.musicSubTab) {
        1 -> chartsListState
        2 -> moodsListState
        else -> homeListState
    }

    val isHeaderCollapsed by remember(state.musicSubTab) {
        derivedStateOf {
            activeListState.firstVisibleItemIndex > 0 || activeListState.firstVisibleItemScrollOffset > 52
        }
    }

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
    val titleSizeSp by animateFloatAsState(
        targetValue = if (isHeaderCollapsed) 21f else 28f,
        animationSpec = tween(durationMillis = 220),
        label = "home_title_size"
    )
    val topRowHeight by animateDpAsState(
        targetValue = if (isHeaderCollapsed) 48.dp else 58.dp,
        animationSpec = tween(durationMillis = 220),
        label = "home_header_height"
    )
    val iconOuterSize by animateDpAsState(
        targetValue = if (isHeaderCollapsed) 26.dp else 30.dp,
        animationSpec = tween(durationMillis = 220),
        label = "home_icon_size"
    )
    val headerTopInset = 116.dp

    val primaryGlow = MaterialTheme.colorScheme.primary
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary
    val isDarkSurface = (bgColor.red * 0.299f + bgColor.green * 0.587f + bgColor.blue * 0.114f) < 0.5f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.TopCenter
    ) {
        // Ambient Home backdrop glow inspired by YouTube Music / M3 Expressive
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to primaryGlow.copy(alpha = if (isDarkSurface) 0.24f else 0.16f),
                            0.45f to tertiaryGlow.copy(alpha = if (isDarkSurface) 0.11f else 0.08f),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (isDarkSurface) 0.18f else 0.12f),
                            Color.Transparent
                        ),
                        radius = 780f
                    )
                )
        )

        // Scrollable content sits underneath the soft-masked floating header
        when (state.musicSubTab) {
            1 -> {
                when {
                    state.isLoadingCharts && state.chartsSections.isEmpty() -> MusicListSkeleton(
                        topPadding = headerTopInset,
                        bottomPadding = bottomContentPadding.calculateBottomPadding() + 20.dp,
                        itemCount = 9,
                        showRanks = true
                    )
                    !state.chartsError.isNullOrBlank() && state.chartsSections.isEmpty() -> CenteredError(state.chartsError, onRefresh)
                    else -> LazyColumn(
                        state = chartsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(
                            top = headerTopInset,
                            bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                        )
                    ) {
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
                                onPlayAllSongs = onPlayAll
                            )
                        }
                    }
                }
            }

            2 -> {
                when {
                    state.isLoadingMoods && state.moodsSections.isEmpty() -> MusicListSkeleton(
                        topPadding = headerTopInset,
                        bottomPadding = bottomContentPadding.calculateBottomPadding() + 20.dp,
                        itemCount = 9,
                        showRanks = false
                    )
                    !state.moodsError.isNullOrBlank() && state.moodsSections.isEmpty() -> CenteredError(state.moodsError, onRefresh)
                    else -> LazyColumn(
                        state = moodsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(
                            top = headerTopInset,
                            bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                        )
                    ) {
                        itemsIndexed(
                            items = state.moodsSections,
                            key = { idx, s -> "moods_tab_${idx}_${s.title.orEmpty()}" }
                        ) { _, section ->
                            MusicSectionBlock(
                                section = section,
                                onItemClick = onItemClick,
                                onSongMore = onSongMore,
                                onOpenBrowseLink = onOpenBrowseLink,
                                onPlayAllSongs = onPlayAll
                            )
                        }
                    }
                }
            }

            else -> {
                when {
                    state.isLoadingHome && state.sections.isEmpty() -> MusicHomeSkeleton(
                        topPadding = headerTopInset,
                        bottomPadding = bottomContentPadding.calculateBottomPadding() + 20.dp
                    )
                    !state.homeError.isNullOrBlank() && state.sections.isEmpty() -> CenteredError(state.homeError, onRefresh)
                    else -> LazyColumn(
                        state = homeListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(
                            top = headerTopInset,
                            bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                        )
                    ) {
                        if (state.selectedChipParams == null) {
                            item(key = "home_greeting_banner") {
                                MusicGreetingBanner(
                                    accountInfo = accountInfo,
                                    onClick = { onOpenSettings?.invoke() },
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
                                )
                            }
                        }
                        if (recentHistory.isNotEmpty() && state.selectedChipParams == null) {
                            item(key = "home_listen_again") {
                                val topRecent = remember(recentHistory) { recentHistory.take(12) }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 6.dp)
                                ) {
                                    Text(
                                        text = "Listen again",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(
                                            items = topRecent,
                                            key = { "listen_again_${it.videoUrl}" }
                                        ) { hist ->
                                            Column(
                                                modifier = Modifier
                                                    .width(124.dp)
                                                    .clickable { onPlayHistory(hist, topRecent) }
                                                    .testTag("listen_again_${hist.videoId}")
                                            ) {
                                                MusicArtwork(
                                                    url = hist.thumbnailUrl,
                                                    contentDescription = hist.title,
                                                    maskShape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .size(124.dp)
                                                        .shadow(
                                                            elevation = 8.dp,
                                                            shape = RoundedCornerShape(14.dp),
                                                            ambientColor = primaryGlow.copy(alpha = 0.28f),
                                                            spotColor = Color.Black.copy(alpha = 0.42f)
                                                        )
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = hist.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onBackground,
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
                                        }
                                    }
                                }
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
                                onPlayAllSongs = onPlayAll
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

        // Full-width soft-masked header: collapses smoothly on scroll-up to show ONLY app icon + "Music"
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colorStops = if (isHeaderCollapsed) {
                            arrayOf(
                                0.0f to bgColor.copy(alpha = 0.94f),
                                0.62f to bgColor.copy(alpha = 0.84f),
                                1.0f to Color.Transparent
                            )
                        } else {
                            arrayOf(
                                0.0f to bgColor.copy(alpha = 0.52f),
                                0.65f to bgColor.copy(alpha = 0.28f),
                                1.0f to Color.Transparent
                            )
                        }
                    )
                )
                .padding(bottom = if (isHeaderCollapsed) 18.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .height(topRowHeight)
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(iconOuterSize)
                        .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = primaryGlow.copy(alpha = 0.45f))
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier.size(iconOuterSize * 0.62f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(iconOuterSize * 0.38f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Music",
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = titleSizeSp.sp,
                    letterSpacing = (-0.7).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.weight(1f))
                AnimatedVisibility(
                    visible = !isHeaderCollapsed && onOpenSettings != null,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(150))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val avatarUrl = accountInfo?.avatarUrl?.takeIf { it.isNotBlank() }
                        val showHeaderAvatar = avatarUrl != null && (state.musicSubTab != 0 || state.selectedChipParams != null)
                        if (showHeaderAvatar) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onOpenSettings?.invoke() }
                                    .testTag("music_profile_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = avatarUrl.toHdArtworkUrl(targetSize = 256),
                                    contentDescription = accountInfo?.name?.ifBlank { "YouTube account" } ?: "YouTube account",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            shadowElevation = 4.dp,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                        ) {
                            IconButton(
                                onClick = { onOpenSettings?.invoke() },
                                modifier = Modifier.testTag("music_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isHeaderCollapsed,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(subTabs, key = { idx, _ -> "subtab_$idx" }) { idx, label ->
                            val selected = state.musicSubTab == idx
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectSubTab(idx) }
                                    .testTag("music_subtab_${label.lowercase()}"),
                                color = Color.Transparent
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                                        shadowElevation = if (selected) 5.dp else 1.dp,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (state.musicSubTab == 0 && state.chips.isNotEmpty()) {
                            items(state.chips, key = { "${it.id}_${it.params.orEmpty()}" }) { chip ->
                                val selected = state.selectedChipParams != null && state.selectedChipParams == chip.params
                                val chipAccent = chip.color?.let { Color(it.toInt()) }
                                Surface(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectChip(chip.params) }
                                        .testTag("music_chip_${chip.title.lowercase().replace(" ", "_")}"),
                                    color = Color.Transparent
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Surface(
                                            color = when {
                                                selected -> MaterialTheme.colorScheme.primary
                                                chipAccent != null -> chipAccent.copy(alpha = 0.16f)
                                                else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f)
                                            },
                                            shadowElevation = if (selected) 4.dp else 0.5.dp,
                                            border = if (!selected && chipAccent != null) {
                                                BorderStroke(0.8.dp, chipAccent.copy(alpha = 0.45f))
                                            } else null,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = chip.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

private fun resolveTimeGreeting(): Triple<String, String, String> {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> Triple("Good morning", "☀️", "Fresh beats for your morning")
        in 12..16 -> Triple("Good afternoon", "🌤️", "Keep the vibe going")
        in 17..20 -> Triple("Good evening", "🌆", "Unwind with your favorites")
        else -> Triple("Good night", "🌙", "Late night sounds")
    }
}

@Composable
private fun MusicGreetingBanner(
    accountInfo: YtAccountInfo?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var greetingState by remember { mutableStateOf(resolveTimeGreeting()) }
    LaunchedEffect(Unit) {
        while (true) {
            greetingState = resolveTimeGreeting()
            delay(60_000L)
        }
    }
    val (greeting, emoji, tagline) = greetingState
    val displayName = accountInfo?.name?.trim()?.takeIf { it.isNotBlank() }
    val handle = accountInfo?.handle?.trim()?.takeIf { it.isNotBlank() }
    val avatarUrl = accountInfo?.avatarUrl?.takeIf { it.isNotBlank() }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f),
        shadowElevation = 4.dp,
        border = BorderStroke(
            width = 0.8.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("music_greeting_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(
                    width = 1.6.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                ),
                shadowElevation = 4.dp,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        avatarUrl != null -> AsyncImage(
                            model = avatarUrl.toHdArtworkUrl(targetSize = 256),
                            contentDescription = displayName ?: "Account avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                        displayName != null -> Text(
                            text = displayName.first().uppercaseChar().toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Sign in",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$greeting $emoji",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displayName ?: "Sign in to YouTube Music",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = handle ?: tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = emoji,
                        fontSize = 18.sp
                    )
                }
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
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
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
                    imageVector = Icons.Rounded.Search,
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
            items(MusicSearchFilterTabs) { (filter, label) ->
                val selected = state.searchFilter == filter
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
                            imageVector = Icons.Rounded.Search,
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
                                                imageVector = Icons.Rounded.Search,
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

            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 18.dp)
            ) {
                itemsIndexed(
                    items = state.searchResults,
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

@Composable
private fun MusicAlbumView(
    state: MusicUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onStartRadio: (SongItem) -> Unit,
    onOpenArtist: (String) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val albumPage = state.activeAlbumPage
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubPageTopBar(title = "Album", onBack = onBack)
        when {
            state.isLoadingAlbum -> CenteredLoader()
            albumPage == null -> CenteredError(state.albumError ?: "Could not load album.", onRetry)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MusicArtwork(
                            url = albumPage.album.thumbnail,
                            contentDescription = stringResource(R.string.cd_album_art),
                            maskShape = AlbumMaskShape,
                            modifier = Modifier.size(204.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = albumPage.album.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        val artistText = albumPage.album.subtitleText()
                        if (artistText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val firstArtistId = albumPage.album.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                            Text(
                                text = artistText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (firstArtistId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (firstArtistId != null) Modifier.clickable { onOpenArtist(firstArtistId) } else Modifier
                            )
                        }
                        if (!albumPage.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = albumPage.description!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { albumPage.songs.firstOrNull()?.let { onPlaySong(it, albumPage.songs) } },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("album_play_all_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play all")
                            }
                            OutlinedButton(
                                onClick = { albumPage.songs.firstOrNull()?.let(onStartRadio) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("album_radio_button")
                            ) {
                                Icon(Icons.Rounded.QueueMusic, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Radio")
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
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
    LaunchedEffect(shouldLoadMore, state.hasMorePlaylist, state.activePlaylistItems.size) {
        if (shouldLoadMore && state.hasMorePlaylist) onLoadMore()
    }
    val songs = remember(state.activePlaylistItems) {
        state.activePlaylistItems.filterIsInstance<SongItem>()
    }

    val bgColor = MaterialTheme.colorScheme.background
    val heroMaskShape = remember { RoundedCornerShape(22.dp) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when {
            state.isLoadingPlaylist -> {
                SubPageTopBar(title = "Playlist", onBack = onBack)
                CenteredLoader()
            }

            page == null -> {
                SubPageTopBar(title = "Playlist", onBack = onBack)
                CenteredError(state.playlistError ?: "Could not load playlist.", onRetry)
            }

            else -> LazyColumn(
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
                        // Full-bleed blurred playlist artwork backdrop
                        if (!page.playlist.thumbnail.isNullOrBlank()) {
                            AsyncImage(
                                model = page.playlist.thumbnail.toHdArtworkUrl(720),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
                                    .blur(28.dp)
                            )
                        }
                        // Soft gradient mask blending blurred art into theme background
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            bgColor.copy(alpha = 0.24f),
                                            bgColor.copy(alpha = 0.72f),
                                            bgColor
                                        )
                                    )
                                )
                        )

                        // Floating circular back button
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.36f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 10.dp, top = 8.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("music_playlist_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = Color.White
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = heroMaskShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.5.dp,
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier
                                    .size(192.dp)
                                    .shadow(elevation = 14.dp, shape = heroMaskShape)
                            ) {
                                MusicArtwork(
                                    url = page.playlist.thumbnail,
                                    contentDescription = page.playlist.title,
                                    maskShape = heroMaskShape,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = page.playlist.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            val meta = listOfNotNull(page.playlist.subtitleText(), page.countText).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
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
                                Button(
                                    onClick = { onPlayAll(songs) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.onBackground,
                                        contentColor = MaterialTheme.colorScheme.background
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("playlist_play_all_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play all (${songs.size})", fontWeight = FontWeight.SemiBold)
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
    onOpenBrowseLink: (BrowseLink) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val page = state.activeArtistPage
    var bioExpanded by remember(page?.artist?.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            state.isLoadingArtist -> {
                SubPageTopBar(title = "Artist", onBack = onBack)
                CenteredLoader()
            }

            page == null -> {
                SubPageTopBar(title = "Artist", onBack = onBack)
                CenteredError(state.artistError ?: "Could not load artist.", onRetry)
            }

            else -> {
                val allArtistSongs = remember(page.sections) {
                    page.sections.flatMap { it.items.filterIsInstance<SongItem>() }.distinctBy { it.id }
                }
                val bgColor = MaterialTheme.colorScheme.background
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 24.dp)
                ) {
                    item(key = "artist_hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bgColor)
                        ) {
                            // Full-bleed blurred hero artwork backdrop
                            if (!page.artist.thumbnail.isNullOrBlank()) {
                                AsyncImage(
                                    model = page.artist.thumbnail.toHdArtworkUrl(720),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(330.dp)
                                        .blur(28.dp)
                                )
                            }
                            // Soft gradient mask blending blurred hero into theme surface
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(330.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                bgColor.copy(alpha = 0.24f),
                                                bgColor.copy(alpha = 0.70f),
                                                bgColor
                                            )
                                        )
                                    )
                            )

                            // Floating back button
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.36f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 10.dp, top = 8.dp)
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("music_artist_back")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                        tint = Color.White
                                    )
                                }
                            }

                            // Circular masked Artist avatar + Name + Subscriber count + Bio + Actions
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = ArtistMaskShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)),
                                    modifier = Modifier
                                        .size(148.dp)
                                        .shadow(elevation = 14.dp, shape = ArtistMaskShape)
                                ) {
                                    MusicArtwork(
                                        url = page.artist.thumbnail,
                                        contentDescription = stringResource(R.string.cd_artist_avatar),
                                        isCircular = true,
                                        maskShape = ArtistMaskShape,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = page.artist.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )
                                if (!page.subscriberCountText.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                                    ) {
                                        Text(
                                            text = page.subscriberCountText!!,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (allArtistSongs.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { onPlayAll(allArtistSongs) },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.onBackground,
                                                contentColor = MaterialTheme.colorScheme.background
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("artist_play_button")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play", fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedButton(
                                            onClick = { onShuffle(allArtistSongs) },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("artist_shuffle_button")
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, stringResource(R.string.cd_shuffle), modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Shuffle")
                                        }
                                        OutlinedButton(
                                            onClick = { onStartRadio(allArtistSongs.first()) },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("artist_radio_button")
                                        ) {
                                            Icon(Icons.Rounded.QueueMusic, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Radio")
                                        }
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
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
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
    onSongMore: (SongItem) -> Unit
) {
    val page = state.activeBrowsePage
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubPageTopBar(
            title = state.activeBrowseTitle ?: "Explore",
            onBack = onBack
        )
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        when {
            state.isLoadingBrowse -> CenteredLoader()
            page == null -> CenteredError(state.browseError ?: "Could not load page.", onRetry)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp)
            ) {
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
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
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
