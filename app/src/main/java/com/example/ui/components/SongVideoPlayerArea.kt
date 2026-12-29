package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.player.MediaPlaybackFactory

enum class PlaybackMode {
    SONG,
    VIDEO
}

/**
 * Seamlessly swaps the active ExoPlayer source between audio-only (SONG) and
 * synchronized video+audio (VIDEO) while preserving current position and play state.
 */
@OptIn(UnstableApi::class)
fun switchPlaybackMode(
    exoPlayer: ExoPlayer,
    mode: PlaybackMode,
    audioUrl: String,
    videoUrl: String?,
    isMuxedVideo: Boolean = false,
    context: Context? = null
) {
    val currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
    val shouldPlay = exoPlayer.playWhenReady

    val audioDsFactory = if (context != null) {
        MediaPlaybackFactory.createCacheDataSourceFactory(context)
    } else {
        MediaPlaybackFactory.createHttpDataSourceFactory()
    }
    val videoDsFactory = if (context != null) {
        MediaPlaybackFactory.createCookieHttpDataSourceFactory(context)
    } else {
        MediaPlaybackFactory.createHttpDataSourceFactory()
    }

    val mediaSource = when {
        mode == PlaybackMode.VIDEO && !videoUrl.isNullOrBlank() && isMuxedVideo -> {
            ProgressiveMediaSource.Factory(videoDsFactory)
                .createMediaSource(MediaItem.fromUri(Uri.parse(videoUrl)))
        }
        mode == PlaybackMode.VIDEO && !videoUrl.isNullOrBlank() -> {
            val videoSource = ProgressiveMediaSource.Factory(videoDsFactory)
                .createMediaSource(MediaItem.fromUri(Uri.parse(videoUrl)))
            val audioSource = ProgressiveMediaSource.Factory(audioDsFactory)
                .createMediaSource(MediaItem.fromUri(Uri.parse(audioUrl)))
            MergingMediaSource(videoSource, audioSource)
        }
        else -> {
            ProgressiveMediaSource.Factory(audioDsFactory)
                .createMediaSource(MediaItem.fromUri(Uri.parse(audioUrl)))
        }
    }

    exoPlayer.setMediaSource(mediaSource, currentPos)
    exoPlayer.prepare()
    exoPlayer.playWhenReady = shouldPlay
}

/**
 * YT Music-style Song / Video pill switcher paired with a smooth Crossfade
 * between the track's album artwork and a 16:9 Media3 PlayerView.
 */
@OptIn(UnstableApi::class)
@Composable
fun SongVideoPlayerArea(
    exoPlayer: ExoPlayer,
    mode: PlaybackMode,
    isLoadingVideo: Boolean,
    showModeSwitcher: Boolean,
    onSelectMode: (PlaybackMode) -> Unit,
    containerColor: Color,
    selectedColor: Color,
    selectedContentColor: Color,
    unselectedContentColor: Color,
    modifier: Modifier = Modifier,
    artworkContent: @Composable () -> Unit
) {
    val effectiveMode = if (showModeSwitcher) mode else PlaybackMode.SONG

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showModeSwitcher) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(containerColor)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(PlaybackMode.SONG to "Song", PlaybackMode.VIDEO to "Video")
                    .forEach { (item, label) ->
                        val selected = effectiveMode == item
                        val isVideoLoading = item == PlaybackMode.VIDEO && isLoadingVideo
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) selectedColor else Color.Transparent)
                                .clickable(enabled = !isLoadingVideo || item == PlaybackMode.SONG) {
                                    if (effectiveMode != item) {
                                        onSelectMode(item)
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                                .testTag(
                                    if (item == PlaybackMode.SONG) {
                                        "playback_mode_song_button"
                                    } else {
                                        "playback_mode_video_button"
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isVideoLoading) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = if (selected) selectedContentColor else unselectedContentColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    color = if (selected) selectedContentColor else unselectedContentColor,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Crossfade(
            targetState = effectiveMode,
            animationSpec = tween(220),
            label = "song_video_mode_crossfade",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { target ->
            when (target) {
                PlaybackMode.SONG -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        artworkContent()
                    }
                }
                PlaybackMode.VIDEO -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            },
                            update = { playerView ->
                                if (playerView.player !== exoPlayer) {
                                    playerView.player = exoPlayer
                                }
                            },
                            onRelease = { playerView ->
                                playerView.player = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black)
                                .testTag("song_video_player_view")
                        )
                    }
                }
            }
        }
    }
}
