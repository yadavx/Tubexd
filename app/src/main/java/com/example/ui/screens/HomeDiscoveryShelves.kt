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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.HistoryEntity
import com.example.ui.theme.toHdArtworkUrl

data class ArtistSummary(
    val artist: String,
    val songCount: Int,
    val thumbnailUrl: String
)

data class CommunityTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String
)

data class CommunityPlaylist(
    val browseId: String,
    val title: String,
    val viewsText: String,
    val thumbnailUrl: String,
    val badgeText: String = "Most loved",
    val tracks: List<CommunityTrack> = emptyList()
)

private sealed interface KeepListeningItem {
    data class Song(val data: HistoryEntity) : KeepListeningItem
    data class Artist(val data: ArtistSummary) : KeepListeningItem
}

/**
 * Interleaved horizontal shelf showing recently played songs (rounded square with play overlay)
 * and recently played artists (circular portrait with song count). Automatically hidden when empty.
 */
@Composable
fun KeepListeningShelf(
    recentHistory: List<HistoryEntity>,
    onSongClick: (HistoryEntity) -> Unit,
    onArtistClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val songs = remember(recentHistory) {
        recentHistory
            .distinctBy { it.videoId.ifBlank { it.videoUrl } }
            .take(15)
    }
    val artists = remember(recentHistory) {
        recentHistory
            .asSequence()
            .filter { it.uploader.isNotBlank() && !it.uploader.equals("YouTube Music", ignoreCase = true) }
            .groupBy { entity ->
                entity.uploader.substringBefore(",").trim().ifBlank { entity.uploader.trim() }
            }
            .map { (artistName, entries) ->
                val latest = entries.maxByOrNull { it.watchedAt } ?: entries.first()
                ArtistSummary(
                    artist = artistName,
                    songCount = entries.distinctBy { it.videoId.ifBlank { it.videoUrl } }.size,
                    thumbnailUrl = latest.thumbnailUrl.toHdArtworkUrl(targetSize = 256).orEmpty()
                )
            }
            .sortedByDescending { summary ->
                recentHistory.firstOrNull {
                    it.uploader.substringBefore(",").trim().equals(summary.artist, ignoreCase = true)
                }?.watchedAt ?: 0L
            }
            .take(10)
            .toList()
    }
    val mixedItems = remember(songs, artists) {
        buildList {
            val max = maxOf(songs.size, artists.size)
            for (i in 0 until max) {
                if (i < songs.size) add(KeepListeningItem.Song(songs[i]))
                if (i < artists.size) add(KeepListeningItem.Artist(artists[i]))
            }
        }
    }

    if (mixedItems.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Keep listening",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(
                items = mixedItems,
                key = { item ->
                    when (item) {
                        is KeepListeningItem.Song -> "keep_song_${item.data.videoId.ifBlank { item.data.videoUrl }}"
                        is KeepListeningItem.Artist -> "keep_artist_${item.data.artist}"
                    }
                }
            ) { item ->
                when (item) {
                    is KeepListeningItem.Song -> KeepListeningSongCard(
                        song = item.data,
                        onClick = { onSongClick(item.data) }
                    )
                    is KeepListeningItem.Artist -> KeepListeningArtistCard(
                        artist = item.data,
                        onClick = { onArtistClick(item.data.artist) }
                    )
                }
            }
        }
    }
}

@Composable
private fun KeepListeningSongCard(
    song: HistoryEntity,
    onClick: () -> Unit
) {
    val artUrl = remember(song.thumbnailUrl) {
        song.thumbnailUrl.toHdArtworkUrl(targetSize = 320)
    }
    Column(
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("keep_listening_song_${song.videoId}")
    ) {
        Box(
            modifier = Modifier
                .size(128.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = artUrl,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${song.title}",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.uploader.ifBlank { "Unknown artist" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun KeepListeningArtistCard(
    artist: ArtistSummary,
    onClick: () -> Unit
) {
    val countLabel = if (artist.songCount == 1) "1 song" else "${artist.songCount} songs"
    Column(
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("keep_listening_artist_${artist.artist.lowercase().replace(' ', '_')}")
    ) {
        AsyncImage(
            model = artist.thumbnailUrl.ifBlank { null },
            contentDescription = artist.artist,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(128.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = artist.artist,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * Horizontal shelf of guest-fetched community playlists with 3-track previews and Play / Radio / Save actions.
 */
@Composable
fun FromTheCommunityShelf(
    playlists: List<CommunityPlaylist>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onTrackClick: (CommunityTrack) -> Unit,
    onPlaylistPlay: (CommunityPlaylist) -> Unit,
    onPlaylistRadio: (CommunityPlaylist) -> Unit,
    onPlaylistSave: (CommunityPlaylist) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "From the community",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        when {
            isLoading && playlists.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            errorMessage != null && playlists.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("community_retry_button")
                    ) {
                        Text("Retry")
                    }
                }
            }
            playlists.isNotEmpty() -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(playlists, key = { it.browseId }) { playlist ->
                        CommunityPlaylistCard(
                            playlist = playlist,
                            onOpenPlaylist = { onOpenPlaylist(playlist.browseId) },
                            onTrackClick = onTrackClick,
                            onPlay = { onPlaylistPlay(playlist) },
                            onRadio = { onPlaylistRadio(playlist) },
                            onSave = { onPlaylistSave(playlist) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityPlaylistCard(
    playlist: CommunityPlaylist,
    onOpenPlaylist: () -> Unit,
    onTrackClick: (CommunityTrack) -> Unit,
    onPlay: () -> Unit,
    onRadio: () -> Unit,
    onSave: () -> Unit
) {
    var saved by remember(playlist.browseId) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .width(310.dp)
            .testTag("community_playlist_${playlist.browseId}"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top tinted header card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable(onClick = onOpenPlaylist)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = playlist.thumbnailUrl.toHdArtworkUrl(targetSize = 256),
                    contentDescription = playlist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = playlist.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = playlist.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = playlist.viewsText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Track preview rows (up to 3 tracks)
            if (playlist.tracks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    playlist.tracks.take(3).forEachIndexed { index, track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onTrackClick(track) }
                                .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(16.dp)
                            )
                            AsyncImage(
                                model = track.thumbnailUrl.toHdArtworkUrl(targetSize = 160),
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onTrackClick(track) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Play ${track.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Action row (Play, Radio, Bookmark)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("community_play_${playlist.browseId}"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play playlist"
                    )
                }
                FilledTonalIconButton(
                    onClick = onRadio,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("community_radio_${playlist.browseId}"),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sensors,
                        contentDescription = "Start radio"
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        saved = true
                        onSave()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("community_save_${playlist.browseId}"),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (saved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (saved) "Saved playlist" else "Save playlist"
                    )
                }
            }
        }
    }
}
