package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.StreamMetadata

sealed interface TrackDownloadBadgeState {
    data object Idle : TrackDownloadBadgeState
    data class Active(val processId: String, val progress: Float) : TrackDownloadBadgeState
    data class Completed(val entity: DownloadEntity) : TrackDownloadBadgeState
    data class Failed(val entity: DownloadEntity) : TrackDownloadBadgeState
}

class SongDownloadController(
    private val byUrl: Map<String, DownloadEntity>,
    val onDownloadDirect: (StreamMetadata) -> Unit,
    val onPlayOffline: (DownloadEntity) -> Unit,
    val onRetry: (DownloadEntity) -> Unit,
    val onCancel: (String) -> Unit
) {
    fun stateFor(sourceUrl: String): TrackDownloadBadgeState {
        val entity = byUrl[sourceUrl] ?: return TrackDownloadBadgeState.Idle
        return when (entity.status) {
            DownloadStatus.QUEUED.name,
            DownloadStatus.DOWNLOADING.name,
            DownloadStatus.PROCESSING.name -> TrackDownloadBadgeState.Active(
                processId = entity.processId,
                progress = (entity.progressPercent / 100f).coerceIn(0f, 1f)
            )
            DownloadStatus.COMPLETED.name -> TrackDownloadBadgeState.Completed(entity)
            DownloadStatus.FAILED.name,
            DownloadStatus.CANCELLED.name -> TrackDownloadBadgeState.Failed(entity)
            else -> TrackDownloadBadgeState.Idle
        }
    }
}

val LocalSongDownloadController = compositionLocalOf<SongDownloadController?> { null }

/**
 * One-tap Material 3 Expressive direct song download button showing live progress
 * and completed state without opening any confirmation sheet.
 */
@Composable
fun DirectSongDownloadButton(
    metadata: StreamMetadata,
    modifier: Modifier = Modifier,
    idleTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    completedTint: Color = MaterialTheme.colorScheme.primary
) {
    val controller = LocalSongDownloadController.current ?: return
    val state = controller.stateFor(metadata.sourceUrl)

    IconButton(
        onClick = {
            when (state) {
                is TrackDownloadBadgeState.Idle -> controller.onDownloadDirect(
                    metadata.copy(isAudioOnly = true)
                )
                is TrackDownloadBadgeState.Active -> controller.onCancel(state.processId)
                is TrackDownloadBadgeState.Completed -> controller.onPlayOffline(state.entity)
                is TrackDownloadBadgeState.Failed -> controller.onRetry(state.entity)
            }
        },
        modifier = modifier.testTag("direct_download_${metadata.id}")
    ) {
        when (state) {
            is TrackDownloadBadgeState.Idle -> Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = "Download song",
                tint = idleTint,
                modifier = Modifier.size(21.dp)
            )
            is TrackDownloadBadgeState.Active -> Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(24.dp)
            ) {
                if (state.progress > 0.02f) {
                    CircularProgressIndicator(
                        progress = { state.progress },
                        strokeWidth = 2.4.dp,
                        color = completedTint,
                        trackColor = completedTint.copy(alpha = 0.22f),
                        modifier = Modifier.size(21.dp)
                    )
                } else {
                    CircularProgressIndicator(
                        strokeWidth = 2.2.dp,
                        color = completedTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            is TrackDownloadBadgeState.Completed -> Icon(
                imageVector = Icons.Rounded.DownloadDone,
                contentDescription = "Downloaded — tap to play offline",
                tint = completedTint,
                modifier = Modifier.size(21.dp)
            )
            is TrackDownloadBadgeState.Failed -> Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Retry download",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
