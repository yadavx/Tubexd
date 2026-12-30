package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.ui.theme.CoverPalette
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils

private data class SongDetailItem(
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null
)

/**
 * Editorial "Song Info" modal sheet: left-aligned bold header, wide rounded artwork,
 * borderless 2-column label/bold-value grid, expandable description, and clickable artist links.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongDetailsSheet(
    media: StreamMetadata,
    durationMs: Long,
    audioQualityLabel: String,
    isBookmarked: Boolean,
    palette: CoverPalette,
    artistList: List<String>,
    onToggleBookmark: () -> Unit,
    onDownloadClick: () -> Unit,
    onOpenArtistByName: ((String) -> Unit)?,
    onChannelClick: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val onBgColor = palette.onBackground
    val mutedInk = onBgColor.copy(alpha = 0.62f)
    var copiedLink by remember(media.sourceUrl) { mutableStateOf(false) }
    var expandDescription by remember(media.id) { mutableStateOf(false) }

    val effectiveDurationMs = durationMs.takeIf { it > 0L } ?: (media.durationSec * 1000L)
    val durationText = FormatUtils.formatMillis(effectiveDurationMs).takeIf { effectiveDurationMs > 0L }
    val isOffline = !media.localFilePath.isNullOrBlank()
    val qualityValue = when {
        isOffline -> "Offline • M4A"
        media.isLive -> "Live Stream"
        media.isAudioOnly -> "$audioQualityLabel • M4A"
        else -> audioQualityLabel
    }

    val copyUrlAction: (() -> Unit)? = media.sourceUrl.takeIf { it.isNotBlank() }?.let { url ->
        {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Song link", url))
            copiedLink = true
        }
    }

    val detailItems = remember(media, effectiveDurationMs, audioQualityLabel, isOffline, artistList, copiedLink) {
        buildList {
            if (media.title.isNotBlank()) {
                add(SongDetailItem("Title", media.title))
            }
            if (artistList.isNotEmpty()) {
                add(SongDetailItem(if (artistList.size == 1) "Artist" else "Artists", artistList.joinToString(", ")))
            } else if (media.uploader.isNotBlank()) {
                add(SongDetailItem("Artist", media.uploader))
            }
            if (!durationText.isNullOrBlank()) {
                add(SongDetailItem("Duration", durationText))
            }
            if (media.id.isNotBlank()) {
                add(SongDetailItem("Media id", media.id))
            }
            if (media.viewCount > 0L) {
                add(SongDetailItem("Views", FormatUtils.formatViewCount(media.viewCount)))
            }
            add(SongDetailItem("Quality", qualityValue))
            add(
                SongDetailItem(
                    label = "Playback",
                    value = when {
                        isOffline -> "Local storage"
                        media.isLive -> "Live broadcast"
                        else -> "Streaming"
                    }
                )
            )
            if (!media.fileSizeLabel.isNullOrBlank()) {
                add(SongDetailItem("File size", media.fileSizeLabel))
            }
            if (!media.extractor.isNullOrBlank()) {
                add(
                    SongDetailItem(
                        label = "Source",
                        value = if (media.extractor.contains("newpipe", ignoreCase = true)) "AS MUSIC" else media.extractor
                    )
                )
            }
            if (!media.metaText.isNullOrBlank()) {
                add(SongDetailItem("Release", media.metaText))
            }
            if (media.uploader.isNotBlank() && artistList.isNotEmpty() && !artistList.joinToString(", ").equals(media.uploader, ignoreCase = true)) {
                add(SongDetailItem("Channel", media.uploader))
            }
        }
    }

    val detailRows = remember(detailItems) { detailItems.chunked(2) }
    val artworkUrl = remember(media.thumbnailUrl) {
        media.thumbnailUrl?.takeIf { it.isNotBlank() }?.toHdArtworkUrl(1080)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceContainerLow,
        contentColor = onBgColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Text(
                text = "Song Info",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = onBgColor
            )

            // Wide rounded hero artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = stringResource(R.string.cd_audio_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = stringResource(R.string.cd_audio_art),
                        tint = mutedInk,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            // Borderless 2-column editorial metadata grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                detailRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        rowItems.forEach { item ->
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBgColor,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Full-width tappable Track Link
                if (media.sourceUrl.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (copyUrlAction != null) {
                                    Modifier
                                        .clickable(onClick = copyUrlAction)
                                        .testTag("song_detail_copy_link_row")
                                } else {
                                    Modifier
                                }
                            )
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (copiedLink) "Track Link • Copied" else "Track Link (Tap to copy)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (copiedLink) palette.primary else mutedInk
                        )
                        Text(
                            text = media.sourceUrl,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = onBgColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Expandable pure-text description
            if (media.description.isNotBlank()) {
                val cleanDesc = media.description.trim()
                val isLong = cleanDesc.length > 220
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Description",
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedInk
                    )
                    Text(
                        text = cleanDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onBgColor.copy(alpha = 0.88f),
                        lineHeight = 20.sp,
                        maxLines = if (isLong && !expandDescription) 5 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isLong) {
                        TextButton(
                            onClick = { expandDescription = !expandDescription },
                            modifier = Modifier
                                .align(Alignment.Start)
                                .height(48.dp)
                        ) {
                            Text(if (expandDescription) "Show less" else "Read more")
                        }
                    }
                }
            }

            // Clean clickable artist names (text-only, zero icon clutter)
            if (artistList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (artistList.size == 1) "Artist profile" else "Artist profiles",
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedInk
                    )
                    artistList.forEachIndexed { idx, artistName ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onDismiss()
                                    if (onOpenArtistByName != null) {
                                        onOpenArtistByName(artistName)
                                    } else {
                                        onChannelClick?.invoke()
                                    }
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("song_info_artist_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = artistName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = mutedInk
                            )
                        }
                    }
                }
            }
        }
    }
}
