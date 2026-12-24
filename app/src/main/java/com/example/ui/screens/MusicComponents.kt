package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.data.repository.MusicLyricsData
import com.example.data.repository.YtMusicRepository.Companion.subtitleText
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
    fallbackIcon: ImageVector = Icons.Rounded.MusicNote,
    modifier: Modifier = Modifier
) {
    val shape = if (isCircular) CircleShape else RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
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

@Composable
fun MusicSongRow(
    song: SongItem,
    trackNumber: Int? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("music_song_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (trackNumber != null) {
            Box(
                modifier = Modifier.width(30.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = trackNumber.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            MusicArtwork(
                url = song.thumbnail,
                contentDescription = stringResource(R.string.cd_audio_art),
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (song.explicit) {
                    Icon(
                        imageVector = Icons.Rounded.Explicit,
                        contentDescription = "Explicit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("music_song_more_${song.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More song options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
            .testTag("music_chart_song_${rank}_${song.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rank.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(26.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        MusicArtwork(
            url = song.thumbnail,
            contentDescription = stringResource(R.string.cd_audio_art),
            modifier = Modifier.size(50.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (song.explicit) {
                    Icon(
                        imageVector = Icons.Rounded.Explicit,
                        contentDescription = "Explicit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                songs.take(10).forEachIndexed { idx, song ->
                    MusicChartSongRow(
                        song = song,
                        rank = idx + 1,
                        onClick = { onItemClick(song, songs) },
                        onMoreClick = { onSongMore(song) }
                    )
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
                songs.take(8).forEach { song ->
                    MusicSongRow(
                        song = song,
                        onClick = { onItemClick(song, songs) },
                        onMoreClick = { onSongMore(song) }
                    )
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
        contentPadding = PaddingValues(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(columns, key = { idx, _ -> "qp_col_$idx" }) { _, columnSongs ->
            Column(modifier = Modifier.width(324.dp)) {
                columnSongs.forEach { song ->
                    MusicSongRow(
                        song = song,
                        onClick = { onSongClick(song) },
                        onMoreClick = { onSongMore(song) }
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
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onLinkClick(link) }
                            .testTag("music_mood_tile_${link.title.lowercase().replace(" ", "_")}"),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(52.dp)
                                    .background(stripeColor)
                            )
                            Text(
                                text = link.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp)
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
    val subtitle = when (item) {
        is SongItem -> item.artists.joinToString(", ") { it.name }
        is AlbumItem -> item.subtitleText()
        is PlaylistItem -> item.subtitleText()
        is ArtistItem -> item.subtitleText()
        else -> ""
    }
    Column(
        modifier = modifier
            .width(if (isArtist) 136.dp else 150.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("music_card_${item.id}"),
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start
    ) {
        MusicArtwork(
            url = item.thumbnail,
            contentDescription = item.title,
            isCircular = isArtist,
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
    onSongMore: ((SongItem) -> Unit)? = null
) {
    when (item) {
        is SongItem -> MusicSongRow(
            song = item,
            onClick = onClick,
            onMoreClick = { onSongMore?.invoke(item) }
        )

        is AlbumItem -> MusicEntityRow(
            title = item.title,
            subtitle = "Album • ${item.subtitleText()}",
            thumbnail = item.thumbnail,
            isArtist = false,
            fallbackIcon = Icons.Rounded.Album,
            onClick = onClick
        )

        is PlaylistItem -> MusicEntityRow(
            title = item.title,
            subtitle = "Playlist • ${item.subtitleText()}",
            thumbnail = item.thumbnail,
            isArtist = false,
            fallbackIcon = Icons.Rounded.QueueMusic,
            onClick = onClick
        )

        is ArtistItem -> MusicEntityRow(
            title = item.title,
            subtitle = item.subtitleText(),
            thumbnail = item.thumbnail,
            isArtist = true,
            fallbackIcon = Icons.Rounded.Person,
            onClick = onClick
        )

        else -> MusicEntityRow(
            title = item.title,
            subtitle = "",
            thumbnail = item.thumbnail,
            isArtist = false,
            fallbackIcon = Icons.Rounded.MusicNote,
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
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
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
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onStartRadio: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onOpenArtist: (() -> Unit)?,
    onDownloadMp3: () -> Unit,
    onDownloadMp4: () -> Unit,
    onDownloadM4a: (() -> Unit)? = null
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
                .padding(bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MusicArtwork(
                    url = song.thumbnail,
                    contentDescription = stringResource(R.string.cd_audio_art),
                    modifier = Modifier.size(50.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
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
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            SheetActionRow(Icons.Rounded.PlayArrow, "Play song", onClick = onPlay)
            SheetActionRow(Icons.Rounded.QueueMusic, "Start Radio queue", MaterialTheme.colorScheme.primary, onClick = onStartRadio)
            SheetActionRow(Icons.Rounded.Lyrics, "Lyrics (Synced)", onClick = onOpenLyrics)
            if (onOpenAlbum != null) {
                SheetActionRow(Icons.Rounded.Album, "Go to album: ${song.album?.name.orEmpty()}", onClick = onOpenAlbum)
            }
            if (onOpenArtist != null) {
                SheetActionRow(Icons.Rounded.Person, "Go to artist", onClick = onOpenArtist)
            }
            if (onDownloadM4a != null) {
                SheetActionRow(Icons.Rounded.Bolt, "Download M4A (Fast)", MaterialTheme.colorScheme.tertiary, onClick = onDownloadM4a)
            }
            SheetActionRow(Icons.Rounded.MusicNote, "Download MP3 audio", MaterialTheme.colorScheme.tertiary, onClick = onDownloadMp3)
            SheetActionRow(Icons.Rounded.Download, "Download MP4 video", onClick = onDownloadMp4)
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLyricsAndQueueSheet(
    activeTitle: String,
    activeUploader: String,
    lyricsData: MusicLyricsData,
    isLoadingLyrics: Boolean,
    radioQueue: List<StreamMetadata>,
    isLoadingRadio: Boolean,
    isLoadingMoreRadio: Boolean,
    hasMoreRadio: Boolean,
    radioError: String?,
    currentPositionMs: Long,
    initialTab: Int = 0,
    onSeekTo: (Long) -> Unit,
    onPlayRadioItem: (StreamMetadata, List<StreamMetadata>) -> Unit,
    onLoadMoreRadio: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    text = activeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = activeUploader,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            SecondaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            if (lyricsData.hasSynced) "Synced Lyrics" else "Lyrics",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("sheet_tab_lyrics")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "Radio Queue (${radioQueue.size})",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("sheet_tab_radio")
                )
            }

            if (selectedTab == 0) {
                when {
                    isLoadingLyrics -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Loading lyrics...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    lyricsData.hasSynced -> {
                        val listState = rememberLazyListState()
                        val activeIndex = remember(currentPositionMs, lyricsData.syncedLines) {
                            lyricsData.syncedLines.indexOfLast { line ->
                                currentPositionMs >= line.startMillis
                            }.coerceAtLeast(0)
                        }
                        LaunchedEffect(activeIndex) {
                            if (activeIndex >= 0 && lyricsData.syncedLines.isNotEmpty()) {
                                listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                            }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(lyricsData.syncedLines) { index, line ->
                                val isActive = index == activeIndex
                                Text(
                                    text = line.text.ifBlank { "♪" },
                                    style = if (isActive) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSeekTo(line.startMillis) }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    !lyricsData.plainText.isNullOrBlank() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            item {
                                Text(
                                    text = lyricsData.plainText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.35f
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Lyrics aren't available for this track.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                val queueState = rememberLazyListState()
                val shouldLoadMore by remember {
                    derivedStateOf {
                        val info = queueState.layoutInfo
                        val total = info.totalItemsCount
                        val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                        total > 0 && lastVisible >= total - 3
                    }
                }
                LaunchedEffect(shouldLoadMore, hasMoreRadio, radioQueue.size) {
                    if (shouldLoadMore && hasMoreRadio) onLoadMoreRadio()
                }
                when {
                    isLoadingRadio && radioQueue.isEmpty() -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                    }

                    radioQueue.isEmpty() -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = radioError ?: "No related radio tracks available.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    else -> LazyColumn(
                        state = queueState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(radioQueue, key = { "radio_${it.id}" }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayRadioItem(item, radioQueue) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MusicArtwork(
                                    url = item.thumbnailUrl,
                                    contentDescription = stringResource(R.string.cd_audio_art),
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
                                    val dur = FormatUtils.formatDuration(item.durationSec)
                                    val sub = listOfNotNull(item.uploader, dur.takeIf { it.isNotBlank() }).joinToString(" • ")
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play track",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (isLoadingMoreRadio) {
                            item {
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
        }
    }
}
