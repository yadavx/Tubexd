package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import com.example.player.PlayerPlaybackState
import com.example.ui.components.DirectSongDownloadButton
import com.example.ui.components.PlaybackMode
import com.example.ui.components.SongVideoPlayerArea
import com.example.ui.theme.CoverPalette
import com.example.util.FormatUtils

/**
 * Clean Now Playing layout with centered header, rounded square cover art,
 * joined Download + Favorite pill, thick rounded linear seek bar,
 * large circular Prev/Next with wide Play/Pause pill, and 7-item segmented utility dock.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MinimalM3NowPlayingContent(
    media: StreamMetadata,
    exoPlayer: ExoPlayer,
    hdArtworkUrl: String?,
    playbackState: PlayerPlaybackState,
    isResolvingStream: Boolean,
    isBookmarked: Boolean,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    palette: CoverPalette,
    sleepTimerRemainingSec: Long?,
    playbackMode: PlaybackMode = PlaybackMode.SONG,
    isLoadingVideoMode: Boolean = false,
    onSelectPlaybackMode: (PlaybackMode) -> Unit = {},
    onMinimize: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenArtist: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = palette.background
    val inkColor = palette.onBackground
    val mutedInk = inkColor.copy(alpha = 0.65f)
    val tonalSurface = inkColor.copy(alpha = 0.08f)
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.97f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "now_playing_art_scale"
    )

    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 24.dp else 32.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "now_playing_play_corner"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Centered header ("Now Playing" + song title), tap to minimize
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onMinimize)
                .padding(top = 10.dp, bottom = 10.dp)
                .testTag("minimal_player_header"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Now Playing",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = inkColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = media.title,
                style = MaterialTheme.typography.bodyMedium,
                color = mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Large rounded-square artwork with Song / Video switcher support
        SongVideoPlayerArea(
            exoPlayer = exoPlayer,
            mode = playbackMode,
            isLoadingVideo = isLoadingVideoMode,
            showModeSwitcher = media.localFilePath.isNullOrBlank(),
            onSelectMode = onSelectPlaybackMode,
            containerColor = tonalSurface,
            selectedColor = inkColor,
            selectedContentColor = bgColor,
            unselectedContentColor = inkColor,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val artSize = minOf(maxWidth, maxHeight - 8.dp).coerceAtLeast(180.dp)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tonalSurface,
                    modifier = Modifier
                        .size(artSize)
                        .scale(artScale)
                        .testTag("minimal_player_artwork")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = hdArtworkUrl ?: media.thumbnailUrl,
                            contentDescription = media.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isResolvingStream || playbackState.isBuffering) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.28f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Title + Artist on left; Joined Download + Heart pill on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .basicMarquee(iterations = Int.MAX_VALUE)
                        .testTag("minimal_player_title")
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = media.uploader.ifBlank { "Unknown Artist" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .basicMarquee(iterations = Int.MAX_VALUE)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenArtist)
                        .testTag("minimal_player_artist")
                )
            }

            // Joined 2-segment dark action pill: Download | Favorite
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val downloadShape = RoundedCornerShape(
                    topStart = 24.dp,
                    bottomStart = 24.dp,
                    topEnd = 6.dp,
                    bottomEnd = 6.dp
                )
                val favoriteShape = RoundedCornerShape(
                    topStart = 6.dp,
                    bottomStart = 6.dp,
                    topEnd = 24.dp,
                    bottomEnd = 24.dp
                )

                Surface(
                    shape = downloadShape,
                    color = inkColor,
                    modifier = Modifier
                        .size(width = 50.dp, height = 48.dp)
                        .testTag("minimal_player_download_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (media.localFilePath.isNullOrBlank()) {
                            DirectSongDownloadButton(
                                metadata = media.copy(isAudioOnly = true),
                                idleTint = bgColor,
                                completedTint = bgColor
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = onDownloadClick),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Offline file",
                                    tint = bgColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                val favContainerColor by animateColorAsState(
                    targetValue = if (isBookmarked) palette.primary else inkColor,
                    animationSpec = tween(200),
                    label = "np_fav_bg"
                )
                val favIconTint by animateColorAsState(
                    targetValue = if (isBookmarked) palette.onPrimary else bgColor,
                    animationSpec = tween(200),
                    label = "np_fav_tint"
                )
                Surface(
                    onClick = onToggleBookmark,
                    shape = favoriteShape,
                    color = favContainerColor,
                    modifier = Modifier
                        .size(width = 50.dp, height = 48.dp)
                        .testTag("minimal_player_favorite_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isBookmarked) "Remove from liked" else "Add to liked",
                            tint = favIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Thick rounded linear progress bar (no floating thumb knob)
        var isDragging by remember { mutableStateOf(false) }
        var dragFraction by remember { mutableFloatStateOf(0f) }
        val actualFraction = (playbackState.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        val displayFraction = if (isDragging) dragFraction else actualFraction
        val displayPosMs = if (isDragging) (dragFraction * durationMs).toLong() else playbackState.currentPositionMs

        ThickLinearSeekBar(
            fraction = displayFraction,
            activeColor = inkColor,
            trackColor = inkColor.copy(alpha = 0.12f),
            onDragStart = { frac ->
                isDragging = true
                dragFraction = frac
            },
            onDragChange = { frac ->
                dragFraction = frac
            },
            onDragEnd = { frac ->
                isDragging = false
                onSeekTo((frac * durationMs).toLong())
            },
            onTapSeek = { frac ->
                onSeekTo((frac * durationMs).toLong())
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("minimal_player_seek_bar")
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = FormatUtils.formatMillis(displayPosMs),
                style = MaterialTheme.typography.labelLarge,
                color = inkColor.copy(alpha = 0.85f)
            )
            Text(
                text = FormatUtils.formatMillis(durationMs),
                style = MaterialTheme.typography.labelLarge,
                color = inkColor.copy(alpha = 0.85f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Primary transport row: Circle Previous | Wide Rounded Play/Pause Pill | Circle Next
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onPlayPrevious,
                shape = CircleShape,
                color = tonalSurface,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("minimal_player_prev_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = inkColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Surface(
                onClick = onTogglePlayPause,
                shape = RoundedCornerShape(playCorner),
                color = inkColor,
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp)
                    .testTag("minimal_player_play_pause_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isResolvingStream) {
                        CircularProgressIndicator(
                            color = bgColor,
                            strokeWidth = 2.8.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = bgColor,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (playbackState.isPlaying) "Pause" else "Play",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = bgColor,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                onClick = onPlayNext,
                shape = CircleShape,
                color = tonalSurface,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("minimal_player_next_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = inkColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Bottom 7-item segmented utility dock matching screenshot
        val hasSleepTimer = sleepTimerRemainingSec != null && sleepTimerRemainingSec > 0L
        val isRepeatActive = repeatMode != RepeatMode.OFF

        val dockStartShape = RoundedCornerShape(
            topStart = 24.dp,
            bottomStart = 24.dp,
            topEnd = 6.dp,
            bottomEnd = 6.dp
        )
        val dockMidShape = RoundedCornerShape(6.dp)
        val dockEndShape = RoundedCornerShape(
            topStart = 6.dp,
            bottomStart = 6.dp,
            topEnd = 24.dp,
            bottomEnd = 24.dp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SegmentedUtilitySegment(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = "Open queue",
                shape = dockStartShape,
                active = false,
                inkColor = inkColor,
                bgColor = bgColor,
                onClick = onOpenQueue,
                testTag = "minimal_player_queue_button",
                modifier = Modifier.weight(1f)
            )
            SegmentedUtilitySegment(
                icon = Icons.Rounded.Timer,
                contentDescription = if (hasSleepTimer) "Sleep timer active" else "Sleep timer",
                shape = dockMidShape,
                active = hasSleepTimer,
                inkColor = inkColor,
                bgColor = bgColor,
                onClick = onOpenSleepTimer,
                testTag = "minimal_player_sleep_button",
                modifier = Modifier.weight(1f)
            )
            SegmentedUtilitySegment(
                icon = Icons.Rounded.GraphicEq,
                contentDescription = "Open equalizer",
                shape = dockMidShape,
                active = false,
                inkColor = inkColor,
                bgColor = bgColor,
                onClick = onOpenEqualizer,
                testTag = "minimal_player_eq_button",
                modifier = Modifier.weight(1f)
            )
            SegmentedUtilitySegment(
                icon = Icons.Outlined.ChatBubbleOutline,
                contentDescription = "Open lyrics",
                shape = dockMidShape,
                active = false,
                inkColor = inkColor,
                bgColor = bgColor,
                onClick = onOpenLyrics,
                testTag = "minimal_player_lyrics_button",
                modifier = Modifier.weight(1f)
            )
            SegmentedUtilitySegment(
                icon = Icons.Rounded.Shuffle,
                contentDescription = if (isShuffleEnabled) "Shuffle on" else "Shuffle off",
                shape = dockMidShape,
                active = isShuffleEnabled,
                inkColor = inkColor,
                bgColor = bgColor,
                onClick = onToggleShuffle,
                testTag = "minimal_player_shuffle_button",
                modifier = Modifier.weight(1f)
            )
            SegmentedUtilitySegment(
                icon = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = when (repeatMode) {
                    RepeatMode.OFF -> "Repeat off"
                    RepeatMode.ALL -> "Repeat all"
                    RepeatMode.ONE -> "Repeat one"
                },
                shape = dockEndShape,
                active = isRepeatActive,
                inkColor = inkColor,
                bgColor = bgColor,
                onClick = onCycleRepeatMode,
                testTag = "minimal_player_repeat_button",
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(3.dp))

            // Narrow vertical dark pill for More options (keeps >=48dp touch height)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .width(24.dp)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(inkColor)
                    .clickable(onClick = onOpenMore)
                    .testTag("minimal_player_more_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = bgColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SegmentedUtilitySegment(
    icon: ImageVector,
    contentDescription: String,
    shape: Shape,
    active: Boolean,
    inkColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (active) inkColor else Color.Transparent,
        animationSpec = tween(180),
        label = "seg_util_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) bgColor else inkColor,
        animationSpec = tween(180),
        label = "seg_util_fg"
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = if (active) null else BorderStroke(1.dp, inkColor.copy(alpha = 0.18f)),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun ThickLinearSeekBar(
    fraction: Float,
    activeColor: Color,
    trackColor: Color,
    onDragStart: (Float) -> Unit,
    onDragChange: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    onTapSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var latestDragFraction by remember { mutableFloatStateOf(fraction) }

    Box(
        modifier = modifier
            .height(36.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onTapSeek(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestDragFraction = frac
                        onDragStart(frac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestDragFraction = frac
                        onDragChange(frac)
                    },
                    onDragEnd = {
                        onDragEnd(latestDragFraction)
                    },
                    onDragCancel = {
                        onDragEnd(latestDragFraction)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            val fillWidth = (size.width * fraction.coerceIn(0f, 1f))
            if (fillWidth > 1f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}
