package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import com.example.ui.components.AppIcons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.components.LocalNowPlayingTrackState
import com.example.ui.components.ThreeBarWaveAnimation
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.data.repository.MusicLyricsData
import com.example.data.repository.YtMusicRepository.Companion.subtitleText
import com.example.data.repository.YtMusicRepository.Companion.toStreamMetadata
import androidx.compose.ui.graphics.Shape
import com.example.ui.theme.AlbumMaskShape
import com.example.ui.theme.ArtistMaskShape
import com.example.ui.theme.PlaylistMaskShape
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils
import com.metrolist.innertubex.pages.AlbumItem
import com.metrolist.innertubex.pages.ArtistItem
import com.metrolist.innertubex.pages.BrowseLink
import com.metrolist.innertubex.pages.PlaylistItem
import com.metrolist.innertubex.pages.Section
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.YTItem

@Composable
fun MusicArtwork(
    url: String?,
    contentDescription: String,
    isCircular: Boolean = false,
    maskShape: Shape? = null,
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    targetSize: Int = 720,
    modifier: Modifier = Modifier
) {
    val shape = maskShape ?: if (isCircular) ArtistMaskShape else RoundedCornerShape(8.dp)
    val context = LocalContext.current
    val hdUrl = remember(url, targetSize) { url.toHdArtworkUrl(targetSize = targetSize) }
    val imageRequest = remember(hdUrl, targetSize, context) {
        if (hdUrl.isNullOrBlank()) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(hdUrl)
                .size(targetSize)
                .crossfade(false)
                .build()
        }
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * Material 3 Expressive / Pixel-style grouped list item shape:
 * large outer rounding on the first and last items, tight inner rounding between neighbors.
 */
fun musicGroupedRowShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 5.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

@Composable
fun MusicSongRow(
    song: SongItem,
    trackNumber: Int? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    grouped: Boolean = false,
    modifier: Modifier = Modifier
) {
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = nowPlaying.matches(id = song.id)
    val rowBg = when {
        isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        grouped -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> Color.Transparent
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (grouped) 14.dp else if (isActive) 6.dp else 0.dp)
            .clip(shape)
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(
                start = if (grouped) 12.dp else if (isActive) 10.dp else 14.dp,
                end = if (grouped) 4.dp else if (isActive) 2.dp else 4.dp,
                top = 8.dp,
                bottom = 8.dp
            )
            .testTag("music_song_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (trackNumber != null) {
            Box(
                modifier = Modifier.width(30.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isActive) {
                    ThreeBarWaveAnimation(
                        isPlaying = nowPlaying.isPlaying,
                        color = MaterialTheme.colorScheme.primary,
                        maxHeight = 14.dp
                    )
                } else {
                    Text(
                        text = trackNumber.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                MusicArtwork(
                    url = song.thumbnail,
                    contentDescription = stringResource(R.string.cd_audio_art),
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
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = if (isActive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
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
                            .size(14.dp)
                            .padding(end = 3.dp)
                    )
                }
                val artistText = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
                val dur = song.durationSeconds?.let { FormatUtils.formatDuration(it.toLong()) }.orEmpty()
                val sub = listOfNotNull(artistText, dur.takeIf { it.isNotBlank() }).joinToString(" • ")
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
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
        if (isActive && trackNumber == null) {
            ThreeBarWaveAnimation(
                isPlaying = nowPlaying.isPlaying,
                color = MaterialTheme.colorScheme.primary,
                maxHeight = 14.dp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("music_song_more_${song.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More song options",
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
fun MusicChartSongRow(
    song: SongItem,
    rank: Int,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    grouped: Boolean = false,
    modifier: Modifier = Modifier
) {
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = nowPlaying.matches(id = song.id)
    val rowBg = when {
        isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        grouped -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> Color.Transparent
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (grouped) 14.dp else if (isActive) 6.dp else 0.dp)
            .clip(shape)
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(
                start = if (grouped) 12.dp else if (isActive) 10.dp else 14.dp,
                end = if (grouped) 4.dp else if (isActive) 2.dp else 4.dp,
                top = 7.dp,
                bottom = 7.dp
            )
            .testTag("music_chart_song_${rank}_${song.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(26.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isActive) {
                ThreeBarWaveAnimation(
                    isPlaying = nowPlaying.isPlaying,
                    color = MaterialTheme.colorScheme.primary,
                    maxHeight = 14.dp
                )
            } else {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            MusicArtwork(
                url = song.thumbnail,
                contentDescription = stringResource(R.string.cd_audio_art),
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
                        maxHeight = 15.dp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = if (isActive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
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
                            .size(14.dp)
                            .padding(end = 3.dp)
                    )
                }
                val artistText = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }
                val dur = song.durationSeconds?.let { FormatUtils.formatDuration(it.toLong()) }.orEmpty()
                val sub = listOfNotNull(artistText, dur.takeIf { it.isNotBlank() }).joinToString(" • ")
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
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
            modifier = Modifier.testTag("music_chart_more_${song.id}")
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
fun MusicSectionBlock(
    section: Section,
    onItemClick: (YTItem, List<SongItem>) -> Unit,
    onSongMore: (SongItem) -> Unit,
    onOpenBrowseLink: ((BrowseLink) -> Unit)? = null,
    onPlayAllSongs: ((List<SongItem>) -> Unit)? = null,
    showRankNumbers: Boolean = false,
    subtitleLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val songs = remember(section.items) { section.items.filterIsInstance<SongItem>() }
    val allSongs = songs.size == section.items.size && songs.isNotEmpty()
    val allLinks = section.items.isNotEmpty() && section.items.all { it is BrowseLink }
    val isQuickPicksStyle = allSongs && !showRankNumbers && songs.size >= 4 && (
        section.title?.contains("Quick", ignoreCase = true) == true ||
            section.title?.contains("Start radio", ignoreCase = true) == true ||
            section.title?.contains("Speed", ignoreCase = true) == true ||
            section.title?.contains("Listen again", ignoreCase = true) == true ||
            section.title?.contains("Songs", ignoreCase = true) == true ||
            songs.size >= 6
        )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 6.dp)
    ) {
        if (!section.title.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (!subtitleLabel.isNullOrBlank()) {
                        Text(
                            text = subtitleLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = section.title!!,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                when {
                    allSongs && onPlayAllSongs != null -> {
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onPlayAllSongs(songs) }
                                .testTag("music_play_all_${section.title.orEmpty().lowercase().replace(" ", "_")}"),
                            color = Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "Play all",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    section.more != null && onOpenBrowseLink != null -> {
                        val moreLink = section.more!!
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenBrowseLink(moreLink) }
                                .testTag("music_more_${section.title.orEmpty().lowercase().replace(" ", "_")}"),
                            color = Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = moreLink.title.ifBlank { "More" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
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

            showRankNumbers && allSongs -> {
                val visibleSongs = songs.take(10)
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    visibleSongs.forEachIndexed { idx, song ->
                        MusicChartSongRow(
                            song = song,
                            rank = idx + 1,
                            shape = musicGroupedRowShape(idx, visibleSongs.size),
                            grouped = true,
                            onClick = { onItemClick(song, songs) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            isQuickPicksStyle -> {
                MusicQuickPicksColumnShelf(
                    songs = songs,
                    onSongClick = { song -> onItemClick(song, songs) },
                    onSongMore = onSongMore
                )
            }

            allSongs -> {
                val visibleSongs = songs.take(8)
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    visibleSongs.forEachIndexed { idx, song ->
                        MusicSongRow(
                            song = song,
                            shape = musicGroupedRowShape(idx, visibleSongs.size),
                            grouped = true,
                            onClick = { onItemClick(song, songs) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            else -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = section.items,
                        key = { idx, item -> "card_${section.title.orEmpty()}_${idx}_${item.id}" }
                    ) { _, item ->
                        MusicShelfCard(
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
fun MusicQuickPicksColumnShelf(
    songs: List<SongItem>,
    onSongClick: (SongItem) -> Unit,
    onSongMore: (SongItem) -> Unit
) {
    val columns = remember(songs) { songs.chunked(4) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(columns, key = { idx, _ -> "qp_col_$idx" }) { _, columnSongs ->
            Column(
                modifier = Modifier.width(316.dp),
                verticalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                columnSongs.forEachIndexed { idx, song ->
                    MusicSongRow(
                        song = song,
                        shape = musicGroupedRowShape(idx, columnSongs.size),
                        grouped = false,
                        onClick = { onSongClick(song) },
                        onMoreClick = { onSongMore(song) },
                        modifier = Modifier
                            .clip(musicGroupedRowShape(idx, columnSongs.size))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    )
                }
            }
        }
    }
}

@Composable
fun MusicMoodTileGrid(
    links: List<BrowseLink>,
    onLinkClick: (BrowseLink) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(links) { links.chunked(2) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { link ->
                    val stripeColor = link.color?.let { Color(it.toInt()) } ?: MaterialTheme.colorScheme.primary
                    val tileInteraction = remember { MutableInteractionSource() }
                    val tilePressed by tileInteraction.collectIsPressedAsState()
                    val tileScale by animateFloatAsState(
                        targetValue = if (tilePressed) 0.96f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "mood_tile_scale"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .graphicsLayer {
                                scaleX = tileScale
                                scaleY = tileScale
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = tileInteraction,
                                indication = null,
                                onClick = { onLinkClick(link) }
                            )
                            .testTag("music_mood_tile_${link.title.lowercase().replace(" ", "_")}"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(28.dp)
                                    .clip(CircleShape)
                                    .background(stripeColor)
                            )
                            Text(
                                text = link.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MusicShelfCard(
    item: YTItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArtist = item is ArtistItem
    val cardInteraction = remember { MutableInteractionSource() }
    val cardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (cardPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "shelf_card_scale"
    )
    val subtitle = when (item) {
        is SongItem -> item.artists.joinToString(", ") { it.name }
        is AlbumItem -> item.subtitleText()
        is PlaylistItem -> item.subtitleText()
        is ArtistItem -> item.subtitleText()
        else -> ""
    }
    Column(
        modifier = modifier
            .width(if (isArtist) 136.dp else 152.dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onClick
            )
            .padding(4.dp)
            .testTag("music_card_${item.id}"),
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start
    ) {
        val cardMaskShape = when (item) {
            is ArtistItem -> ArtistMaskShape
            is PlaylistItem -> PlaylistMaskShape
            is AlbumItem -> AlbumMaskShape
            else -> RoundedCornerShape(20.dp)
        }
        MusicArtwork(
            url = item.thumbnail,
            contentDescription = item.title,
            isCircular = isArtist,
            maskShape = cardMaskShape,
            fallbackIcon = when (item) {
                is AlbumItem -> Icons.Rounded.Album
                is ArtistItem -> Icons.Rounded.Person
                else -> Icons.Rounded.MusicNote
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (isArtist) TextAlign.Center else TextAlign.Start
        )
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (isArtist) TextAlign.Center else TextAlign.Start
            )
        }
    }
}

@Composable
fun MusicGenericRow(
    item: YTItem,
    onClick: () -> Unit,
    onSongMore: ((SongItem) -> Unit)? = null,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    grouped: Boolean = false
) {
    when (item) {
        is SongItem -> MusicSongRow(
            song = item,
            shape = shape,
            grouped = grouped,
            onClick = onClick,
            onMoreClick = { onSongMore?.invoke(item) }
        )

        is AlbumItem -> MusicEntityRow(
            title = item.title,
            subtitle = "Album • ${item.subtitleText()}",
            thumbnail = item.thumbnail,
            isArtist = false,
            fallbackIcon = Icons.Rounded.Album,
            shape = shape,
            grouped = grouped,
            onClick = onClick
        )

        is PlaylistItem -> MusicEntityRow(
            title = item.title,
            subtitle = "Playlist • ${item.subtitleText()}",
            thumbnail = item.thumbnail,
            isArtist = false,
            fallbackIcon = Icons.Rounded.QueueMusic,
            shape = shape,
            grouped = grouped,
            onClick = onClick
        )

        is ArtistItem -> MusicEntityRow(
            title = item.title,
            subtitle = item.subtitleText(),
            thumbnail = item.thumbnail,
            isArtist = true,
            fallbackIcon = Icons.Rounded.Person,
            shape = shape,
            grouped = grouped,
            onClick = onClick
        )

        else -> MusicEntityRow(
            title = item.title,
            subtitle = "",
            thumbnail = item.thumbnail,
            isArtist = false,
            fallbackIcon = Icons.Rounded.MusicNote,
            shape = shape,
            grouped = grouped,
            onClick = onClick
        )
    }
}

@Composable
private fun MusicEntityRow(
    title: String,
    subtitle: String,
    thumbnail: String?,
    isArtist: Boolean,
    fallbackIcon: ImageVector,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    grouped: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (grouped) 14.dp else 0.dp)
            .clip(shape)
            .background(if (grouped) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (grouped) 12.dp else 14.dp,
                vertical = 9.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MusicArtwork(
            url = thumbnail,
            contentDescription = title,
            isCircular = isArtist,
            fallbackIcon = fallbackIcon,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicSongActionsSheet(
    song: SongItem,
    downloadState: com.example.data.local.DownloadEntity? = null,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onStartRadio: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onOpenArtist: (() -> Unit)?,
    onDownloadM4a: () -> Unit,
    onDownloadMp4: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        val primaryGroup = buildList {
            add(
                Triple(
                    Icons.Rounded.PlayArrow,
                    "Play song",
                    onPlay
                )
            )
            add(
                Triple(
                    Icons.Rounded.QueueMusic,
                    "Start Radio queue",
                    onStartRadio
                )
            )
            add(
                Triple(
                    Icons.Rounded.Lyrics,
                    "Lyrics (Synced)",
                    onOpenLyrics
                )
            )
            if (onOpenAlbum != null) {
                add(
                    Triple(
                        Icons.Rounded.Album,
                        "Go to album: ${song.album?.name.orEmpty()}",
                        onOpenAlbum
                    )
                )
            }
            if (onOpenArtist != null) {
                add(
                    Triple(
                        Icons.Rounded.Person,
                        "Go to artist",
                        onOpenArtist
                    )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicArtwork(
                        url = song.thumbnail,
                        contentDescription = stringResource(R.string.cd_audio_art),
                        maskShape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = song.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                primaryGroup.forEachIndexed { idx, (icon, label, action) ->
                    SheetActionRow(
                        icon = icon,
                        label = label,
                        shape = expressiveQueueShape(idx, primaryGroup.size),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        onClick = action
                    )
                }
            }

            val dlStatus = downloadState?.status
            val isDlActive = dlStatus == com.example.data.model.DownloadStatus.QUEUED.name ||
                dlStatus == com.example.data.model.DownloadStatus.DOWNLOADING.name ||
                dlStatus == com.example.data.model.DownloadStatus.PROCESSING.name
            val isDlDone = dlStatus == com.example.data.model.DownloadStatus.COMPLETED.name
            val dlPct = (downloadState?.progressPercent ?: 0f).coerceIn(0f, 100f)
            val dlLabel = when {
                isDlDone -> "Downloaded"
                isDlActive && dlPct >= 1f -> {
                    val speed = downloadState?.speedLabel.orEmpty()
                    if (speed.isNotBlank()) "Downloading… ${dlPct.toInt()}% • $speed"
                    else "Downloading… ${dlPct.toInt()}%"
                }
                isDlActive -> "Downloading…"
                else -> "Download M4A song"
            }
            SheetDownloadActionRow(
                label = dlLabel,
                isActive = isDlActive,
                isDone = isDlDone,
                progressFraction = dlPct / 100f,
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                iconTint = MaterialTheme.colorScheme.onSurface,
                textColor = MaterialTheme.colorScheme.onSurface,
                onClick = onDownloadM4a
            )
        }
    }
}

@Composable
internal fun SheetDownloadActionRow(
    label: String,
    isActive: Boolean,
    isDone: Boolean,
    progressFraction: Float,
    shape: RoundedCornerShape,
    containerColor: Color,
    badgeColor: Color,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = !isActive, onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isActive -> {
                            if (progressFraction > 0.01f) {
                                CircularProgressIndicator(
                                    progress = { progressFraction.coerceIn(0f, 1f) },
                                    strokeWidth = 2.5.dp,
                                    color = iconTint,
                                    trackColor = iconTint.copy(alpha = 0.2f),
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = iconTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        isDone -> Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Downloaded",
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        else -> Icon(
                            imageVector = AppIcons.Download,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (isActive) {
                if (progressFraction > 0.01f) {
                    LinearProgressIndicator(
                        progress = { progressFraction.coerceIn(0f, 1f) },
                        color = iconTint,
                        trackColor = iconTint.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else {
                    LinearProgressIndicator(
                        color = iconTint,
                        trackColor = iconTint.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    shape: RoundedCornerShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    badgeColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun expressiveQueueShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer
        )
        else -> RoundedCornerShape(inner)
    }
}

/**
 * Clean 2-tab panel with Related merged directly inside UP NEXT: UP NEXT | LYRICS
 */
@Composable
fun YtMusicBottomTabs(
    queue: List<StreamMetadata>,
    currentIndex: Int,
    autoPlay: Boolean,
    queueSourceLabel: String,
    lyricsData: MusicLyricsData,
    isLoadingLyrics: Boolean,
    relatedQueue: List<StreamMetadata>,
    isLoadingRelated: Boolean,
    isLoadingMoreRelated: Boolean,
    hasMoreRelated: Boolean,
    relatedError: String?,
    currentPositionMs: Long,
    initialTab: Int = 0,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onAccentColor: Color = MaterialTheme.colorScheme.onPrimary,
    onSurfaceColor: Color = MaterialTheme.colorScheme.onSurface,
    mutedTextColor: Color = onSurfaceColor.copy(alpha = 0.68f),
    surfaceCardColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    activeCardColor: Color = MaterialTheme.colorScheme.primaryContainer,
    activeTextColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    draggingCardColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    dividerColor: Color = onSurfaceColor.copy(alpha = 0.12f),
    onToggleAutoPlay: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlayRelatedItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onLoadMoreRelated: () -> Unit,
    onAddToPlaylist: ((StreamMetadata) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tabs = remember {
        listOf(
            "UP NEXT" to Icons.Rounded.QueueMusic,
            "LYRICS" to Icons.Rounded.Lyrics
        )
    }
    var selectedTab by remember(initialTab) { mutableIntStateOf(if (initialTab == 1) 1 else 0) }

    Column(modifier = modifier.fillMaxSize()) {
        // Material 3 Expressive segmented pill switcher
        Surface(
            shape = CircleShape,
            color = surfaceCardColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, (title, icon) ->
                    val isSelected = selectedTab == index
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) accentColor else Color.Transparent,
                        animationSpec = tween(durationMillis = 220),
                        label = "yt_tab_pill_bg_$index"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) onAccentColor else mutedTextColor,
                        animationSpec = tween(durationMillis = 220),
                        label = "yt_tab_pill_fg_$index"
                    )
                    Surface(
                        shape = CircleShape,
                        color = pillColor,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable { selectedTab = index }
                            .testTag("ytmusic_tab_${title.lowercase().replace(' ', '_')}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = labelColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = labelColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> YtMusicUpNextTab(
                queue = queue,
                currentIndex = currentIndex,
                autoPlay = autoPlay,
                queueSourceLabel = queueSourceLabel,
                relatedQueue = relatedQueue,
                isLoadingRelated = isLoadingRelated,
                isLoadingMore = isLoadingMoreRelated,
                hasMore = hasMoreRelated,
                relatedError = relatedError,
                accentColor = accentColor,
                onAccentColor = onAccentColor,
                onSurfaceColor = onSurfaceColor,
                mutedTextColor = mutedTextColor,
                surfaceCardColor = surfaceCardColor,
                activeCardColor = activeCardColor,
                activeTextColor = activeTextColor,
                draggingCardColor = draggingCardColor,
                onToggleAutoPlay = onToggleAutoPlay,
                onPlayIndex = onPlayQueueIndex,
                onMoveItem = onMoveQueueItem,
                onRemoveItem = onRemoveQueueItem,
                onPlayRelatedItem = onPlayRelatedItem,
                onEnqueueNext = onEnqueueNext,
                onLoadMore = onLoadMoreRelated,
                onAddToPlaylist = onAddToPlaylist
            )
            else -> YtMusicLyricsTab(
                lyricsData = lyricsData,
                isLoadingLyrics = isLoadingLyrics,
                currentPositionMs = currentPositionMs,
                accentColor = accentColor,
                onSurfaceColor = onSurfaceColor,
                mutedTextColor = mutedTextColor,
                onSeekTo = onSeekTo
            )
        }
    }
}

@Composable
fun YtMusicUpNextTab(
    queue: List<StreamMetadata>,
    currentIndex: Int,
    autoPlay: Boolean,
    queueSourceLabel: String,
    relatedQueue: List<StreamMetadata>,
    isLoadingRelated: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    relatedError: String?,
    accentColor: Color,
    onAccentColor: Color,
    onSurfaceColor: Color,
    mutedTextColor: Color,
    surfaceCardColor: Color,
    activeCardColor: Color,
    activeTextColor: Color,
    draggingCardColor: Color,
    onToggleAutoPlay: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onPlayRelatedItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onLoadMore: () -> Unit,
    onAddToPlaylist: ((StreamMetadata) -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val safeIndex = currentIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    val currentSong = queue.getOrNull(safeIndex)
    var lastRequestedSize by remember(currentSong?.id) { mutableIntStateOf(-1) }
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, hasMore, isLoadingMore, isLoadingRelated, autoPlay) {
        if (!hasMore || isLoadingMore || isLoadingRelated || !autoPlay) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total to (total > 2 && lastVisible >= (total - 3).coerceAtLeast(1))
        }
            .distinctUntilChanged()
            .filter { (total, nearEnd) -> nearEnd && total != lastRequestedSize }
            .collect { (total, _) ->
                lastRequestedSize = total
                currentOnLoadMore()
            }
    }

    val previouslyPlayed = remember(queue, safeIndex) {
        if (queue.isNotEmpty() && safeIndex > 0) {
            queue.subList(0, safeIndex).mapIndexed { idx, song -> idx to song }
                .distinctBy { it.second.sourceUrl.ifBlank { it.second.id } }
        } else {
            emptyList()
        }
    }
    val upNextSongs = remember(queue, safeIndex) {
        if (queue.isNotEmpty() && safeIndex + 1 < queue.size) {
            queue.subList(safeIndex + 1, queue.size).mapIndexed { offset, song -> (safeIndex + 1 + offset) to song }
                .distinctBy { it.second.sourceUrl.ifBlank { it.second.id } }
        } else {
            emptyList()
        }
    }
    val existingKeys = remember(queue) {
        queue.mapTo(HashSet(queue.size)) { it.sourceUrl.ifBlank { it.id } }
    }
    val extraRelated = remember(relatedQueue, existingKeys) {
        relatedQueue
            .filter { it.sourceUrl.ifBlank { it.id } !in existingKeys }
            .distinctBy { it.sourceUrl.ifBlank { it.id } }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("up_next_queue_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Now playing header
        if (currentSong != null) {
            item(key = "queue_now_playing", contentType = "queue_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicArtwork(
                        url = currentSong.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_audio_art),
                        maskShape = RoundedCornerShape(12.dp),
                        targetSize = 192,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Now playing",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                        Text(
                            text = currentSong.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentSong.uploader,
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Continue playing + Endless queue switch
        item(key = "up_next_header", contentType = "queue_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 16.dp, end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Continue playing",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = onSurfaceColor
                    )
                    Text(
                        text = queueSourceLabel.ifBlank { "Radio Mix" },
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Endless queue",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurfaceColor
                    )
                    Switch(
                        checked = autoPlay,
                        onCheckedChange = { onToggleAutoPlay() },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = accentColor,
                            checkedThumbColor = onAccentColor,
                            uncheckedTrackColor = Color.Transparent,
                            uncheckedBorderColor = mutedTextColor.copy(alpha = 0.55f),
                            uncheckedThumbColor = mutedTextColor
                        ),
                        modifier = Modifier.testTag("queue_autoplay_switch")
                    )
                }
            }
        }

        // Previously played (N)
        if (previouslyPlayed.isNotEmpty()) {
            item(key = "queue_prev_header", contentType = "queue_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = mutedTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Previously played (${previouslyPlayed.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = mutedTextColor
                    )
                }
            }
            items(
                items = previouslyPlayed,
                key = { (_, song) -> "prev_${song.sourceUrl.ifBlank { song.id }}" },
                contentType = { "queue_track" }
            ) { (idx, song) ->
                val latestIdx by rememberUpdatedState(idx)
                QueueTrackRow(
                    song = song,
                    dimmed = true,
                    onSurfaceColor = onSurfaceColor,
                    mutedTextColor = mutedTextColor,
                    canMoveUp = false,
                    canMoveDown = false,
                    canRemove = queue.size > 1,
                    onClick = { onPlayIndex(latestIdx) },
                    onMoveUp = {},
                    onMoveDown = {},
                    onAddToPlaylist = onAddToPlaylist?.let { cb -> { cb(song) } },
                    onRemove = { onRemoveItem(latestIdx) },
                    testTag = "queue_prev_$idx"
                )
            }
            item(key = "queue_prev_spacer", contentType = "queue_spacer") {
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Up next section
        item(key = "queue_up_next_label", contentType = "queue_header") {
            Text(
                text = "Up next",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = onSurfaceColor,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (upNextSongs.isEmpty() && extraRelated.isEmpty() && !isLoadingRelated) {
            item(key = "up_next_empty", contentType = "queue_header") {
                Text(
                    text = "No upcoming songs queued.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            }
        }

        items(
            items = upNextSongs,
            key = { (_, song) -> "upnext_${song.sourceUrl.ifBlank { song.id }}" },
            contentType = { "queue_track" }
        ) { (realIndex, song) ->
            val latestIndex by rememberUpdatedState(realIndex)
            QueueTrackRow(
                song = song,
                dimmed = false,
                onSurfaceColor = onSurfaceColor,
                mutedTextColor = mutedTextColor,
                canMoveUp = realIndex > safeIndex + 1,
                canMoveDown = realIndex < queue.lastIndex,
                canRemove = queue.size > 1,
                onClick = { onPlayIndex(latestIndex) },
                onMoveUp = { onMoveItem(latestIndex, latestIndex - 1) },
                onMoveDown = { onMoveItem(latestIndex, latestIndex + 1) },
                onAddToPlaylist = onAddToPlaylist?.let { cb -> { cb(song) } },
                onRemove = { onRemoveItem(latestIndex) },
                testTag = "queue_item_$realIndex"
            )
        }

        // Seamless Related songs right under Up next
        if (isLoadingRelated && extraRelated.isEmpty()) {
            item(key = "up_next_related_loading", contentType = "queue_loading") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = accentColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Loading more songs...",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedTextColor
                    )
                }
            }
        } else if (extraRelated.isNotEmpty()) {
            items(
                items = extraRelated,
                key = { item -> "upnext_rel_${item.sourceUrl.ifBlank { item.id }}" },
                contentType = { "queue_track" }
            ) { item ->
                QueueTrackRow(
                    song = item,
                    dimmed = false,
                    onSurfaceColor = onSurfaceColor,
                    mutedTextColor = mutedTextColor,
                    canMoveUp = false,
                    canMoveDown = false,
                    canRemove = false,
                    onClick = { onPlayRelatedItem(item) },
                    onMoveUp = {},
                    onMoveDown = {},
                    onAddNext = { onEnqueueNext(item) },
                    onAddToPlaylist = onAddToPlaylist?.let { cb -> { cb(item) } },
                    onRemove = {},
                    testTag = "related_item_${item.id}"
                )
            }
        } else if (!relatedError.isNullOrBlank()) {
            item(key = "up_next_related_err", contentType = "queue_header") {
                Text(
                    text = relatedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp)
                )
            }
        }

        if (isLoadingMore) {
            item(key = "up_next_loading_more", contentType = "queue_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = accentColor, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun QueueTrackRow(
    song: StreamMetadata,
    dimmed: Boolean,
    onSurfaceColor: Color,
    mutedTextColor: Color,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onAddNext: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onRemove: () -> Unit,
    testTag: String
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .graphicsLayer { alpha = if (dimmed) 0.72f else 1f }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MusicArtwork(
            url = song.thumbnailUrl,
            contentDescription = stringResource(R.string.cd_audio_art),
            maskShape = RoundedCornerShape(10.dp),
            targetSize = 192,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = onSurfaceColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.uploader,
                style = MaterialTheme.typography.bodySmall,
                color = mutedTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = mutedTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Play now") },
                    onClick = {
                        menuExpanded = false
                        onClick()
                    }
                )
                if (onAddNext != null) {
                    DropdownMenuItem(
                        text = { Text("Play next") },
                        onClick = {
                            menuExpanded = false
                            onAddNext()
                        }
                    )
                }
                if (canMoveUp) {
                    DropdownMenuItem(
                        text = { Text("Move up") },
                        onClick = {
                            menuExpanded = false
                            onMoveUp()
                        }
                    )
                }
                if (canMoveDown) {
                    DropdownMenuItem(
                        text = { Text("Move down") },
                        onClick = {
                            menuExpanded = false
                            onMoveDown()
                        }
                    )
                }
                if (onAddToPlaylist != null) {
                    DropdownMenuItem(
                        text = { Text("Save to playlist") },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                }
                if (canRemove) {
                    DropdownMenuItem(
                        text = { Text("Remove from queue") },
                        onClick = {
                            menuExpanded = false
                            onRemove()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun YtMusicLyricsTab(
    lyricsData: MusicLyricsData,
    isLoadingLyrics: Boolean,
    currentPositionMs: Long,
    accentColor: Color,
    onSurfaceColor: Color,
    mutedTextColor: Color,
    onSeekTo: (Long) -> Unit,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier
) {
    when {
        isLoadingLyrics -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    strokeWidth = 2.5.dp,
                    color = accentColor,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "Loading lyrics...",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor
                )
            }
        }

        lyricsData.hasSynced -> {
            val syncedLines = lyricsData.activeSyncedLines
            val listState = rememberLazyListState()
            val activeIndex = remember(currentPositionMs, syncedLines) {
                if (syncedLines.isEmpty()) {
                    0
                } else {
                    var low = 0
                    var high = syncedLines.lastIndex
                    var ans = 0
                    while (low <= high) {
                        val mid = (low + high) ushr 1
                        if (syncedLines[mid].startMillis <= currentPositionMs) {
                            ans = mid
                            low = mid + 1
                        } else {
                            high = mid - 1
                        }
                    }
                    ans
                }
            }
            val pulseGlowAnim = remember { androidx.compose.animation.core.Animatable(0.22f) }
            LaunchedEffect(isPlaying) {
                if (isPlaying) {
                    while (true) {
                        pulseGlowAnim.animateTo(
                            targetValue = 0.42f,
                            animationSpec = tween(durationMillis = 1600, easing = LinearEasing)
                        )
                        pulseGlowAnim.animateTo(
                            targetValue = 0.22f,
                            animationSpec = tween(durationMillis = 1600, easing = LinearEasing)
                        )
                    }
                } else {
                    pulseGlowAnim.snapTo(0.16f)
                }
            }

            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0 && syncedLines.isNotEmpty()) {
                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                }
            }
            LazyColumn(
                state = listState,
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                itemsIndexed(
                    items = syncedLines,
                    key = { idx, line -> "lyr_${idx}_${line.startMillis}" },
                    contentType = { _, _ -> "lyric_line" }
                ) { index, line ->
                    val isActive = index == activeIndex
                    val isPast = index < activeIndex
                    val targetScale = if (isActive) 1.06f else 0.96f
                    val targetAlpha = when {
                        isActive -> 1f
                        isPast -> 0.44f
                        else -> 0.34f
                    }
                    val targetOffsetY = when {
                        isActive -> 0f
                        isPast -> -4f
                        else -> 4f
                    }
                    val lineScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "lyric_scale_$index"
                    )
                    val lineAlpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = tween(durationMillis = 320),
                        label = "lyric_alpha_$index"
                    )
                    val lineOffsetY by animateFloatAsState(
                        targetValue = targetOffsetY,
                        animationSpec = tween(durationMillis = 320),
                        label = "lyric_offset_$index"
                    )
                    val lineColor by animateColorAsState(
                        targetValue = if (isActive) accentColor else onSurfaceColor,
                        animationSpec = tween(durationMillis = 280),
                        label = "lyric_color_$index"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSeekTo(line.startMillis) }
                            .then(
                                if (isActive) {
                                    Modifier.drawBehind {
                                        val glow = if (isPlaying) pulseGlowAnim.value else 0.16f
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    accentColor.copy(alpha = glow * 0.55f),
                                                    accentColor.copy(alpha = glow * 0.22f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(
                                horizontal = if (isActive) 14.dp else 4.dp,
                                vertical = if (isActive) 10.dp else 4.dp
                            )
                    ) {
                        Text(
                            text = line.text.ifBlank { "♪" },
                            style = if (isActive) {
                                MaterialTheme.typography.headlineSmall.copy(
                                    shadow = Shadow(
                                        color = accentColor.copy(alpha = if (isPlaying) 0.72f else 0.35f),
                                        offset = Offset.Zero,
                                        blurRadius = 26f
                                    )
                                )
                            } else {
                                MaterialTheme.typography.titleLarge
                            },
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = lineColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = lineScale
                                    scaleY = lineScale
                                    alpha = lineAlpha
                                    translationY = lineOffsetY
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                }
                        )
                    }
                }
            }
        }

        !lyricsData.plainText.isNullOrBlank() -> {
            val lines = remember(lyricsData.plainText) {
                lyricsData.plainText.lines().map { it.trim() }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(lines) { _, lineText ->
                    Text(
                        text = lineText.ifBlank { " " },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurfaceColor.copy(alpha = 0.88f)
                    )
                }
            }
        }

        else -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = mutedTextColor,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Lyrics aren't available for this track.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedTextColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun YtMusicRelatedTab(
    relatedQueue: List<StreamMetadata>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    errorMessage: String?,
    onPlayItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()
    var lastRequestedSize by remember { mutableIntStateOf(-1) }
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, hasMore, isLoading, isLoadingMore) {
        if (!hasMore || isLoading || isLoadingMore) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total to (total > 1 && lastVisible >= (total - 3).coerceAtLeast(1))
        }
            .distinctUntilChanged()
            .filter { (total, nearEnd) -> nearEnd && total != lastRequestedSize }
            .collect { (total, _) ->
                lastRequestedSize = total
                currentOnLoadMore()
            }
    }

    when {
        isLoading && relatedQueue.isEmpty() -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
        }

        relatedQueue.isEmpty() -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = errorMessage ?: "No related tracks available.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        else -> LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("related_tracks_list"),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            item(key = "related_header", contentType = "related_header") {
                Text(
                    text = "Related tracks",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            items(
                items = relatedQueue,
                key = { "related_${it.sourceUrl.ifBlank { it.id }}" },
                contentType = { "related_track" }
            ) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayItem(item) }
                        .padding(start = 14.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicArtwork(
                        url = item.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_audio_art),
                        targetSize = 192,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val dur = item.durationLabel ?: FormatUtils.formatDuration(item.durationSec)
                        val sub = listOfNotNull(item.uploader, dur.takeIf { it.isNotBlank() }).joinToString(" · ")
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onEnqueueNext(item) },
                        modifier = Modifier.testTag("related_add_next_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Add to Up Next",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            if (isLoadingMore) {
                item(key = "related_loading_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLyricsAndQueueSheet(
    activeTitle: String,
    activeUploader: String,
    queue: List<StreamMetadata>,
    currentQueueIndex: Int,
    autoPlayNext: Boolean,
    queueSourceLabel: String,
    lyricsData: MusicLyricsData,
    isLoadingLyrics: Boolean,
    radioQueue: List<StreamMetadata>,
    isLoadingRadio: Boolean,
    isLoadingMoreRadio: Boolean,
    hasMoreRadio: Boolean,
    radioError: String?,
    currentPositionMs: Long,
    initialTab: Int = 0,
    onToggleAutoPlay: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlayRelatedItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onLoadMoreRadio: () -> Unit,
    onDismiss: () -> Unit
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
                .height(560.dp)
                .navigationBarsPadding()
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = activeUploader,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            YtMusicBottomTabs(
                queue = queue,
                currentIndex = currentQueueIndex,
                autoPlay = autoPlayNext,
                queueSourceLabel = queueSourceLabel,
                lyricsData = lyricsData,
                isLoadingLyrics = isLoadingLyrics,
                relatedQueue = radioQueue,
                isLoadingRelated = isLoadingRadio,
                isLoadingMoreRelated = isLoadingMoreRadio,
                hasMoreRelated = hasMoreRadio,
                relatedError = radioError,
                currentPositionMs = currentPositionMs,
                initialTab = initialTab,
                accentColor = MaterialTheme.colorScheme.primary,
                onAccentColor = MaterialTheme.colorScheme.onPrimary,
                onSurfaceColor = MaterialTheme.colorScheme.onSurface,
                mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                surfaceCardColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                activeCardColor = MaterialTheme.colorScheme.primaryContainer,
                activeTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                draggingCardColor = MaterialTheme.colorScheme.secondaryContainer,
                dividerColor = MaterialTheme.colorScheme.outlineVariant,
                onToggleAutoPlay = onToggleAutoPlay,
                onPlayQueueIndex = onPlayQueueIndex,
                onMoveQueueItem = onMoveQueueItem,
                onRemoveQueueItem = onRemoveQueueItem,
                onSeekTo = onSeekTo,
                onPlayRelatedItem = onPlayRelatedItem,
                onEnqueueNext = onEnqueueNext,
                onLoadMoreRelated = onLoadMoreRadio,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

