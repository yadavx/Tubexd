package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoverPalette

@Composable
internal fun ExpressiveMinimalSeekBar(
    fraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekCommit(frac)
                }
            }
            .pointerInput(Unit) {
                var lastFrac = clamped
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        lastFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeekPreview(lastFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        lastFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeekPreview(lastFrac)
                    },
                    onDragEnd = { onSeekCommit(lastFrac) },
                    onDragCancel = { onSeekCommit(lastFrac) }
                )
            }
    ) {
        val cy = size.height / 2f
        val trackHeight = 4.dp.toPx()
        val thumbRadius = 5.dp.toPx()
        val pad = thumbRadius
        val usableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
        val activeX = pad + usableWidth * clamped

        drawRoundRect(
            color = inactiveColor,
            topLeft = Offset(pad, cy - trackHeight / 2f),
            size = Size(usableWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        )
        if (clamped > 0f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(pad, cy - trackHeight / 2f),
                size = Size((activeX - pad).coerceAtLeast(trackHeight), trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
        }
        drawCircle(
            color = activeColor,
            radius = thumbRadius,
            center = Offset(activeX, cy)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleepTimerSheet(
    remainingSec: Long?,
    palette: CoverPalette,
    onSelectMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = listOf(15, 30, 45, 60)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceContainerLow,
        contentColor = palette.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Sleep Timer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.onBackground
            )
            Text(
                text = if (remainingSec != null) {
                    "Playback will pause in ${(remainingSec / 60L)}m ${(remainingSec % 60L)}s"
                } else {
                    "Automatically pause playback after a set time"
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.onBackground.copy(alpha = 0.72f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            options.forEachIndexed { idx, mins ->
                val shape = expressiveSheetRowShapeLocal(idx, options.size + if (remainingSec != null) 1 else 0)
                Surface(
                    shape = shape,
                    color = palette.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(shape)
                        .clickable {
                            onSelectMinutes(mins)
                            onDismiss()
                        }
                        .testTag("sleep_timer_${mins}m")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "$mins minutes",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = palette.onBackground
                        )
                    }
                }
            }
            if (remainingSec != null) {
                val shape = expressiveSheetRowShapeLocal(options.size, options.size + 1)
                Surface(
                    shape = shape,
                    color = palette.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(shape)
                        .clickable {
                            onSelectMinutes(null)
                            onDismiss()
                        }
                        .testTag("sleep_timer_off")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Turn off timer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

private fun expressiveSheetRowShapeLocal(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}
