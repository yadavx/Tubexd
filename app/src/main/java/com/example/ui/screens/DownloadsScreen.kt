package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.FormatType
import com.example.data.model.LocalMediaFile
import com.example.ui.DownloadFilter
import com.example.ui.components.EmptyVaultCard
import com.example.util.FormatUtils
import java.io.File
import java.util.Locale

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
    embedded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddUrlDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<DeleteTarget?>(null) }

    val activeItems = remember(downloads, filter) {
        downloads.filter { item ->
            val isActive = item.status == DownloadStatus.QUEUED.name ||
                item.status == DownloadStatus.DOWNLOADING.name ||
                item.status == DownloadStatus.PROCESSING.name
            if (!isActive) return@filter false
            when (filter) {
                DownloadFilter.ALL, DownloadFilter.ACTIVE -> true
                DownloadFilter.VIDEOS -> item.formatType == FormatType.VIDEO_MP4.name
                DownloadFilter.AUDIO -> item.formatType == "AUDIO_MP3" || item.formatType == FormatType.AUDIO_M4A.name
            }
        }
    }

    val failedItems = remember(downloads, filter) {
        if (filter == DownloadFilter.ACTIVE) return@remember emptyList()
        downloads.filter { item ->
            val isFailed = item.status == DownloadStatus.FAILED.name ||
                item.status == DownloadStatus.CANCELLED.name
            if (!isFailed) return@filter false
            when (filter) {
                DownloadFilter.ALL -> true
                DownloadFilter.VIDEOS -> item.formatType == FormatType.VIDEO_MP4.name
                DownloadFilter.AUDIO -> item.formatType == "AUDIO_MP3" || item.formatType == FormatType.AUDIO_M4A.name
                DownloadFilter.ACTIVE -> false
            }
        }
    }

    // Merge completed DB records + actual files found on disk in MyYTApp (deduplicated by path)
    val allCompletedEntries = remember(downloads, diskFiles) {
        val dbCompleted = downloads
            .filter { it.status == DownloadStatus.COMPLETED.name }
            .map { SavedMediaEntry.Tracked(it) }
        val trackedPaths = dbCompleted.mapNotNull { it.filePath.takeIf(String::isNotBlank) }.toSet()
        val untrackedDisk = diskFiles
            .filter { it.absolutePath !in trackedPaths }
            .map { SavedMediaEntry.OnDisk(it) }
        (dbCompleted + untrackedDisk).sortedByDescending { it.savedAtMs }
    }

    val visibleCompleted = remember(allCompletedEntries, filter) {
        if (filter == DownloadFilter.ACTIVE) return@remember emptyList()
        allCompletedEntries.filter { entry ->
            when (filter) {
                DownloadFilter.ALL -> true
                DownloadFilter.VIDEOS -> !entry.isAudio
                DownloadFilter.AUDIO -> entry.isAudio
                DownloadFilter.ACTIVE -> false
            }
        }
    }

    val totalSavedBytes = remember(allCompletedEntries) { allCompletedEntries.sumOf { it.sizeBytes } }
    val videoCount = remember(allCompletedEntries) { allCompletedEntries.count { !it.isAudio } }
    val audioCount = remember(allCompletedEntries) { allCompletedEntries.count { it.isAudio } }
    val totalActiveCount = remember(downloads) {
        downloads.count {
            it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PROCESSING.name
        }
    }
    val averageActiveProgress = remember(downloads) {
        val active = downloads.filter {
            it.status == DownloadStatus.QUEUED.name ||
                it.status == DownloadStatus.DOWNLOADING.name ||
                it.status == DownloadStatus.PROCESSING.name
        }
        if (active.isEmpty()) 0f else (active.map { it.progressPercent }.average().toFloat() / 100f).coerceIn(0f, 1f)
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
                top = if (embedded) 4.dp else 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row with Refresh Folder + New URL button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (!embedded) {
                            Text(
                                text = "Downloads",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = displayDownloadPath,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onRefreshDirectory,
                        modifier = Modifier.testTag("refresh_myytapp_button")
                    ) {
                        if (isScanningDirectory) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Rescan MyYTApp directory",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = { showAddUrlDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("downloads_add_url_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add URL", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Expressive Storage & Live Transfer Summary Hero Card
            item {
                DownloadsOverviewCard(
                    totalSavedBytes = totalSavedBytes,
                    videoCount = videoCount,
                    audioCount = audioCount,
                    activeCount = totalActiveCount,
                    averageActiveProgress = averageActiveProgress,
                    displayDownloadPath = displayDownloadPath
                )
            }

            // Segmented filter chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DownloadFilter.entries) { entry ->
                        val chipLabel = when (entry) {
                            DownloadFilter.ACTIVE -> if (totalActiveCount > 0) "Active ($totalActiveCount)" else "Active"
                            DownloadFilter.VIDEOS -> if (videoCount > 0) "Videos ($videoCount)" else "Videos"
                            DownloadFilter.AUDIO -> if (audioCount > 0) "Audio ($audioCount)" else "Audio"
                            DownloadFilter.ALL -> "All"
                        }
                        FilterChip(
                            selected = filter == entry,
                            onClick = { onSelectFilter(entry) },
                            label = { Text(chipLabel, style = MaterialTheme.typography.labelLarge) },
                            shape = RoundedCornerShape(50),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("download_filter_${entry.name.lowercase()}")
                        )
                    }
                }
            }

            // Active Downloads Section
            if (activeItems.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "Active Downloads",
                        badgeText = "${activeItems.size} live",
                        isLive = true
                    )
                }
                items(items = activeItems, key = { it.processId }) { item ->
                    ActiveDownloadCard(
                        entity = item,
                        onCancel = { onCancel(item.processId) }
                    )
                }
            }

            // Completed Media Files in MyYTApp Section
            if (visibleCompleted.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "Saved in MyYTApp",
                        badgeText = "${visibleCompleted.size} files",
                        isLive = false
                    )
                }
                items(items = visibleCompleted, key = { it.stableKey }) { entry ->
                    when (entry) {
                        is SavedMediaEntry.Tracked -> CompletedMediaCard(
                            title = entry.title,
                            subtitle = "${entry.entity.qualityLabel} · ${FormatUtils.formatBytes(entry.sizeBytes)} · ${FormatUtils.formatRelativeTime(entry.savedAtMs)}",
                            badge = when (entry.entity.formatType) {
                                FormatType.AUDIO_M4A.name -> "M4A"
                                "AUDIO_MP3" -> "MP3"
                                else -> "MP4"
                            },
                            isAudio = entry.isAudio,
                            thumbnailUrl = entry.entity.thumbnailUrl,
                            onPlay = { onPlayOffline(entry.entity) },
                            onShare = { shareMediaFile(context, entry.filePath, entry.isAudio) },
                            onDelete = { pendingDelete = DeleteTarget.TrackedDownload(entry.entity) }
                        )

                        is SavedMediaEntry.OnDisk -> CompletedMediaCard(
                            title = entry.title,
                            subtitle = "${entry.file.extension} · ${FormatUtils.formatBytes(entry.sizeBytes)} · ${FormatUtils.formatRelativeTime(entry.savedAtMs)}",
                            badge = entry.file.extension,
                            isAudio = entry.isAudio,
                            thumbnailUrl = null,
                            onPlay = { onPlayLocalFile(entry.file) },
                            onShare = { shareMediaFile(context, entry.filePath, entry.isAudio) },
                            onDelete = { pendingDelete = DeleteTarget.DiskFile(entry.file) }
                        )
                    }
                }
            }

            // Failed / Cancelled Section
            if (failedItems.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "Interrupted",
                        badgeText = "${failedItems.size}",
                        isLive = false
                    )
                }
                items(items = failedItems, key = { "err_${it.processId}" }) { item ->
                    FailedDownloadCard(
                        entity = item,
                        onRetry = { onRetry(item) },
                        onDelete = { pendingDelete = DeleteTarget.TrackedDownload(item) }
                    )
                }
            }

            // Empty state when nothing matches
            if (activeItems.isEmpty() && visibleCompleted.isEmpty() && failedItems.isEmpty()) {
                item {
                    EmptyVaultCard(
                        title = if (filter == DownloadFilter.ACTIVE) "No active transfers" else "MyYTApp folder is empty",
                        subtitle = if (filter == DownloadFilter.ACTIVE) {
                            "Start a new MP4 video or MP3 audio download to track live progress, speed, and ETA right here."
                        } else {
                            "Paste a video URL or browse Discover to save offline MP4 and MP3 media into $displayDownloadPath."
                        },
                        ctaLabel = if (filter == DownloadFilter.ACTIVE) "Paste Video URL" else "Discover Videos",
                        onCtaClick = {
                            if (filter == DownloadFilter.ACTIVE) showAddUrlDialog = true else onGoDiscover()
                        }
                    )
                }
            }
        }
    }

    if (showAddUrlDialog) {
        PasteUrlDialog(
            onDismiss = { showAddUrlDialog = false },
            onSubmit = { url ->
                showAddUrlDialog = false
                onAddUrlDownload(url)
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Delete media file?") },
            text = {
                Text(
                    "\"${target.title}\" will be permanently removed from your MyYTApp directory.",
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
}

@Composable
private fun DownloadsOverviewCard(
    totalSavedBytes: Long,
    videoCount: Int,
    audioCount: Int,
    activeCount: Int,
    averageActiveProgress: Float,
    displayDownloadPath: String
) {
    val animatedAvg by animateFloatAsState(
        targetValue = averageActiveProgress,
        label = "avgActiveProgress"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.formatBytes(totalSavedBytes),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$videoCount videos · $audioCount audio tracks",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "MyYTApp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = activeCount > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$activeCount active transfer${if (activeCount > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${(averageActiveProgress * 100f).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedAvg },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Directory: $displayDownloadPath",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    badgeText: String,
    isLive: Boolean
) {
    val pulse by rememberInfiniteTransition(label = "liveDot").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "liveAlpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(pulse)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Surface(
            color = if (isLive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isLive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveDownloadCard(
    entity: DownloadEntity,
    onCancel: () -> Unit
) {
    val isAudio = entity.formatType == "AUDIO_MP3" || entity.formatType == FormatType.AUDIO_M4A.name
    val accent = if (isAudio) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val animatedProgress by animateFloatAsState(
        targetValue = (entity.progressPercent / 100f).coerceIn(0f, 1f),
        label = "activeItemProgress"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_download_card"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MediaThumbnailBox(
                    thumbnailUrl = entity.thumbnailUrl,
                    isAudio = isAudio,
                    badge = when (entity.formatType) {
                        FormatType.AUDIO_M4A.name -> "M4A"
                        "AUDIO_MP3" -> "MP3"
                        else -> "MP4"
                    },
                    accent = accent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entity.qualityLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("cancel_download_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_cancel_download),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Real-time progress bar + crisp percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(9.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", entity.progressPercent)}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Real-time ETA / Speed / Size Telemetry Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TelemetryPill(
                    icon = Icons.Rounded.Schedule,
                    text = FormatUtils.formatEta(entity.etaSeconds),
                    tint = MaterialTheme.colorScheme.onSurface
                )
                if (entity.speedLabel.isNotBlank()) {
                    TelemetryPill(
                        icon = Icons.Rounded.Speed,
                        text = entity.speedLabel,
                        tint = accent
                    )
                }
                if (entity.totalSizeLabel.isNotBlank()) {
                    TelemetryPill(
                        icon = null,
                        text = entity.totalSizeLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entity.statusLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TelemetryPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    text: String,
    tint: Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelMedium, color = tint)
        }
    }
}

@Composable
private fun CompletedMediaCard(
    title: String,
    subtitle: String,
    badge: String,
    isAudio: Boolean,
    thumbnailUrl: String?,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = if (isAudio) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .testTag("completed_media_card"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MediaThumbnailBox(
                    thumbnailUrl = thumbnailUrl,
                    isAudio = isAudio,
                    badge = badge,
                    accent = accent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onPlay),
                    color = accent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAudio) "Play Audio" else "Play Offline",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onShare, modifier = Modifier.testTag("share_media_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.cd_share),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_download_button")) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FailedDownloadCard(
    entity: DownloadEntity,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val isAudio = entity.formatType == "AUDIO_MP3" || entity.formatType == FormatType.AUDIO_M4A.name
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MediaThumbnailBox(
                    thumbnailUrl = entity.thumbnailUrl,
                    isAudio = isAudio,
                    badge = when (entity.formatType) {
                        FormatType.AUDIO_M4A.name -> "M4A"
                        "AUDIO_MP3" -> "MP3"
                        else -> "MP4"
                    },
                    accent = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = entity.errorMessage ?: entity.statusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onRetry),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Retry Download",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaThumbnailBox(
    thumbnailUrl: String?,
    isAudio: Boolean,
    badge: String,
    accent: Color
) {
    Box(
        modifier = Modifier
            .width(96.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (isAudio && thumbnailUrl.isNullOrBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_audio_disc),
                contentDescription = stringResource(R.string.cd_audio_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = stringResource(R.string.cd_video_thumbnail),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = if (isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                contentDescription = null,
                tint = accent
            )
        }
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(5.dp),
            color = accent.copy(alpha = 0.92f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = if (isAudio && accent == MaterialTheme.colorScheme.tertiary) {
                    MaterialTheme.colorScheme.onTertiary
                } else {
                    Color.White
                },
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun PasteUrlDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var urlInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Download from URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Paste a supported video link to choose MP4 video or MP3 audio extraction.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("https://youtu.be/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        IconButton(onClick = {
                            clipboard.getText()?.text?.let { urlInput = it }
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.cd_paste_link),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("downloads_url_dialog_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(urlInput.trim()) },
                enabled = urlInput.isNotBlank(),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("downloads_url_dialog_submit")
            ) {
                Text("Fetch Info")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun shareMediaFile(context: Context, filePath: String, isAudio: Boolean) {
    if (filePath.isBlank()) return
    val file = File(filePath)
    if (!file.exists()) return
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = if (isAudio) "audio/mpeg" else "video/mp4"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share media"))
    }
}
