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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.toHdArtworkUrl
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem

enum class HomeShelfType {
    QUICK_PICKS,
    DAILY_DISCOVER,
    MIX_CARDS,
    SQUARE_CARDS
}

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
    val prefixes = listOf(
        "Similar to " to "SIMILAR TO",
        "Because you listened to " to "BECAUSE YOU LISTENED TO",
        "More like " to "MORE LIKE",
        "Inspired by " to "INSPIRED BY",
        "From " to "FROM"
    )
    for ((prefix, strap) in prefixes) {
        if (trimmed.startsWith(prefix, ignoreCase = true) && trimmed.length > prefix.length) {
            val subject = trimmed.substring(prefix.length).trim()
            val avatar = if (strap == "SIMILAR TO" || strap == "MORE LIKE") {
                items.filterIsInstance<ArtistItem>().firstOrNull()?.thumbnail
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
    val songs = section.items.filterIsInstance<SongItem>()
    val allSongs = songs.isNotEmpty() && songs.size == section.items.size

    return when {
        title.contains("daily discover") ||
            title.contains("forgotten favorites") ||
            title.contains("spotlight") -> HomeShelfType.DAILY_DISCOVER

        (title.contains("mixed for you") ||
            title.contains("my mix") ||
            title.contains("mixes") ||
            title.contains("similar to") ||
            title.contains("based on") ||
            title.contains("because you") ||
            title.contains("made for you")) && songs.size >= 3 -> HomeShelfType.MIX_CARDS

        allSongs && songs.size >= 4 && (
            title.contains("quick") ||
                title.contains("start radio") ||
                title.contains("speed") ||
                title.contains("trending") ||
                title.contains("songs") ||
                songs.size >= 6
            ) -> HomeShelfType.QUICK_PICKS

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
    val allLinks = section.items.isNotEmpty() && section.items.all { it is BrowseLink }
    val shelfType = remember(section.title, section.items) { classifyHomeShelf(section) }
    val header = remember(section.title, section.items) {
        parseShelfHeader(section.title.orEmpty(), section.items)
    }

    val headerAction: (() -> Unit)? = when {
        section.more != null && onOpenBrowseLink != null -> {
            val link = section.more!!
            { onOpenBrowseLink(link) }
        }
        allSongs && onPlayAllSongs != null -> {
            { onPlayAllSongs(songs) }
        }
        else -> null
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
                testTag = "yt_shelf_header_${header.title.lowercase().replace(" ", "_")}"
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

            shelfType == HomeShelfType.QUICK_PICKS && songs.isNotEmpty() -> {
                YtQuickPicksPager(
                    songs = songs,
                    shelfKey = header.title,
                    onSongClick = { song -> onItemClick(song, songs) },
                    onMoreClick = onSongMore
                )
            }

            shelfType == HomeShelfType.DAILY_DISCOVER -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = section.items,
                        key = { idx, item -> "discover_${header.title}_${idx}_${item.id}" }
                    ) { _, item ->
                        YtDailyDiscoverCard(
                            item = item,
                            onClick = { onItemClick(item, songs) }
                        )
                    }
                }
            }

            shelfType == HomeShelfType.MIX_CARDS && songs.size >= 3 -> {
                val groups = remember(songs) { songs.chunked(3).filter { it.isNotEmpty() } }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = groups,
                        key = { idx, grp -> "mix_${header.title}_${idx}_${grp.first().id}" }
                    ) { idx, group ->
                        YtMixCard(
                            title = if (groups.size > 1) "${header.title} ${idx + 1}" else header.title,
                            subtitle = header.strapline?.lowercase()
                                ?.replaceFirstChar { it.uppercase() }
                                ?: "YouTube Music",
                            coverUrl = group.firstOrNull()?.thumbnail,
                            songs = group,
                            onPlayMix = {
                                group.firstOrNull()?.let { first -> onItemClick(first, group) }
                            },
                            onSongClick = { song -> onItemClick(song, group) },
                            onMoreClick = onSongMore
                        )
                    }
                }
            }

            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = section.items,
                        key = { idx, item -> "sq_${header.title}_${idx}_${item.id}" }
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
            AsyncImage(
                model = artistAvatarUrl.toHdArtworkUrl(targetSize = 256),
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
                    text = strapline.uppercase(),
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

/** 4-song vertical columns inside a horizontal LazyRow (next column peeks on the right). */
@Composable
private fun YtQuickPicksPager(
    songs: List<SongItem>,
    shelfKey: String,
    onSongClick: (SongItem) -> Unit,
    onMoreClick: (SongItem) -> Unit
) {
    val columns = remember(songs) { songs.chunked(4) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(
            items = columns,
            key = { colIndex, colSongs -> "qp_${shelfKey}_${colIndex}_${colSongs.firstOrNull()?.id.orEmpty()}" }
        ) { _, columnSongs ->
            Column(
                modifier = Modifier.width(310.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                columnSongs.forEach { song ->
                    YtCompactSongRow(
                        song = song,
                        onClick = { onSongClick(song) },
                        onMoreClick = { onMoreClick(song) }
                    )
                }
            }
        }
    }
}

@Composable
private fun YtCompactSongRow(
    song: SongItem,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = nowPlaying.matches(id = song.id)
    val artistText = remember(song.artists) {
        song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .padding(start = if (isActive) 6.dp else 0.dp, top = 4.dp, bottom = 4.dp)
            .testTag("yt_song_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            MusicArtwork(
                url = song.thumbnail,
                contentDescription = song.title,
                maskShape = RoundedCornerShape(8.dp),
                targetSize = 192,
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
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isActive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (song.explicit) {
                    Icon(
                        imageVector = Icons.Rounded.Explicit,
                        contentDescription = "Explicit",
                        tint = if (isActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(13.dp)
                            .padding(end = 3.dp)
                    )
                }
                Text(
                    text = artistText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("yt_song_more_${song.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.cd_more_options),
                tint = if (isActive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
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
    val subtitle = when (item) {
        is SongItem -> item.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
        is AlbumItem -> item.subtitleText()
        is PlaylistItem -> item.subtitleText()
        is ArtistItem -> item.subtitleText()
        else -> ""
    }

    Box(
        modifier = Modifier
            .size(312.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .testTag("yt_discover_card_${item.id}")
    ) {
        MusicArtwork(
            url = item.thumbnail,
            contentDescription = item.title,
            maskShape = RoundedCornerShape(18.dp),
            targetSize = 720,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.72f),
                        0.36f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.74f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.54f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
                .size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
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
}

@Composable
private fun YtMixCard(
    title: String,
    subtitle: String,
    coverUrl: String?,
    songs: List<SongItem>,
    onPlayMix: () -> Unit,
    onSongClick: (SongItem) -> Unit,
    onMoreClick: (SongItem) -> Unit
) {
    Column(
        modifier = Modifier
            .width(305.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            MusicArtwork(
                url = coverUrl,
                contentDescription = title,
                maskShape = RoundedCornerShape(12.dp),
                targetSize = 512,
                modifier = Modifier.size(160.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable(onClick = onPlayMix)
                    .testTag("yt_mix_play_${title.lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play $title",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            songs.forEach { song ->
                YtCompactSongRow(
                    song = song,
                    onClick = { onSongClick(song) },
                    onMoreClick = { onMoreClick(song) }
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
    val subtitle = when (item) {
        is SongItem -> item.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
        is AlbumItem -> item.subtitleText()
        is PlaylistItem -> item.subtitleText()
        is ArtistItem -> item.subtitleText()
        else -> ""
    }

    Column(
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("yt_square_card_${item.id}"),
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Box(
            modifier = Modifier.size(150.dp),
            contentAlignment = Alignment.Center
        ) {
            MusicArtwork(
                url = item.thumbnail,
                contentDescription = item.title,
                isCircular = isArtist,
                maskShape = if (isArtist) CircleShape else RoundedCornerShape(10.dp),
                fallbackIcon = when (item) {
                    is AlbumItem -> Icons.Rounded.Album
                    is ArtistItem -> Icons.Rounded.Person
                    is PlaylistItem -> Icons.Rounded.QueueMusic
                    else -> Icons.Rounded.MusicNote
                },
                targetSize = 512,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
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
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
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
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (isArtist) TextAlign.Center else TextAlign.Start
            )
        }
    }
}
