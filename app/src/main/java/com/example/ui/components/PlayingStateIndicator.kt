package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ambient state describing which track is currently loaded and whether it is actively playing.
 * Read via [LocalNowPlayingTrackState] in every song row across Home, Search, Charts,
 * Albums, Playlists, Downloads, Liked, History, and Local Device lists.
 */
@Immutable
data class NowPlayingTrackState(
    val mediaId: String? = null,
    val localFilePath: String? = null,
    val isPlaying: Boolean = false
) {
    fun matches(id: String? = null, filePath: String? = null): Boolean {
        if (!id.isNullOrBlank() && !mediaId.isNullOrBlank() && mediaId == id) return true
        if (!filePath.isNullOrBlank() && !localFilePath.isNullOrBlank() && localFilePath == filePath) return true
        return false
    }
}

val LocalNowPlayingTrackState = compositionLocalOf { NowPlayingTrackState() }

/**
 * Compact 3-bar audio wave animation. Animates smoothly while [isPlaying] is true and rests
 * neatly at staggered heights when paused to avoid idle animation overhead.
 */
@Composable
fun ThreeBarWaveAnimation(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    barWidth: Dp = 3.dp,
    maxHeight: Dp = 16.dp
) {
    val bar1: Float
    val bar2: Float
    val bar3: Float

    if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "three_bar_wave")
        val a1 by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_bar_1"
        )
        val a2 by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 390, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_bar_2"
        )
        val a3 by transition.animateFloat(
            initialValue = 0.40f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 540, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_bar_3"
        )
        bar1 = a1
        bar2 = a2
        bar3 = a3
    } else {
        bar1 = 0.42f
        bar2 = 0.72f
        bar3 = 0.34f
    }

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .width(barWidth)
                .fillMaxHeight(bar1)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .fillMaxHeight(bar2)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .fillMaxHeight(bar3)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}
