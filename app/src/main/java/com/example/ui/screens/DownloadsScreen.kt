package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import com.example.ui.components.AppIcons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.FormatType
import com.example.data.model.LocalMediaFile
import com.example.ui.DownloadFilter
import com.example.ui.components.LocalNowPlayingTrackState
import com.example.ui.components.ThreeBarWaveAnimation
import com.example.ui.theme.FlatArtworkShape
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils

private sealed interface SavedMediaEntry {
    val stableKey: String
    val filePath: String
    val title: String
    val isAudio: Boolean
    val sizeBytes: Long
    val savedAtMs: Long

    data class Tracked(val entity: DownloadEntity) : SavedMediaEntry {
        override val stableKey: String = "db_${entity.processId}"
        override val filePath: String = entity.filePath.orEmpty()
        override val title: String = entity.title
        override val isAudio: Boolean =
            entity.formatType == "AUDIO_MP3" || entity.formatType == FormatType.AUDIO_M4A.name
        override val sizeBytes: Long = entity.fileSizeBytes
        override val savedAtMs: Long = entity.completedAt ?: entity.createdAt
    }

    data class OnDisk(val file: LocalMediaFile) : SavedMediaEntry {
        override val stableKey: String = "disk_${file.absolutePath}"
        override val filePath: String = file.absolutePath
        override val title: String = file.displayName
        override val isAudio: Boolean = file.isAudio
        override val sizeBytes: Long = file.sizeBytes
        override val savedAtMs: Long = file.lastModifiedMs
    }
}

private sealed interface DeleteTarget {
    val title: String
    data class TrackedDownload(val entity: DownloadEntity) : DeleteTarget {
        override val title: String = entity.title
    }
    data class DiskFile(val file: LocalMediaFile) : DeleteTarget {
        override val title: String = file.displayName
    }
}

/**
 * Slim, minimal Downloads list:
 * - Active downloads show only artwork, title, progress bar, and percentage.
 * - Completed and interrupted items render as compact flat single rows.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    diskFiles: List<LocalMediaFile>,
    isScanningDirectory: Boolean,
    filter: DownloadFilter,
    displayDownloadPath: String,
    bottomContentPadding: PaddingValues,
    onSelectFilter: (DownloadFilter) -> Unit,
    onRefreshDirectory: () -> Unit,
    onAddUrlDownload: (String) -> Unit,
    onPlayOffline: (DownloadEntity) -> Unit,
    onPlayLocalFile: (LocalMediaFile) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (DownloadEntity) -> Unit,
    onDelete: (DownloadEntity) -> Unit,
    onDeleteLocalFile: (LocalMediaFile) -> Unit,
    onGoDiscover: () -> Unit,
    onPlayAllOffline: (List<DownloadEntity>, Boolean) -> Unit = { _, _ -> },
    onCancelAll: (() -> Unit)? = null,
    embedded: Boolean = false,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<DeleteTarget?>(null) }
    var activeActionTarget by remember { mutableStateOf<DownloadEntity?>(null) }

    val activeItems = remember(downloads) {
        downloads.filter {
            it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PROCESSING.name
        }
    }

    val failedItems = remember(downloads) {
        downloads.filter {
            it.status == DownloadStatus.FAILED.name ||
                it.status == DownloadStatus.CANCELLED.name
        }
    }

    val completedEntries = remember(downloads, diskFiles) {
        val dbCompleted = downloads
            .filter { it.status == DownloadStatus.COMPLETED.name }
            .map { SavedMediaEntry.Tracked(it) }
        val trackedPaths = dbCompleted.mapNotNull { it.filePath.takeIf(String::isNotBlank) }.toSet()
        val untrackedDisk = diskFiles
            .filter { it.absolutePath !in trackedPaths }
            .map { SavedMediaEntry.OnDisk(it) }
        (dbCompleted + untrackedDisk).sortedByDescending { it.savedAtMs }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = if (embedded) 10.dp else 14.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!embedded) {
                item(key = "downloads_title") {
                    Text(
                        text = "Downloads",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            // Active Downloading Rows (grouped M3 Expressive start/end rounding + Stop All)
            if (activeItems.isNotEmpty()) {
                item(key = "hdr_active") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp, start = 4.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Downloading",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = activeItems.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (onCancelAll != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onCancelAll() }
                                    .testTag("downloads_cancel_all_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "Stop all downloads",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Stop all",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
                itemsIndexed(items = activeItems, key = { _, it -> "act_${it.processId}" }) { idx, item ->
                    SlimActiveDownloadRow(
                        entity = item,
                        shape = downloadsGroupedShape(idx, activeItems.size),
                        onCancel = { onCancel(item.processId) },
                        onLongClick = { activeActionTarget = item }
                    )
                }
            }

            // Completed Rows (grouped M3 Expressive start/end rounding + small Play All & Shuffle)
            if (completedEntries.isNotEmpty()) {
                val trackedCompleted = completedEntries
                    .filterIsInstance<SavedMediaEntry.Tracked>()
                    .map { it.entity }
                item(key = "hdr_saved") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Downloaded",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = completedEntries.size.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (trackedCompleted.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onPlayAllOffline(trackedCompleted, false) }
                                        .testTag("downloads_play_all_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.PlayArrow,
                                            contentDescription = "Play all downloads",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Play",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onPlayAllOffline(trackedCompleted, true) }
                                        .testTag("downloads_shuffle_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.Shuffle,
                                            contentDescription = "Shuffle downloads",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                itemsIndexed(items = completedEntries, key = { _, it -> it.stableKey }) { idx, entry ->
                    val shape = downloadsGroupedShape(idx, completedEntries.size)
                    when (entry) {
                        is SavedMediaEntry.Tracked -> SlimMediaRow(
                            title = entry.title,
                            subtitle = "${if (entry.isAudio) "M4A" else "MP4"} · ${FormatUtils.formatBytes(entry.sizeBytes)}",
                            thumbnailUrl = entry.entity.thumbnailUrl,
                            isAudio = entry.isAudio,
                            shape = shape,
                            mediaId = entry.entity.processId,
                            filePath = entry.entity.filePath,
                            onClick = { onPlayOffline(entry.entity) },
                            onLongClick = { pendingDelete = DeleteTarget.TrackedDownload(entry.entity) },
                            onDelete = { pendingDelete = DeleteTarget.TrackedDownload(entry.entity) }
                        )

                        is SavedMediaEntry.OnDisk -> SlimMediaRow(
                            title = entry.title,
                            subtitle = "${entry.file.extension} · ${FormatUtils.formatBytes(entry.sizeBytes)}",
                            thumbnailUrl = null,
                            isAudio = entry.isAudio,
                            shape = shape,
                            filePath = entry.file.absolutePath,
                            onClick = { onPlayLocalFile(entry.file) },
                            onLongClick = { pendingDelete = DeleteTarget.DiskFile(entry.file) },
                            onDelete = { pendingDelete = DeleteTarget.DiskFile(entry.file) }
                        )
                    }
                }
            }

            // Failed / Interrupted Rows (grouped M3 Expressive start/end rounding)
            if (failedItems.isNotEmpty()) {
                item(key = "hdr_failed") {
                    SlimSectionLabel(title = "Failed", count = failedItems.size)
                }
                itemsIndexed(items = failedItems, key = { _, it -> "err_${it.processId}" }) { idx, item ->
                    SlimFailedDownloadRow(
                        entity = item,
                        shape = downloadsGroupedShape(idx, failedItems.size),
                        onRetry = { onRetry(item) },
                        onDelete = { pendingDelete = DeleteTarget.TrackedDownload(item) }
                    )
                }
            }

            // Clean M3 Expressive empty state card
            if (activeItems.isEmpty() && completedEntries.isEmpty() && failedItems.isEmpty()) {
                item(key = "downloads_empty") {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No downloads yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Save songs for offline listening inside AS MUSIC.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onGoDiscover,
                                modifier = Modifier.testTag("empty_downloads_cta")
                            ) {
                                Text("Explore Music", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Delete download?") },
            text = {
                Text(
                    "\"${target.title}\" will be removed from this device.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (target) {
                            is DeleteTarget.TrackedDownload -> onDelete(target.entity)
                            is DeleteTarget.DiskFile -> onDeleteLocalFile(target.file)
                        }
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_file_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    activeActionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { activeActionTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Manage active download") },
            text = {
                Text(
                    "\"${target.title}\" is downloading right now. Stop this download or stop all active downloads?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancel(target.processId)
                        activeActionTarget = null
                    },
                    modifier = Modifier.testTag("hold_cancel_single_download")
                ) {
                    Text("Stop this", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onCancelAll != null && activeItems.size > 1) {
                        TextButton(
                            onClick = {
                                onCancelAll()
                                activeActionTarget = null
                            },
                            modifier = Modifier.testTag("hold_cancel_all_downloads")
                        ) {
                            Text("Stop all", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { activeActionTarget = null }) {
                        Text("Keep")
                    }
                }
            }
        )
    }
}

@Composable
private fun SlimSectionLabel(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun downloadsGroupedShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 26.dp
    val inner = 8.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlimActiveDownloadRow(
    entity: DownloadEntity,
    shape: RoundedCornerShape,
    onCancel: () -> Unit,
    onLongClick: () -> Unit
) {
    val isAudio = entity.formatType == "AUDIO_MP3" || entity.formatType == FormatType.AUDIO_M4A.name
    val percent = entity.progressPercent.coerceIn(0f, 100f)
    val animatedProgress by animateFloatAsState(
        targetValue = percent / 100f,
        label = "slimDownloadProgress"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongClick
            )
            .testTag("active_download_card"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlatThumb(
                thumbnailUrl = entity.thumbnailUrl,
                isAudio = isAudio
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${percent.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_download_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_cancel_download),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlimMediaRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    isAudio: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    mediaId: String? = null,
    filePath: String? = null
) {
    val nowPlaying = LocalNowPlayingTrackState.current
    val isActive = nowPlaying.matches(id = mediaId, filePath = filePath)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("completed_media_card"),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(FlatArtworkShape),
                contentAlignment = Alignment.Center
            ) {
                FlatThumb(
                    thumbnailUrl = thumbnailUrl,
                    localFilePath = filePath,
                    isAudio = isAudio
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
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive) {
                ThreeBarWaveAnimation(
                    isPlaying = nowPlaying.isPlaying,
                    color = MaterialTheme.colorScheme.primary,
                    maxHeight = 14.dp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_download_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SlimFailedDownloadRow(
    entity: DownloadEntity,
    shape: RoundedCornerShape,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val isAudio = entity.formatType == "AUDIO_MP3" || entity.formatType == FormatType.AUDIO_M4A.name
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlatThumb(
                thumbnailUrl = entity.thumbnailUrl,
                localFilePath = entity.filePath,
                isAudio = isAudio
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entity.errorMessage ?: "Interrupted",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_download_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Retry download",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_failed_download_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FlatThumb(
    thumbnailUrl: String?,
    localFilePath: String? = null,
    isAudio: Boolean
) {
    val companionArt = remember(localFilePath) {
        com.example.engine.DirectMediaDownloader.findCompanionArtwork(localFilePath)
    }
    val localThumbFile = remember(thumbnailUrl) {
        if (!thumbnailUrl.isNullOrBlank() && !thumbnailUrl.startsWith("http", ignoreCase = true)) {
            java.io.File(thumbnailUrl.removePrefix("file://")).takeIf { it.exists() && it.length() > 0L }
        } else {
            null
        }
    }
    val remoteUrl = remember(thumbnailUrl) {
        if (!thumbnailUrl.isNullOrBlank() && thumbnailUrl.startsWith("http", ignoreCase = true)) {
            thumbnailUrl.toHdArtworkUrl(targetSize = 256)
        } else {
            null
        }
    }
    var embeddedBytes by remember(localFilePath, companionArt, localThumbFile, remoteUrl) {
        mutableStateOf<ByteArray?>(null)
    }
    androidx.compose.runtime.LaunchedEffect(localFilePath, companionArt, localThumbFile, remoteUrl) {
        if (companionArt == null && localThumbFile == null && remoteUrl.isNullOrBlank() && !localFilePath.isNullOrBlank()) {
            embeddedBytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(localFilePath)
                        retriever.embeddedPicture
                    } finally {
                        retriever.release()
                    }
                }.getOrNull()
            }
        }
    }

    val model: Any? = companionArt ?: localThumbFile ?: embeddedBytes ?: remoteUrl

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(FlatArtworkShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.cd_video_thumbnail),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isAudio) {
            Image(
                painter = painterResource(id = R.drawable.img_audio_disc),
                contentDescription = stringResource(R.string.cd_audio_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = if (isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
