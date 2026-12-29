package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import com.example.data.repository.MusicLyricsData
import com.example.player.PlayerPlaybackState
import com.example.ui.components.AppIcons
import com.example.ui.components.LocalHazeState
import com.example.ui.components.LocalLiquidGlassEnabled
import com.example.ui.components.liquidGlass
import com.example.ui.components.rememberLiquidGlassStyle
import com.example.ui.theme.CoverPalette
import com.example.util.FormatUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 12-lobe scalloped cookie/flower mask matching the Expressive Now Playing reference.
 */
class ScallopedCookieShape(
    private val lobes: Int = 12,
    private val amplitudeFraction: Float = 0.055f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val amp = maxR * amplitudeFraction
        val baseR = maxR - amp
        val steps = lobes * 12

        for (i in 0..steps) {
            val angle = (i.toDouble() / steps) * 2.0 * PI - PI / 2.0
            val r = baseR + amp * cos(lobes * angle).toFloat()
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

private val ExpressiveCookieMask = ScallopedCookieShape(lobes = 12, amplitudeFraction = 0.052f)

@Composable
internal fun ExpressiveCookieNowPlayingContent(
    media: StreamMetadata,
    hdArtworkUrl: String?,
    playbackState: PlayerPlaybackState,
    isResolvingStream: Boolean,
    isBookmarked: Boolean,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    lyricsData: MusicLyricsData = MusicLyricsData(),
    palette: CoverPalette,
    sleepTimerRemainingSec: Long?,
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
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = palette.background
    val onBgColor = palette.onBackground
    val mutedInk = onBgColor.copy(alpha = 0.78f)
    val dockSurface = onBgColor.copy(alpha = 0.10f)
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "expressive_cookie_scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar: Dismiss circle on left; Sleep timer, Lyrics circle, More circle on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = onBgColor,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMinimize)
                    .testTag("expressive_minimize_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = bgColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Sleep Timer icon button (Moon) with active badge
            Box(contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = onOpenSleepTimer,
                    modifier = Modifier.testTag("expressive_sleep_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep timer",
                        tint = if (sleepTimerRemainingSec != null) palette.primary else onBgColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (sleepTimerRemainingSec != null) {
                    Surface(
                        shape = CircleShape,
                        color = palette.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 2.dp)
                    ) {
                        Text(
                            text = "${(sleepTimerRemainingSec / 60L).coerceAtLeast(1L)}m",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = onBgColor,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenLyrics)
                    .testTag("expressive_lyrics_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Synced lyrics",
                        tint = bgColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = onBgColor,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenMore)
                    .testTag("expressive_more_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = bgColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Centered 12-lobe Scalloped Cookie Artwork
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            val heroSize = minOf(maxWidth - 28.dp, maxHeight - 8.dp, 316.dp).coerceAtLeast(180.dp)
            Box(
                modifier = Modifier
                    .size(heroSize)
                    .scale(artScale)
                    .clip(ExpressiveCookieMask)
                    .background(palette.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (!hdArtworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = hdArtworkUrl,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = media.title,
                        tint = mutedInk,
                        modifier = Modifier.size(72.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Left-aligned Bold Italic Serif Title + Spaced Artist Subtitle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = media.title,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 31.sp,
                lineHeight = 36.sp,
                color = onBgColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expressive_song_title")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = media.uploader.ifBlank { "Unknown artist" },
                style = MaterialTheme.typography.bodyLarge,
                letterSpacing = 1.4.sp,
                color = mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenArtist)
                    .padding(vertical = 2.dp)
                    .testTag("expressive_artist_name")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Compact live Lyrics preview pill (tap to open full Lyrics screen)
            val currentLyricPreview = remember(lyricsData, playbackState.currentPositionMs) {
                if (lyricsData.hasSynced) {
                    val lines = lyricsData.activeSyncedLines
                    var low = 0
                    var high = lines.lastIndex
                    var ans = 0
                    while (low <= high) {
                        val mid = (low + high) ushr 1
                        if (lines[mid].startMillis <= playbackState.currentPositionMs) {
                            ans = mid
                            low = mid + 1
                        } else {
                            high = mid - 1
                        }
                    }
                    lines.getOrNull(ans)?.text?.takeIf { it.isNotBlank() } ?: "♪"
                } else {
                    lyricsData.plainText?.lineSequence()?.firstOrNull { it.isNotBlank() }?.trim()
                        ?: "Tap for lyrics"
                }
            }
            Surface(
                onClick = onOpenLyrics,
                shape = RoundedCornerShape(14.dp),
                color = onBgColor.copy(alpha = 0.08f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expressive_compact_lyrics")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (playbackState.isPlaying && lyricsData.hasSynced) {
                                    palette.primary
                                } else {
                                    mutedInk.copy(alpha = 0.55f)
                                }
                            )
                    )
                    AnimatedContent(
                        targetState = currentLyricPreview,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "expressive_lyric_line",
                        modifier = Modifier.weight(1f)
                    ) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = onBgColor.copy(alpha = if (lyricsData.hasSynced) 0.90f else 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Open lyrics",
                        tint = mutedInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Asymmetric Transport Row 1: Wide Play/Pause Pill + Next Circle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = onBgColor,
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("expressive_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isResolvingStream) {
                        CircularProgressIndicator(
                            color = bgColor,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(30.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = bgColor,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = onBgColor,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayNext)
                    .testTag("expressive_next_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = stringResource(R.string.cd_next_video),
                        tint = bgColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Asymmetric Transport Row 2: Previous Circle + Minimal Dot Seek Bar & Timestamps
        var isDraggingSeek by remember { mutableStateOf(false) }
        var dragFraction by remember { mutableFloatStateOf(0f) }
        val liveFraction = (playbackState.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        val shownFraction = if (isDraggingSeek) dragFraction else liveFraction
        val shownPositionMs = if (isDraggingSeek) (dragFraction * durationMs).toLong() else playbackState.currentPositionMs

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = onBgColor,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayPrevious)
                    .testTag("expressive_prev_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = stringResource(R.string.cd_previous_video),
                        tint = bgColor,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                ExpressiveMinimalSeekBar(
                    fraction = shownFraction,
                    activeColor = onBgColor,
                    inactiveColor = onBgColor.copy(alpha = 0.22f),
                    onSeekPreview = { frac ->
                        isDraggingSeek = true
                        dragFraction = frac
                    },
                    onSeekCommit = { frac ->
                        isDraggingSeek = false
                        onSeekTo((frac * durationMs).toLong())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag("expressive_seek_bar")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = FormatUtils.formatMillis(shownPositionMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedInk
                    )
                    Text(
                        text = FormatUtils.formatMillis(durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedInk
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Bottom 5-button Connected Rounded Dock
        val hazeState = LocalHazeState.current
        val liquidGlassEnabled = LocalLiquidGlassEnabled.current && hazeState != null
        val dockGlassTint = dockSurface.copy(alpha = 0.30f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val outer = 20.dp
            val inner = 8.dp
            val dockItems = listOf(
                Triple(AppIcons.QueueMusic, "Up next queue", false to onOpenQueue),
                Triple(Icons.Rounded.Shuffle, "Shuffle", isShuffleEnabled to onToggleShuffle),
                Triple(
                    if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    "Repeat",
                    (repeatMode != RepeatMode.OFF) to onCycleRepeatMode
                ),
                Triple(
                    if (isBookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    "Favorite",
                    isBookmarked to onToggleBookmark
                ),
                Triple(AppIcons.PlaylistAdd, "Add to playlist", false to onAddToPlaylist)
            )
            dockItems.forEachIndexed { idx, (icon, desc, stateAction) ->
                val (active, action) = stateAction
                val shape = when (idx) {
                    0 -> RoundedCornerShape(
                        topStart = outer,
                        bottomStart = outer,
                        topEnd = inner,
                        bottomEnd = inner
                    )
                    dockItems.lastIndex -> RoundedCornerShape(
                        topStart = inner,
                        bottomStart = inner,
                        topEnd = outer,
                        bottomEnd = outer
                    )
                    else -> RoundedCornerShape(inner)
                }
                val itemGlassStyle = rememberLiquidGlassStyle(
                    shape = shape,
                    tintColor = dockGlassTint
                )
                val containerColor by animateColorAsState(
                    targetValue = when {
                        active -> onBgColor
                        liquidGlassEnabled -> Color.Transparent
                        else -> dockSurface
                    },
                    animationSpec = tween(180),
                    label = "dock_bg_$idx"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (active) bgColor else onBgColor,
                    animationSpec = tween(180),
                    label = "dock_fg_$idx"
                )
                Surface(
                    shape = shape,
                    color = containerColor,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .liquidGlass(
                            hazeState = hazeState,
                            style = itemGlassStyle,
                            enabled = liquidGlassEnabled && !active,
                            shape = shape,
                            fallbackTint = dockGlassTint
                        )
                        .clip(shape)
                        .clickable(onClick = action)
                        .testTag("expressive_dock_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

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

        // Full inactive track
        drawRoundRect(
            color = inactiveColor,
            topLeft = Offset(pad, cy - trackHeight / 2f),
            size = Size(usableWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        )
        // Active track
        if (clamped > 0f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(pad, cy - trackHeight / 2f),
                size = Size((activeX - pad).coerceAtLeast(trackHeight), trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
        }
        // Minimal dot thumb matching screenshot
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
