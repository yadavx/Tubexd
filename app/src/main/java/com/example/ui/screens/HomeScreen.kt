package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.HistoryEntity
import com.example.data.model.StreamMetadata
import com.example.data.repository.YtMusicRepository.Companion.toStreamMetadata
import com.example.ui.MusicUiState
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.PlaylistMaskShape
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem

/**
 * Music-only Home screen mapped directly to YouTube Music shelves via InnerTubeX:
 * Quick Picks, Trending, Recommended Albums, Curated Playlists, Artists, Moods, & Top Charts.
 */
@Composable
fun HomeScreen(
    musicState: MusicUiState,
    recentHistory: List<HistoryEntity>,
    bottomContentPadding: PaddingValues,
    onRefreshMusicHome: () -> Unit,
    onLoadMoreMusicHome: () -> Unit,
    onSelectChip: (String?) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onStartRadio: (SongItem) -> Unit,
    onOpenLyrics: (SongItem) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenBrowseLink: (BrowseLink) -> Unit,
    onPlayHistory: (HistoryEntity, List<StreamMetadata>) -> Unit,
    onDownloadAudio: (StreamMetadata) -> Unit,
    onOpenDownloadSheet: (StreamMetadata) -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val feedListState = rememberLazyListState()
    var activeSong by remember { mutableStateOf<SongItem?>(null) }

    val handleItemClick: (YTItem, List<SongItem>) -> Unit = { item, siblingSongs ->
        when (item) {
            is SongItem -> onPlaySong(item, siblingSongs)
            is AlbumItem -> onOpenAlbum(item.id)
            is PlaylistItem -> onOpenPlaylist(item.playlistId ?: item.id)
            is ArtistItem -> onOpenArtist(item.id)
            is BrowseLink -> onOpenBrowseLink(item)
            else -> Unit
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = feedListState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }

    val selectedChipTitle = remember(musicState.chips, musicState.selectedChipParams) {
        musicState.chips.firstOrNull { it.params == musicState.selectedChipParams }?.title
    }

    LaunchedEffect(shouldLoadMore, musicState.sections.size, musicState.hasMoreHome) {
        if (shouldLoadMore && musicState.hasMoreHome && !musicState.isLoadingMoreHome) {
            onLoadMoreMusicHome()
        }
    }

    val historyAudioQueue = remember(recentHistory) {
        recentHistory.take(12).map { hist ->
            StreamMetadata(
                id = hist.videoId,
                sourceUrl = hist.videoUrl,
                title = hist.title,
                uploader = hist.uploader,
                thumbnailUrl = hist.thumbnailUrl,
                durationSec = hist.durationSec,
                viewCount = hist.viewCount,
                description = hist.description,
                isAudioOnly = true
            )
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal Material 3 Expressive Header: Large Google Font Tubexd + tonal circular Settings button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                letterSpacing = (-1.1).sp,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag("header_app_name")
            )
            if (onOpenSettings != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("header_settings_button")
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

        // Single rounded Pixel Material 3 Search bar pill right below header
        if (onOpenSearch != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(50.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_search_bar_pill"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search music",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Search songs, albums, artists...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // YT Music Mood / Genre Filter Chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "chip_all") {
                MusicHomePillChip(
                    label = "All",
                    selected = musicState.selectedChipParams == null,
                    onClick = { onSelectChip(null) },
                    testTag = "home_chip_all"
                )
            }
            items(
                items = musicState.chips,
                key = { "chip_${it.id}_${it.params.orEmpty()}" }
            ) { chip ->
                MusicHomePillChip(
                    label = chip.title,
                    selected = musicState.selectedChipParams != null && musicState.selectedChipParams == chip.params,
                    onClick = { onSelectChip(chip.params) },
                    testTag = "home_chip_${chip.title.lowercase().replace(" ", "_")}"
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )

        LazyColumn(
            state = feedListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Listen Again strip (from real local listening history)
            if (recentHistory.isNotEmpty() && musicState.selectedChipParams == null) {
                item(key = "listen_again_shelf") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 10.dp)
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
                                items = recentHistory.take(12),
                                key = { "hist_${it.videoUrl}" }
                            ) { hist ->
                                Column(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onPlayHistory(hist, historyAudioQueue) }
                                        .testTag("listen_again_${hist.videoId}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(126.dp)
                                            .clip(PlaylistMaskShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val hdHistThumb = hist.thumbnailUrl.toHdArtworkUrl(targetSize = 544)
                                        if (!hdHistThumb.isNullOrBlank()) {
                                            AsyncImage(
                                                model = hdHistThumb,
                                                contentDescription = hist.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.56f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = hist.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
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

            if (musicState.isLoadingHome && musicState.sections.isEmpty()) {
                items(3) {
                    MusicShelfSkeletonRow()
                }
            } else if (!musicState.homeError.isNullOrBlank() && musicState.sections.isEmpty()) {
                item(key = "home_music_error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = musicState.homeError,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRefreshMusicHome,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_retry_button")
                        ) {
                            Text("Retry")
                        }
                    }
                }
            } else {
                // ALL YouTube Music Home Shelves (Quick Picks, Trending, Albums, Playlists, Artists, etc.)
                itemsIndexed(
                    items = musicState.sections,
                    key = { idx, section -> "ytm_home_${idx}_${section.title.orEmpty()}" }
                ) { _, section ->
                    MusicSectionBlock(
                        section = section,
                        subtitleLabel = selectedChipTitle ?: "YouTube Music",
                        onItemClick = handleItemClick,
                        onSongMore = { activeSong = it },
                        onOpenBrowseLink = onOpenBrowseLink,
                        onPlayAllSongs = { songs ->
                            songs.firstOrNull()?.let { onPlaySong(it, songs) }
                        }
                    )
                }

                // Append Top Charts shelves for richer YT Music home discovery when viewing All
                if (musicState.selectedChipParams == null && musicState.chartsSections.isNotEmpty()) {
                    itemsIndexed(
                        items = musicState.chartsSections.take(3),
                        key = { idx, section -> "ytm_home_chart_${idx}_${section.title.orEmpty()}" }
                    ) { _, section ->
                        val isSongChart = section.items.isNotEmpty() && section.items.all { it is SongItem }
                        MusicSectionBlock(
                            section = section,
                            subtitleLabel = "Top Charts • India",
                            showRankNumbers = isSongChart,
                            onItemClick = handleItemClick,
                            onSongMore = { activeSong = it },
                            onOpenBrowseLink = onOpenBrowseLink,
                            onPlayAllSongs = { songs ->
                                songs.firstOrNull()?.let { onPlaySong(it, songs) }
                            }
                        )
                    }
                }

                if (musicState.isLoadingMoreHome) {
                    item(key = "home_music_loading_more") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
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
                                text = "Loading more shelves...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    activeSong?.let { song ->
        val albumId = song.album?.id?.takeIf { it.isNotBlank() }
        val artistId = song.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() }
        MusicSongActionsSheet(
            song = song,
            onDismiss = { activeSong = null },
            onPlay = {
                activeSong = null
                onPlaySong(song, listOf(song))
            },
            onStartRadio = {
                activeSong = null
                onStartRadio(song)
            },
            onOpenLyrics = {
                activeSong = null
                onOpenLyrics(song)
            },
            onOpenAlbum = albumId?.let { id ->
                {
                    activeSong = null
                    onOpenAlbum(id)
                }
            },
            onOpenArtist = artistId?.let { id ->
                {
                    activeSong = null
                    onOpenArtist(id)
                }
            },
            onDownloadM4a = {
                activeSong = null
                onDownloadAudio(song.toStreamMetadata().copy(isAudioOnly = true))
            },
            onDownloadMp4 = {
                activeSong = null
                onOpenDownloadSheet(song.toStreamMetadata())
            }
        )
    }
}

@Composable
private fun MusicHomePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = CircleShape
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun MusicShelfSkeletonRow() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .width(156.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(3) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }
            }
        }
    }
}

/**
 * Shared quick actions bottom sheet used by Search and Channel overlays.
 */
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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = stringResource(R.string.cd_video_thumbnail),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
            QuickActionRow(icon = Icons.Rounded.PlayArrow, label = "Play now", onClick = onPlay)
            if (onOpenChannel != null) {
                QuickActionRow(
                    icon = Icons.Rounded.MoreVert,
                    label = "View artist: ${item.uploader}",
                    onClick = onOpenChannel
                )
            }
            QuickActionRow(
                icon = Icons.Rounded.MusicNote,
                label = "Save audio (M4A)",
                iconTint = MaterialTheme.colorScheme.tertiary,
                onClick = onDownloadAudio
            )
            QuickActionRow(
                icon = Icons.Rounded.Download,
                label = "Save video (MP4)",
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onDownloadVideo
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
