package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.YtMusicRepository.Companion.subtitleText
import com.example.ui.components.LocalNowPlayingTrackState
import com.example.ui.components.ThreeBarWaveAnimation
import com.example.ui.theme.FlatArtworkShape
import com.example.ui.theme.toHdArtworkUrl
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem

// Pre-allocated constants to eliminate per-recomposition object churn during scroll.
private val ShelfHorizontalPadding = PaddingValues(horizontal = 16.dp)
private val ColumnInnerSpacing = Arrangement.spacedBy(2.dp)
private val ColumnPagerSpacing = Arrangement.spacedBy(10.dp)
private val CardRowSpacing = Arrangement.spacedBy(12.dp)
private val ActiveArtScrim = Color.Black.copy(alpha = 0.46f)
private val DiscoverOverlayBrush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.76f),
    0.38f to Color.Transparent,
    0.72f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.76f)
)
private val ShelfHeaderPrefixes = listOf(
    "Similar to " to "SIMILAR TO",
    "Because you listened to " to "BECAUSE YOU LISTENED TO",
    "More like " to "MORE LIKE",
    "Inspired by " to "INSPIRED BY",
    "From " to "FROM"
)

enum class HomeShelfType {
    HORIZONTAL_SONG_LIST,
    DAILY_DISCOVER,
    SQUARE_CARDS
}

@Immutable
private data class ParsedShelfHeader(
    val title: String,
    val strapline: String?,
    val artistAvatarUrl: String?
)

private fun parseShelfHeader(
    rawTitle: String,
    items: List<YTItem>
): ParsedShelfHeader {
    val trimmed = rawTitle.trim()
    for ((prefix, strap) in ShelfHeaderPrefixes) {
        if (trimmed.startsWith(prefix, ignoreCase = true) && trimmed.length > prefix.length) {
            val subject = trimmed.substring(prefix.length).trim()
            val avatar = if (strap == "SIMILAR TO" || strap == "MORE LIKE") {
                items.firstOrNull { it is ArtistItem }?.thumbnail
            } else {
                null
            }
            return ParsedShelfHeader(
                title = subject,
                strapline = strap,
                artistAvatarUrl = avatar
            )
        }
    }
    return ParsedShelfHeader(
        title = trimmed,
        strapline = null,
        artistAvatarUrl = null
    )
}

fun classifyHomeShelf(section: Section): HomeShelfType {
    val title = section.title.orEmpty().lowercase()
    val hasItems = section.items.isNotEmpty()
    val allSongs = hasItems && section.items.all { it is SongItem }

    return when {
        title.contains("daily discover") ||
            title.contains("forgotten favorites") ||
            title.contains("spotlight") -> HomeShelfType.DAILY_DISCOVER

        // All song line lists (Quick picks, Song mixes, Similar to, Mixed for you, etc.)
        // slide horizontally in 4-row Material 3 Expressive grouped columns.
        allSongs -> HomeShelfType.HORIZONTAL_SONG_LIST

        else -> HomeShelfType.SQUARE_CARDS
    }
}

@Composable
fun YtMusicHomeShelfBlock(
    section: Section,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit,
    onOpenBrowseLink: ((BrowseLink) -> Unit)? = null,
    onPlayAllSongs: ((List<SongItem>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val songs = remember(section.items) { section.items.filterIsInstance<SongItem>() }
    val allSongs = songs.size == section.items.size && songs.isNotEmpty()
    val allLinks = remember(section.items) {
        section.items.isNotEmpty() && section.items.all { it is BrowseLink }
    }
    val shelfType = remember(section.title, section.items) { classifyHomeShelf(section) }
    val header = remember(section.title, section.items) {
        parseShelfHeader(section.title.orEmpty(), section.items)
    }
    val headerTag = remember(header.title) {
        "yt_shelf_header_${header.title.lowercase().replace(" ", "_")}"
    }

    val headerAction: (() -> Unit)? = remember(section.more, onOpenBrowseLink, allSongs, onPlayAllSongs, songs) {
        when {
            section.more != null && onOpenBrowseLink != null -> {
                val link = section.more!!
                { onOpenBrowseLink(link) }
            }
            allSongs && onPlayAllSongs != null -> {
                { onPlayAllSongs(songs) }
            }
            else -> null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        if (header.title.isNotBlank()) {
            YtShelfHeader(
                title = header.title,
                strapline = header.strapline,
                artistAvatarUrl = header.artistAvatarUrl,
                showArrow = headerAction != null,
                onClick = headerAction,
                testTag = headerTag
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        when {
            allLinks -> {
                val links = remember(section.items) { section.items.filterIsInstance<BrowseLink>() }
                MusicMoodTileGrid(
                    links = links,
                    onLinkClick = { link ->
                        onOpenBrowseLink?.invoke(link) ?: onItemClick(link, emptyList())
                    }
                )
            }

            shelfType == HomeShelfType.HORIZONTAL_SONG_LIST && songs.isNotEmpty() -> {
                YtHorizontalSongPager(
                    songs = songs,
                    shelfKey = header.title,
                    onSongClick = { song -> onItemClick(song, songs) },
                    onMoreClick = onSongMore
                )
            }

            shelfType == HomeShelfType.DAILY_DISCOVER -> {
                val discoverListState = rememberLazyListState()
                val snapFling = rememberSnapFlingBehavior(lazyListState = discoverListState)
                LazyRow(
                    state = discoverListState,
                    flingBehavior = snapFling,
                    contentPadding = ShelfHorizontalPadding,
                    horizontalArrangement = CardRowSpacing
                ) {
                    itemsIndexed(
                        items = section.items,
                        key = { idx, item -> "discover_${header.title}_${idx}_${item.id}" },
                        contentType = { _, _ -> "discover_card" }
                    ) { _, item ->
                        YtDailyDiscoverCard(
                            item = item,
                            onClick = { onItemClick(item, songs) }
                        )
                    }
                }
            }

            else -> {
                LazyRow(
                    contentPadding = ShelfHorizontalPadding,
                    horizontalArrangement = CardRowSpacing
                ) {
                    itemsIndexed(
                        items = section.items,
                        key = { idx, item -> "sq_${header.title}_${idx}_${item.id}" },
                        contentType = { _, item -> if (item is ArtistItem) "artist_card" else "square_card" }
                    ) { _, item ->
                        YtSquareItemCard(
                            item = item,
                            onClick = { onItemClick(item, songs) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YtShelfHeader(
    title: String,
    strapline: String?,
    artistAvatarUrl: String?,
    showArrow: Boolean,
    onClick: (() -> Unit)?,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!artistAvatarUrl.isNullOrBlank()) {
            val hdAvatar = remember(artistAvatarUrl) { artistAvatarUrl.toHdArtworkUrl(targetSize = 256) }
            AsyncImage(
                model = hdAvatar,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            if (!strapline.isNullOrBlank()) {
                Text(
                    text = strapline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_see_all),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * Horizontal snap-sliding 4-song columns styled with Material 3 Expressive start/end rounding.
 * Adapts column width so the next column peeks cleanly on phones, foldables, and tablets.
 */
@Composable
private fun YtHorizontalSongPager(
    songs: List<SongItem>,
    shelfKey: String,
    onSongClick: (SongItem) -> Unit,
    onMoreClick: (SongItem) -> Unit
) {
    val columns = remember(songs) { songs.chunked(4) }
    val pagerListState = rememberLazyListState()
    val snapFling = rememberSnapFlingBehavior(lazyListState = pagerListState)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columnWidth = if (columns.size == 1) {
            (maxWidth - 32.dp).coerceAtLeast(240.dp)
        } else {
            (maxWidth - 48.dp).coerceIn(264.dp, 368.dp)
        }

        LazyRow(
            state = pagerListState,
            flingBehavior = snapFling,
            contentPadding = ShelfHorizontalPadding,
            horizontalArrangement = ColumnPagerSpacing
        ) {
            itemsIndexed(
                items = columns,
                key = { colIndex, colSongs ->
                    "sl_${shelfKey}_${colIndex}_${colSongs.firstOrNull()?.id.orEmpty()}"
                },
                contentType = { _, colSongs -> colSongs.size }
            ) { _, columnSongs ->
                val count = columnSongs.size
                Column(
                    modifier = Modifier.width(columnWidth),
                    verticalArrangement = ColumnInnerSpacing
                ) {
                    columnSongs.forEachIndexed { idx, song ->
                        val rowShape = remember(idx, count) { musicGroupedRowShape(idx, count) }
                        YtExpressiveSongRow(
                            song = song,
                            shape = rowShape,
                            onClick = { onSongClick(song) },
                            onMoreClick = { onMoreClick(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YtExpressiveSongRow(
    song: SongItem,
    shape: Shape,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = nowPlaying.matches(id = song.id)
    val artistText = remember(song.artists) {
        song.artists.joinToString(", ") { it.name }.trim()
    }
    val rowBg = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val titleColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp)
            .testTag("yt_song_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(52.dp),
            contentAlignment = Alignment.Center
        ) {
            MusicArtwork(
                url = song.thumbnail,
                contentDescription = song.title,
                maskShape = FlatArtworkShape,
                targetSize = 192,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(FlatArtworkShape)
                        .background(ActiveArtScrim),
                    contentAlignment = Alignment.Center
                ) {
                    ThreeBarWaveAnimation(
                        isPlaying = nowPlaying.isPlaying,
                        color = Color.White,
                        maxHeight = 16.dp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    lineHeight = 19.sp
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (artistText.isNotBlank() || song.explicit) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (song.explicit) {
                        Icon(
                            imageVector = Icons.Rounded.Explicit,
                            contentDescription = "Explicit",
                            tint = subtitleColor,
                            modifier = Modifier
                                .size(13.dp)
                                .padding(end = 3.dp)
                        )
                    }
                    if (artistText.isNotBlank()) {
                        Text(
                            text = artistText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp
                            ),
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("yt_song_more_${song.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.cd_more_options),
                tint = subtitleColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun YtDailyDiscoverCard(
    item: YTItem,
    onClick: () -> Unit
) {
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = item is SongItem && nowPlaying.matches(id = item.id)
    val subtitle = remember(item) {
        when (item) {
            is SongItem -> item.artists.joinToString(", ") { it.name }.trim()
            is AlbumItem -> item.subtitleText()
            is PlaylistItem -> item.subtitleText()
            is ArtistItem -> item.subtitleText()
            else -> ""
        }
    }

    Box(
        modifier = Modifier
            .size(308.dp)
            .clip(FlatArtworkShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .testTag("yt_discover_card_${item.id}")
    ) {
        MusicArtwork(
            url = item.thumbnail,
            contentDescription = item.title,
            maskShape = FlatArtworkShape,
            targetSize = 720,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DiscoverOverlayBrush)
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.60f)),
            contentAlignment = Alignment.Center
        ) {
            if (isActive) {
                ThreeBarWaveAnimation(
                    isPlaying = nowPlaying.isPlaying,
                    color = Color.White,
                    maxHeight = 16.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_track),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun YtSquareItemCard(
    item: YTItem,
    onClick: () -> Unit
) {
    val isArtist = item is ArtistItem
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = item is SongItem && nowPlaying.matches(id = item.id)
    val subtitle = remember(item) {
        when (item) {
            is SongItem -> item.artists.joinToString(", ") { it.name }.trim()
            is AlbumItem -> item.subtitleText()
            is PlaylistItem -> item.subtitleText()
            is ArtistItem -> item.subtitleText()
            else -> ""
        }
    }
    val fallbackIcon = remember(item) {
        when (item) {
            is AlbumItem -> Icons.Rounded.Album
            is ArtistItem -> Icons.Rounded.Person
            is PlaylistItem -> Icons.Rounded.QueueMusic
            else -> Icons.Rounded.MusicNote
        }
    }

    Column(
        modifier = Modifier
            .width(152.dp)
            .clickable(onClick = onClick)
            .testTag("yt_square_card_${item.id}"),
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center
        ) {
            MusicArtwork(
                url = item.thumbnail,
                contentDescription = item.title,
                isCircular = isArtist,
                maskShape = if (isArtist) CircleShape else FlatArtworkShape,
                fallbackIcon = fallbackIcon,
                targetSize = 512,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(FlatArtworkShape)
                        .background(ActiveArtScrim),
                    contentAlignment = Alignment.Center
                ) {
                    ThreeBarWaveAnimation(
                        isPlaying = nowPlaying.isPlaying,
                        color = Color.White,
                        maxHeight = 22.dp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                lineHeight = 18.sp
            ),
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (isArtist) TextAlign.Center else TextAlign.Start
        )
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (isArtist) TextAlign.Center else TextAlign.Start
            )
        }
    }
}
