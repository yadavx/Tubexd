package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.ui.theme.CoverPalette
import com.example.util.FormatUtils

private data class SongDetailItem(
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null
)

/**
 * Clean, text-only Song Details sheet with zero icon clutter:
 * displays artwork header, grouped key-value metadata, expandable description,
 * and clickable artist text rows.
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
    val mutedInk = onBgColor.copy(alpha = 0.68f)
    var copiedLink by remember(media.sourceUrl) { mutableStateOf(false) }
    var expandDescription by remember(media.id) { mutableStateOf(false) }

    val effectiveDurationMs = durationMs.takeIf { it > 0L } ?: (media.durationSec * 1000L)
    val durationText = FormatUtils.formatMillis(effectiveDurationMs).takeIf { effectiveDurationMs > 0L }
    val isOffline = !media.localFilePath.isNullOrBlank()
    val qualityBadge = when {
        isOffline -> "Offline • M4A"
        media.isLive -> "Live Stream"
        media.isAudioOnly -> "$audioQualityLabel • M4A"
        else -> "$audioQualityLabel • Stream"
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
            }
            if (media.uploader.isNotBlank()) {
                add(SongDetailItem("Channel / Uploader", media.uploader))
            }
            if (!media.metaText.isNullOrBlank()) {
                add(SongDetailItem("Album / Release", media.metaText))
            }
            if (media.viewCount > 0L) {
                add(SongDetailItem("Plays / Views", FormatUtils.formatViewCount(media.viewCount)))
            }
            if (!durationText.isNullOrBlank()) {
                add(SongDetailItem("Duration", durationText))
            }
            add(SongDetailItem("Audio Quality", qualityBadge))
            add(
                SongDetailItem(
                    label = "Playback Source",
                    value = when {
                        isOffline -> "Saved locally on device"
                        media.isLive -> "Live broadcast"
                        else -> "Streaming online"
                    }
                )
            )
            if (!media.fileSizeLabel.isNullOrBlank()) {
                add(SongDetailItem("File Size", media.fileSizeLabel))
            }
            if (!media.extractor.isNullOrBlank()) {
                add(
                    SongDetailItem(
                        label = "Source",
                        value = if (media.extractor.contains("newpipe", ignoreCase = true)) "AS MUSIC" else media.extractor
                    )
                )
            }
            if (media.id.isNotBlank()) {
                add(SongDetailItem("Track ID", media.id))
            }
            if (media.sourceUrl.isNotBlank()) {
                add(
                    SongDetailItem(
                        label = if (copiedLink) "Track Link • Copied" else "Track Link (Tap to copy)",
                        value = media.sourceUrl,
                        onClick = copyUrlAction
                    )
                )
            }
        }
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Song details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = onBgColor,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Clean artwork + title + artist header (no icons)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicArtwork(
                        url = media.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_audio_art),
                        maskShape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = onBgColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = media.uploader.ifBlank { "Unknown Artist" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = palette.primaryContainer
                        ) {
                            Text(
                                text = qualityBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Text-only grouped details card (zero icons)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "About this track",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = mutedInk,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        detailItems.forEachIndexed { idx, item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (item.onClick != null) {
                                            Modifier
                                                .clickable(onClick = item.onClick)
                                                .testTag("song_detail_copy_link_row")
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 18.dp, vertical = 13.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedInk
                                )
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBgColor,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx < detailItems.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = onBgColor.copy(alpha = 0.08f),
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Expandable pure-text description
            if (media.description.isNotBlank()) {
                val cleanDesc = media.description.trim()
                val isLong = cleanDesc.length > 260
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Description",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = mutedInk,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = cleanDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = onBgColor.copy(alpha = 0.88f),
                                lineHeight = 19.sp,
                                maxLines = if (isLong && !expandDescription) 6 else Int.MAX_VALUE,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isLong) {
                                TextButton(
                                    onClick = { expandDescription = !expandDescription },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .height(48.dp)
                                ) {
                                    Text(if (expandDescription) "Show less" else "Read more")
                                }
                            }
                        }
                    }
                }
            }

            // Clickable text-only Artist rows (zero icons)
            if (artistList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (artistList.size == 1) "Artist" else "Artists (${artistList.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = mutedInk,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            artistList.forEachIndexed { idx, artistName ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            onDismiss()
                                            if (onOpenArtistByName != null) {
                                                onOpenArtistByName(artistName)
                                            } else {
                                                onChannelClick?.invoke()
                                            }
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp)
                                        .testTag("song_info_artist_$idx"),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = artistName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onBgColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "View artist profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedInk
                                    )
                                }
                                if (idx < artistList.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.6.dp,
                                        color = onBgColor.copy(alpha = 0.08f),
                                        modifier = Modifier.padding(horizontal = 18.dp)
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
