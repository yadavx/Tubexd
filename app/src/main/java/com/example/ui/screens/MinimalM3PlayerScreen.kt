package com.example.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import androidx.media3.exoplayer.ExoPlayer
import com.example.player.PlayerPlaybackState
import com.example.ui.components.PlaybackMode
import com.example.ui.components.SongVideoPlayerArea
import com.example.ui.theme.CoverPalette
import com.example.util.FormatUtils

/**
 * Minimal Material 3 Expressive Now Playing layout featuring centered header,
 * large rounded square cover art, high-contrast circle/squircle action pills,
 * thick capsule seek bar with vertical bar thumb, horizontal pill transport controls,
 * and outlined bottom utility dock.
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
    repeatMode: RepeatMode,
    palette: CoverPalette,
    sleepTimerRemainingSec: Long?,
    playbackMode: PlaybackMode = PlaybackMode.SONG,
    isLoadingVideoMode: Boolean = false,
    onSelectPlaybackMode: (PlaybackMode) -> Unit = {},
    onMinimize: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenArtist: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bgColor = palette.background
    val inkColor = palette.onBackground
    val mutedInk = inkColor.copy(alpha = 0.68f)
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "minimal_m3_art_scale"
    )

    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 36.dp else 26.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "minimal_m3_play_corner"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Centered header ("Now Playing" + song title), tap to minimize
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onMinimize)
                .padding(top = 12.dp, bottom = 10.dp)
                .testTag("minimal_player_header"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Now Playing",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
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

        // YT Music-style Song / Video switcher + large rounded square cover artwork
        SongVideoPlayerArea(
            exoPlayer = exoPlayer,
            mode = playbackMode,
            isLoadingVideo = isLoadingVideoMode,
            showModeSwitcher = media.localFilePath.isNullOrBlank(),
            onSelectMode = onSelectPlaybackMode,
            containerColor = inkColor.copy(alpha = 0.08f),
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
                val artSize = minOf(maxWidth - 4.dp, maxHeight - 12.dp).coerceAtLeast(180.dp)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = inkColor.copy(alpha = 0.08f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(artSize)
                        .scale(artScale)
                        .testTag("minimal_player_artwork")
                ) {
                    AsyncImage(
                        model = hdArtworkUrl ?: media.thumbnailUrl,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Title + Artist + Download (circle) + Share (circle) + Favorite (squircle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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

            // Share action (solid dark circle)
            Surface(
                onClick = { shareTrack(context, media) },
                shape = CircleShape,
                color = inkColor,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("minimal_player_share_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "Share song",
                        tint = bgColor,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { scaleX = -1f }
                    )
                }
            }

            // Download action right beside Share (only in Minimal style)
            Surface(
                onClick = onDownloadClick,
                shape = CircleShape,
                color = inkColor,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("minimal_player_download_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download song",
                        tint = bgColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Favorite action (solid dark rounded squircle)
            val favContainerColor by animateColorAsState(
                targetValue = if (isBookmarked) palette.primary else inkColor,
                animationSpec = tween(220),
                label = "minimal_fav_bg"
            )
            val favIconTint by animateColorAsState(
                targetValue = if (isBookmarked) palette.onPrimary else bgColor,
                animationSpec = tween(220),
                label = "minimal_fav_tint"
            )
            Surface(
                onClick = onToggleBookmark,
                shape = RoundedCornerShape(16.dp),
                color = favContainerColor,
                modifier = Modifier
                    .size(48.dp)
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

        Spacer(modifier = Modifier.height(22.dp))

        // Thick pill M3 Expressive seek bar + vertical bar thumb + end dot
        ExpressiveThickPillSeekBar(
            positionMs = playbackState.currentPositionMs,
            durationMs = durationMs,
            fillColor = inkColor,
            onSeekTo = onSeekTo,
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
                text = FormatUtils.formatMillis(playbackState.currentPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = mutedInk
            )
            Text(
                text = FormatUtils.formatMillis(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = mutedInk
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Primary transport controls (Previous pill | Larger Play/Pause pill | Next pill)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onPlayPrevious,
                shape = CircleShape,
                color = inkColor,
                modifier = Modifier
                    .width(72.dp)
                    .height(56.dp)
                    .testTag("minimal_player_prev_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = bgColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Surface(
                onClick = onTogglePlayPause,
                shape = RoundedCornerShape(playCorner),
                color = inkColor,
                modifier = Modifier
                    .width(104.dp)
                    .height(72.dp)
                    .testTag("minimal_player_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isResolvingStream) {
                        CircularProgressIndicator(
                            color = bgColor,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = bgColor,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onPlayNext,
                shape = CircleShape,
                color = inkColor,
                modifier = Modifier
                    .width(72.dp)
                    .height(56.dp)
                    .testTag("minimal_player_next_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = bgColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Bottom utility bar: Queue (circle), Sleep Timer, Lyrics, Repeat (squircles), More (solid circle)
        val hasSleepTimer = sleepTimerRemainingSec != null && sleepTimerRemainingSec > 0L
        val isRepeatActive = repeatMode != RepeatMode.OFF

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MinimalUtilityButton(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Open queue",
                    shape = CircleShape,
                    active = false,
                    inkColor = inkColor,
                    bgColor = bgColor,
                    onClick = onOpenQueue,
                    testTag = "minimal_player_queue_button"
                )
                MinimalUtilityButton(
                    icon = Icons.Rounded.Bedtime,
                    contentDescription = if (hasSleepTimer) "Sleep timer active" else "Sleep timer",
                    shape = RoundedCornerShape(14.dp),
                    active = hasSleepTimer,
                    inkColor = inkColor,
                    bgColor = bgColor,
                    onClick = onOpenSleepTimer,
                    testTag = "minimal_player_sleep_button"
                )
                MinimalUtilityButton(
                    icon = Icons.Rounded.Lyrics,
                    contentDescription = "Open lyrics",
                    shape = RoundedCornerShape(14.dp),
                    active = false,
                    inkColor = inkColor,
                    bgColor = bgColor,
                    onClick = onOpenLyrics,
                    testTag = "minimal_player_lyrics_button"
                )
                MinimalUtilityButton(
                    icon = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = when (repeatMode) {
                        RepeatMode.OFF -> "Repeat off"
                        RepeatMode.ALL -> "Repeat all"
                        RepeatMode.ONE -> "Repeat one"
                    },
                    shape = RoundedCornerShape(14.dp),
                    active = isRepeatActive,
                    inkColor = inkColor,
                    bgColor = bgColor,
                    onClick = onCycleRepeatMode,
                    testTag = "minimal_player_repeat_button"
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Surface(
                onClick = onOpenMore,
                shape = CircleShape,
                color = inkColor,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("minimal_player_more_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = bgColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalUtilityButton(
    icon: ImageVector,
    contentDescription: String,
    shape: RoundedCornerShape,
    active: Boolean,
    inkColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val containerColor by animateColorAsState(
        targetValue = if (active) inkColor else Color.Transparent,
        animationSpec = tween(180),
        label = "minimal_util_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) bgColor else inkColor,
        animationSpec = tween(180),
        label = "minimal_util_fg"
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = if (active) null else BorderStroke(1.dp, inkColor.copy(alpha = 0.22f)),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Thick M3 Expressive capsule seek bar with vertical bar thumb and trailing end dot.
 */
@Composable
private fun ExpressiveThickPillSeekBar(
    positionMs: Long,
    durationMs: Long,
    fillColor: Color,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val actualFraction = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (isDragging) dragFraction else actualFraction

    Box(
        modifier = modifier
            .height(48.dp)
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekTo((fraction * durationMs).toLong())
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val target = (dragFraction * durationMs).toLong()
                        isDragging = false
                        onSeekTo(target)
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            val cy = size.height / 2f
            val barHeight = 16.dp.toPx()
            val barCorner = barHeight / 2f
            val thumbWidth = 4.dp.toPx()
            val thumbHeight = 36.dp.toPx()
            val gap = 7.dp.toPx()
            val dotRadius = 2.5.dp.toPx()

            val minThumbX = thumbWidth / 2f
            val maxThumbX = size.width - thumbWidth / 2f
            val thumbX = (displayFraction * size.width).coerceIn(minThumbX, maxThumbX)

            // Active thick capsule bar (with clean gap before thumb)
            val activeEnd = (thumbX - thumbWidth / 2f - gap).coerceAtLeast(0f)
            if (activeEnd > 2f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(0f, cy - barHeight / 2f),
                    size = Size(activeEnd, barHeight),
                    cornerRadius = CornerRadius(barCorner, barCorner)
                )
            }

            // Subtle inactive guide line + end dot on the right
            val inactiveStart = (thumbX + thumbWidth / 2f + gap).coerceAtMost(size.width)
            val dotX = size.width - dotRadius - 2.dp.toPx()
            if (inactiveStart < dotX - dotRadius * 2f) {
                drawRoundRect(
                    color = fillColor.copy(alpha = 0.08f),
                    topLeft = Offset(inactiveStart, cy - 2.dp.toPx()),
                    size = Size((dotX - inactiveStart - dotRadius * 2f).coerceAtLeast(0f), 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
            if (thumbX < dotX - dotRadius * 2f) {
                drawCircle(
                    color = fillColor,
                    radius = dotRadius,
                    center = Offset(dotX, cy)
                )
            }

            // Vertical rounded bar thumb
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(thumbX - thumbWidth / 2f, cy - thumbHeight / 2f),
                size = Size(thumbWidth, thumbHeight),
                cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f)
            )
        }
    }
}

private fun shareTrack(context: Context, media: StreamMetadata) {
    val shareUrl = media.sourceUrl.takeIf { it.isNotBlank() }
        ?: "https://music.youtube.com/watch?v=${media.id}"
    val shareText = buildString {
        append(media.title)
        if (media.uploader.isNotBlank()) {
            append(" — ")
            append(media.uploader)
        }
        append("\n")
        append(shareUrl)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, media.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share song"))
    }
}
