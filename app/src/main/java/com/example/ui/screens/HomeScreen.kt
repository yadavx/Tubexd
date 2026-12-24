package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HistoryEntity
import com.example.data.model.EngineStatus
import com.example.data.model.StreamMetadata
import com.example.data.repository.YtMusicRepository.Companion.toStreamMetadata
import com.example.ui.StreamVaultUiState
import com.example.ui.components.BrandWordmark
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.CompactEngineDot
import com.example.ui.components.VideoResultCard
import com.example.ui.components.VideoSkeletonCard
import com.example.util.FormatUtils
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem

// Official YouTube original kiosk categories ONLY (no demo search queries!)
private val OriginalYouTubeCategories = listOf(
    "All",
    "Trending",
    "Music",
    "Gaming",
    "Movies",
    "Podcasts",
    "Live"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: StreamVaultUiState,
    engineStatus: EngineStatus,
    recentHistory: List<HistoryEntity>,
    isDarkTheme: Boolean,
    bottomContentPadding: PaddingValues,
    onOpenSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onPlayVideo: (StreamMetadata, List<StreamMetadata>) -> Unit,
    onChannelClick: (StreamMetadata) -> Unit,
    onOpenDownloadSheet: (StreamMetadata) -> Unit,
    onQuickAudioDownload: (StreamMetadata) -> Unit,
    onToggleBookmark: (StreamMetadata) -> Unit,
    onPasteAndDownloadUrl: (String) -> Unit,
    onPlayHistory: (HistoryEntity, List<StreamMetadata>) -> Unit,
    onRefreshFeed: () -> Unit,
    onLoadMoreHome: () -> Unit = {},
    onLoadMoreSelectedKiosk: () -> Unit = {},
    onLoadMoreMusic: () -> Unit = {},
    onLoadMoreGaming: () -> Unit = {},
    onLoadMoreMovies: () -> Unit = {},
    onLoadMorePodcasts: () -> Unit = {},
    onLoadMoreLive: () -> Unit = {},
    onRetryEngine: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onPlayExploreSong: (SongItem, List<SongItem>) -> Unit = { _, _ -> },
    onStartExploreRadio: (SongItem) -> Unit = {},
    onOpenExploreLyrics: (SongItem) -> Unit = {},
    onOpenExploreAlbum: (String) -> Unit = {},
    onOpenExplorePlaylist: (String) -> Unit = {},
    onOpenExploreArtist: (String) -> Unit = {},
    onOpenExploreBrowseLink: (BrowseLink) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val feedListState = rememberLazyListState()
    var activeActionItem by remember { mutableStateOf<StreamMetadata?>(null) }
    var activeExploreSong by remember { mutableStateOf<SongItem?>(null) }

    val isAllSelected = uiState.selectedCategory == "All"

    val handleExploreItemClick: (YTItem, List<SongItem>) -> Unit = { item, siblingSongs ->
        when (item) {
            is SongItem -> onPlayExploreSong(item, siblingSongs)
            is AlbumItem -> onOpenExploreAlbum(item.id)
            is PlaylistItem -> onOpenExplorePlaylist(item.playlistId ?: item.id)
            is ArtistItem -> onOpenExploreArtist(item.id)
            is BrowseLink -> onOpenExploreBrowseLink(item)
            else -> Unit
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = feedListState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMore, uiState.selectedCategory, uiState.homeFeed.moreVideos.size, uiState.selectedKioskItems.size) {
        if (!shouldLoadMore) return@LaunchedEffect
        if (isAllSelected) {
            onLoadMoreHome()
        } else {
            onLoadMoreSelectedKiosk()
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Clean YouTube-style Home Top Bar (Search opens dedicated SearchScreen!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .height(56.dp)
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandWordmark()
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "IN",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            CompactEngineDot(status = engineStatus, onRetry = onRetryEngine)
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = {
                    val pasted = clipboard.getText()?.text.orEmpty()
                    val url = FormatUtils.extractFirstUrl(pasted)
                    if (url != null) {
                        onPasteAndDownloadUrl(url)
                    } else {
                        onOpenSearch()
                    }
                },
                modifier = Modifier.testTag("header_paste_link_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = stringResource(R.string.cd_paste_link),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("header_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.cd_theme_toggle),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            if (onOpenSettings != null) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("header_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Official YouTube Kiosk Category Chips Strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(OriginalYouTubeCategories) { category ->
                val isSelected = uiState.selectedCategory == category
                val bg = if (isSelected) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }
                val fg = if (isSelected) {
                    MaterialTheme.colorScheme.background
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectCategory(category) }
                        .testTag("category_chip_${category.lowercase()}"),
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )

        // Feed Body: Original YouTube Shelves ("All") OR Full Kiosk Feed (e.g., Full Music Videos!)
        LazyColumn(
            state = feedListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding() + 18.dp
            )
        ) {
            if (!isAllSelected) {
                // Full vertical feed for the selected original YouTube kiosk (e.g. full Music videos!)
                if (uiState.isLoadingKiosk && uiState.selectedKioskItems.isEmpty()) {
                    items(3) { VideoSkeletonCard() }
                } else if (!uiState.kioskError.isNullOrBlank() && uiState.selectedKioskItems.isEmpty()) {
                    item(key = "kiosk_error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = uiState.kioskError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onSelectCategory(uiState.selectedCategory) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                } else {
                    item(key = "kiosk_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.selectedCategory == "Music") {
                                        "Music Videos"
                                    } else {
                                        uiState.selectedCategory
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "YouTube official feed · ${uiState.selectedKioskItems.size} videos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (uiState.selectedKioskItems.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        onPlayVideo(
                                            uiState.selectedKioskItems.first(),
                                            uiState.selectedKioskItems
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("kiosk_play_all_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Play all", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    items(
                        items = uiState.selectedKioskItems,
                        key = { "kiosk_${uiState.selectedCategory}_${it.id}" }
                    ) { item ->
                        VideoResultCard(
                            item = item,
                            onPlay = { onPlayVideo(item, uiState.selectedKioskItems) },
                            onMoreClick = { activeActionItem = item },
                            onChannelClick = if (!item.uploaderUrl.isNullOrBlank()) {
                                { onChannelClick(item) }
                            } else null
                        )
                    }
                    if (uiState.isLoadingMoreKiosk) {
                        item(key = "kiosk_loading_more") {
                            FeedLoadingFooter("Loading more ${uiState.selectedCategory.lowercase()} videos...")
                        }
                    }
                }
            } else if (uiState.isLoadingHomeFeed && uiState.homeFeed.isEmpty && uiState.exploreSections.isEmpty()) {
                items(3) { VideoSkeletonCard() }
            } else if (!uiState.homeFeed.isEmpty || uiState.exploreSections.isNotEmpty() || uiState.exploreChartsSections.isNotEmpty()) {
                val combinedTrendingQueue = (uiState.homeFeed.topVideos + uiState.homeFeed.moreVideos)
                    .distinctBy { it.id }

                // 1) Official YouTube Trending top videos (clean edge-to-edge YouTube style)
                items(items = uiState.homeFeed.topVideos.take(4), key = { "top_${it.id}" }) { item ->
                    VideoResultCard(
                        item = item,
                        onPlay = { onPlayVideo(item, combinedTrendingQueue) },
                        onMoreClick = { activeActionItem = item },
                        onChannelClick = if (!item.uploaderUrl.isNullOrBlank()) {
                            { onChannelClick(item) }
                        } else null
                    )
                }

                // 2) Real InnerTubeX India Original Home Shelves (Quick Picks, Featured, Artists, Albums, Playlists)
                if (uiState.exploreSections.isNotEmpty()) {
                    itemsIndexed(
                        items = uiState.exploreSections.take(5),
                        key = { idx, s -> "explore_in_${idx}_${s.title.orEmpty()}" }
                    ) { _, section ->
                        MusicSectionBlock(
                            section = section,
                            subtitleLabel = "India • Original",
                            onItemClick = handleExploreItemClick,
                            onSongMore = { activeExploreSong = it },
                            onOpenBrowseLink = onOpenExploreBrowseLink,
                            onPlayAllSongs = { songs ->
                                songs.firstOrNull()?.let { onPlayExploreSong(it, songs) }
                            }
                        )
                    }
                } else if (uiState.isLoadingExplore) {
                    item(key = "explore_loading") {
                        FeedLoadingFooter("Loading India Explore shelves...")
                    }
                }

                // 3) Real InnerTubeX India Top Charts (Top Songs, Music Videos, Top Artists)
                if (uiState.exploreChartsSections.isNotEmpty()) {
                    itemsIndexed(
                        items = uiState.exploreChartsSections.take(3),
                        key = { idx, s -> "charts_in_${idx}_${s.title.orEmpty()}" }
                    ) { _, section ->
                        val isSongChart = section.items.isNotEmpty() && section.items.all { it is SongItem }
                        MusicSectionBlock(
                            section = section,
                            subtitleLabel = "Top Charts • India",
                            showRankNumbers = isSongChart,
                            onItemClick = handleExploreItemClick,
                            onSongMore = { activeExploreSong = it },
                            onOpenBrowseLink = onOpenExploreBrowseLink,
                            onPlayAllSongs = { songs ->
                                songs.firstOrNull()?.let { onPlayExploreSong(it, songs) }
                            }
                        )
                    }
                }

                // Remaining top videos after India shelves
                if (uiState.homeFeed.topVideos.size > 4) {
                    items(items = uiState.homeFeed.topVideos.drop(4), key = { "top_rest_${it.id}" }) { item ->
                        VideoResultCard(
                            item = item,
                            onPlay = { onPlayVideo(item, combinedTrendingQueue) },
                            onMoreClick = { activeActionItem = item },
                            onChannelClick = if (!item.uploaderUrl.isNullOrBlank()) {
                                { onChannelClick(item) }
                            } else null
                        )
                    }
                }

                // 4) Official YouTube Music Shelf (with "See all" -> full vertical Music videos feed!)
                if (uiState.homeFeed.musicShelf.isNotEmpty()) {
                    item(key = "music_shelf") {
                        OriginalKioskShelf(
                            title = "Music Videos",
                            icon = Icons.Rounded.MusicNote,
                            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                            items = uiState.homeFeed.musicShelf,
                            isLoadingMore = uiState.isLoadingMoreMusic,
                            onLoadMore = onLoadMoreMusic,
                            onPlay = { track -> onPlayVideo(track, uiState.homeFeed.musicShelf) },
                            onChannelClick = onChannelClick,
                            onMoreClick = { activeActionItem = it },
                            onSeeAll = { onSelectCategory("Music") }
                        )
                    }
                }

                // 3) Official YouTube Gaming Shelf
                if (uiState.homeFeed.gamingShelf.isNotEmpty()) {
                    item(key = "gaming_shelf") {
                        OriginalKioskShelf(
                            title = "Gaming",
                            icon = Icons.Rounded.SportsEsports,
                            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                            items = uiState.homeFeed.gamingShelf,
                            isLoadingMore = uiState.isLoadingMoreGaming,
                            onLoadMore = onLoadMoreGaming,
                            onPlay = { item -> onPlayVideo(item, uiState.homeFeed.gamingShelf) },
                            onChannelClick = onChannelClick,
                            onMoreClick = { activeActionItem = it },
                            onSeeAll = { onSelectCategory("Gaming") }
                        )
                    }
                }

                // 4) Official YouTube Movies & Trailers Shelf
                if (uiState.homeFeed.moviesShelf.isNotEmpty()) {
                    item(key = "movies_shelf") {
                        OriginalKioskShelf(
                            title = "Movies & Trailers",
                            icon = Icons.Rounded.Movie,
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            items = uiState.homeFeed.moviesShelf,
                            isLoadingMore = uiState.isLoadingMoreMovies,
                            onLoadMore = onLoadMoreMovies,
                            onPlay = { item -> onPlayVideo(item, uiState.homeFeed.moviesShelf) },
                            onChannelClick = onChannelClick,
                            onMoreClick = { activeActionItem = it },
                            onSeeAll = { onSelectCategory("Movies") }
                        )
                    }
                }

                // 5) Official YouTube Podcasts Shelf
                if (uiState.homeFeed.podcastsShelf.isNotEmpty()) {
                    item(key = "podcasts_shelf") {
                        OriginalKioskShelf(
                            title = "Podcasts",
                            icon = Icons.Rounded.Podcasts,
                            iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            iconTint = MaterialTheme.colorScheme.onSurface,
                            items = uiState.homeFeed.podcastsShelf,
                            isLoadingMore = uiState.isLoadingMorePodcasts,
                            onLoadMore = onLoadMorePodcasts,
                            onPlay = { item -> onPlayVideo(item, uiState.homeFeed.podcastsShelf) },
                            onChannelClick = onChannelClick,
                            onMoreClick = { activeActionItem = it },
                            onSeeAll = { onSelectCategory("Podcasts") }
                        )
                    }
                }

                // 6) Official YouTube Live Shelf
                if (uiState.homeFeed.liveShelf.isNotEmpty()) {
                    item(key = "live_shelf") {
                        OriginalKioskShelf(
                            title = "Live Now",
                            icon = Icons.Rounded.LiveTv,
                            iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                            iconTint = MaterialTheme.colorScheme.onErrorContainer,
                            items = uiState.homeFeed.liveShelf,
                            isLoadingMore = uiState.isLoadingMoreLive,
                            onLoadMore = onLoadMoreLive,
                            onPlay = { item -> onPlayVideo(item, uiState.homeFeed.liveShelf) },
                            onChannelClick = onChannelClick,
                            onMoreClick = { activeActionItem = it },
                            onSeeAll = { onSelectCategory("Live") }
                        )
                    }
                }

                // 7) Remaining Trending feed (infinite scroll)
                if (uiState.homeFeed.moreVideos.isNotEmpty()) {
                    item(key = "more_header") {
                        Text(
                            text = "More Trending",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    items(items = uiState.homeFeed.moreVideos, key = { "more_${it.id}" }) { item ->
                        VideoResultCard(
                            item = item,
                            onPlay = { onPlayVideo(item, combinedTrendingQueue) },
                            onMoreClick = { activeActionItem = item },
                            onChannelClick = if (!item.uploaderUrl.isNullOrBlank()) {
                                { onChannelClick(item) }
                            } else null
                        )
                    }
                }

                if (uiState.isLoadingMoreHome) {
                    item(key = "home_loading_more") {
                        FeedLoadingFooter("Loading more trending videos...")
                    }
                }
            } else if (recentHistory.isNotEmpty()) {
                val historyMetaQueue = recentHistory.map { hist ->
                    StreamMetadata(
                        id = hist.videoId,
                        sourceUrl = hist.videoUrl,
                        title = hist.title,
                        uploader = hist.uploader,
                        thumbnailUrl = hist.thumbnailUrl,
                        durationSec = hist.durationSec,
                        viewCount = hist.viewCount,
                        description = hist.description
                    )
                }
                item {
                    Text(
                        text = "Continue watching",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
                items(items = recentHistory, key = { it.videoUrl }) { hist ->
                    val meta = StreamMetadata(
                        id = hist.videoId,
                        sourceUrl = hist.videoUrl,
                        title = hist.title,
                        uploader = hist.uploader,
                        thumbnailUrl = hist.thumbnailUrl,
                        durationSec = hist.durationSec,
                        viewCount = hist.viewCount,
                        description = hist.description
                    )
                    val resumeFraction = if (hist.durationSec > 0L && hist.lastPositionMs > 0L) {
                        (hist.lastPositionMs.toFloat() / (hist.durationSec * 1000f)).coerceIn(0f, 1f)
                    } else 0f
                    VideoResultCard(
                        item = meta,
                        resumeFraction = resumeFraction,
                        subtitleOverride = "${hist.uploader} · ${FormatUtils.formatRelativeTime(hist.watchedAt)}",
                        onPlay = { onPlayHistory(hist, historyMetaQueue) },
                        onMoreClick = { activeActionItem = meta }
                    )
                }
            } else {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_vault),
                            contentDescription = stringResource(R.string.cd_empty_illustration),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(168.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = uiState.homeFeed.error ?: "Unable to load YouTube shelves",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRefreshFeed,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Refresh Shelves")
                            }
                            Button(
                                onClick = onOpenSearch,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Search YouTube")
                            }
                        }
                    }
                }
            }
        }
    }

    // Shared Quick Actions Overflow Sheet (⋮)
    activeActionItem?.let { item ->
        val isBookmarked = uiState.bookmarkedUrls.contains(item.sourceUrl)
        VideoQuickActionsSheet(
            item = item,
            isBookmarked = isBookmarked,
            onDismiss = { activeActionItem = null },
            onPlay = {
                activeActionItem = null
                val queue = if (!isAllSelected && uiState.selectedKioskItems.isNotEmpty()) {
                    uiState.selectedKioskItems
                } else {
                    (uiState.homeFeed.topVideos + uiState.homeFeed.moreVideos).ifEmpty { listOf(item) }
                }
                onPlayVideo(item, queue)
            },
            onOpenChannel = if (!item.uploaderUrl.isNullOrBlank()) {
                {
                    activeActionItem = null
                    onChannelClick(item)
                }
            } else null,
            onDownloadVideo = {
                activeActionItem = null
                onOpenDownloadSheet(item)
            },
            onDownloadAudio = {
                activeActionItem = null
                onQuickAudioDownload(item)
            },
            onToggleBookmark = {
                activeActionItem = null
                onToggleBookmark(item)
            },
            onShare = {
                activeActionItem = null
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.sourceUrl}")
                }
                context.startActivity(Intent.createChooser(intent, "Share link"))
            }
        )
    }

    // Actions Sheet for songs tapped from InnerTubeX India Explore shelves
    activeExploreSong?.let { song ->
        val albumId = song.album?.id?.takeIf { it.isNotBlank() }
        val artistId = song.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }
        MusicSongActionsSheet(
            song = song,
            onDismiss = { activeExploreSong = null },
            onPlay = {
                activeExploreSong = null
                onPlayExploreSong(song, listOf(song))
            },
            onStartRadio = {
                activeExploreSong = null
                onStartExploreRadio(song)
            },
            onOpenLyrics = {
                activeExploreSong = null
                onOpenExploreLyrics(song)
            },
            onOpenAlbum = albumId?.let { id ->
                {
                    activeExploreSong = null
                    onOpenExploreAlbum(id)
                }
            },
            onOpenArtist = artistId?.let { id ->
                {
                    activeExploreSong = null
                    onOpenExploreArtist(id)
                }
            },
            onDownloadMp3 = {
                activeExploreSong = null
                onQuickAudioDownload(song.toStreamMetadata())
            },
            onDownloadMp4 = {
                activeExploreSong = null
                onOpenDownloadSheet(song.toStreamMetadata())
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoQuickActionsSheet(
    item: StreamMetadata,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onOpenChannel: (() -> Unit)? = null,
    onDownloadVideo: () -> Unit,
    onDownloadAudio: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = stringResource(R.string.cd_video_thumbnail),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = stringResource(R.string.cd_video_thumbnail),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.uploader,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            QuickActionRow(icon = Icons.Rounded.PlayArrow, label = "Play video", onClick = onPlay)
            if (onOpenChannel != null) {
                QuickActionRow(
                    icon = Icons.Rounded.PlayArrow,
                    label = "View channel: ${item.uploader}",
                    onClick = onOpenChannel
                )
            }
            QuickActionRow(
                icon = Icons.Rounded.Download,
                label = "Download video (MP4)",
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onDownloadVideo
            )
            QuickActionRow(
                icon = Icons.Rounded.MusicNote,
                label = "Extract audio (MP3)",
                iconTint = MaterialTheme.colorScheme.tertiary,
                onClick = onDownloadAudio
            )
            QuickActionRow(
                icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                label = if (isBookmarked) "Remove from Library" else "Save to Library",
                onClick = onToggleBookmark
            )
            QuickActionRow(icon = Icons.Rounded.Share, label = "Share link", onClick = onShare)
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: ImageVector,
    label: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FeedLoadingFooter(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OriginalKioskShelf(
    title: String,
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    items: List<StreamMetadata>,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    onPlay: (StreamMetadata) -> Unit,
    onChannelClick: (StreamMetadata) -> Unit,
    onMoreClick: (StreamMetadata) -> Unit,
    onSeeAll: () -> Unit
) {
    val rowState = rememberLazyListState()
    val shouldLoadMoreShelf by remember {
        derivedStateOf {
            val info = rowState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMoreShelf, items.size) {
        if (shouldLoadMoreShelf) onLoadMore()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSeeAll)
                    .testTag("shelf_see_all_${title.lowercase().replace(" ", "_")}"),
                color = Color.Transparent
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items = items, key = { "${title}_${it.id}" }) { track ->
                Column(
                    modifier = Modifier
                        .width(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPlay(track) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        if (!track.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = track.thumbnailUrl,
                                contentDescription = stringResource(R.string.cd_video_thumbnail),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_audio_disc),
                                contentDescription = stringResource(R.string.cd_audio_art),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        val dur = track.durationLabel ?: FormatUtils.formatDuration(track.durationSec)
                        if (dur.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                                color = if (track.isLive) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.80f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = dur,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        val avatarClick = if (!track.uploaderUrl.isNullOrBlank()) {
                            Modifier
                                .clip(CircleShape)
                                .clickable { onChannelClick(track) }
                        } else Modifier
                        ChannelAvatar(
                            name = track.uploader,
                            avatarUrl = track.uploaderAvatarUrl,
                            size = 26.dp,
                            modifier = Modifier
                                .padding(top = 2.dp, end = 6.dp)
                                .then(avatarClick)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.uploader,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onMoreClick(track) },
                            modifier = Modifier.testTag("shelf_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (isLoadingMore) {
                item(key = "${title}_loading_more") {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(118.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }
}
