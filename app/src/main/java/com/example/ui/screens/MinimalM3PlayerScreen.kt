package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.data.model.PlayerStyle
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import com.example.player.PlayerPlaybackState
import com.example.ui.components.DirectSongDownloadButton
import com.example.ui.components.PlaybackMode
import com.example.ui.theme.CoverPalette
import com.example.ui.theme.DefaultNowPlayingGradient
import com.example.ui.theme.NowPlayingGradient
import com.example.util.FormatUtils

private val NowPlayingDarkInk = Color(0xFF171717)
private val NowPlayingLightInk = Color.White

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Cover-art colored Now Playing screen supporting two selectable layouts:
 * - [PlayerStyle.MINIMAL]: atmospheric two-tone cover gradient with slightly rounded square artwork.
 * - [PlayerStyle.FULL_BLEED]: edge-to-edge poster artwork behind status bar with rich bottom scrim.
 * Deliberately uses artwork-derived colors rather than Material UI theme colors.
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
    playerStyle: PlayerStyle = PlayerStyle.MINIMAL,
    coverGradient: NowPlayingGradient = DefaultNowPlayingGradient,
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
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier
) {
    val topColor by animateColorAsState(coverGradient.topColor, tween(520), label = "np_grad_top")
    val bottomColor by animateColorAsState(coverGradient.bottomColor, tween(520), label = "np_grad_bot")
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    val view = LocalView.current
    val isTopLight = playerStyle != PlayerStyle.FULL_BLEED && topColor.luminance() > 0.48f
    val restoreLightStatusBars = MaterialTheme.colorScheme.background.luminance() > 0.5f

    DisposableEffect(view, isTopLight, restoreLightStatusBars) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = isTopLight
        onDispose {
            controller?.isAppearanceLightStatusBars = restoreLightStatusBars
        }
    }

    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 24.dp else 32.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "now_playing_play_corner"
    )

    if (playerStyle == PlayerStyle.FULL_BLEED) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(bottomColor)
        ) {
            val minScreenHeight = maxHeight
            val artHeight = (minScreenHeight * 0.66f).coerceAtLeast(320.dp)

            // Full-bleed edge-to-edge poster artwork extending behind status bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artHeight)
                    .align(Alignment.TopCenter)
                    .testTag("minimal_player_artwork")
            ) {
                AsyncImage(
                    model = hdArtworkUrl ?: media.thumbnailUrl,
                    contentDescription = media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Strong top scrim so white status bar icons remain crystal clear on any artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.64f),
                                0.52f to Color.Black.copy(alpha = 0.28f),
                                1f to Color.Transparent
                            )
                        )
                )
                // Smooth multi-stop bottom fade into cover backdrop color
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.78f to bottomColor.copy(alpha = 0.68f),
                                0.94f to bottomColor.copy(alpha = 0.96f),
                                1.0f to bottomColor
                            )
                        )
                )
                if (isResolvingStream || playbackState.isBuffering) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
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

            // Bottom control deck over rich cover scrim (swipe down anywhere to minimize)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .heightIn(min = minScreenHeight)
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(120.dp))
                NowPlayingControlsDeck(
                    media = media,
                    playbackState = playbackState,
                    durationMs = durationMs,
                    isResolvingStream = isResolvingStream,
                    isBookmarked = isBookmarked,
                    isShuffleEnabled = isShuffleEnabled,
                    repeatMode = repeatMode,
                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                    playCorner = playCorner,
                    onOpenArtist = onOpenArtist,
                    onDownloadClick = onDownloadClick,
                    onToggleBookmark = onToggleBookmark,
                    onSeekTo = onSeekTo,
                    onPlayPrevious = onPlayPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onPlayNext = onPlayNext,
                    onOpenQueue = onOpenQueue,
                    onOpenSleepTimer = onOpenSleepTimer,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenLyrics = onOpenLyrics,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeatMode = onCycleRepeatMode,
                    onOpenMore = onOpenMore
                )
            }
        }
    } else {
        // Rounded layout: cover-derived two-tone vertical gradient + slightly rounded square artwork
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to topColor,
                        0.52f to lerpColor(topColor, bottomColor, 0.55f),
                        1.0f to bottomColor
                    )
                )
        ) {
            val minScreenHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .heightIn(min = minScreenHeight)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val headerInk = if (isTopLight) NowPlayingDarkInk else NowPlayingLightInk
                // Centered header ("Now Playing" + scrolling song title)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onMinimize)
                        .padding(top = 8.dp, bottom = 14.dp)
                        .testTag("minimal_player_header"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Now Playing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = headerInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = headerInk.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .basicMarquee(iterations = Int.MAX_VALUE)
                            .padding(horizontal = 16.dp)
                    )
                }

                // Slightly rounded square artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.16f))
                        .testTag("minimal_player_artwork"),
                    contentAlignment = Alignment.Center
                ) {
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

                Spacer(modifier = Modifier.height(22.dp))

                NowPlayingControlsDeck(
                    media = media,
                    playbackState = playbackState,
                    durationMs = durationMs,
                    isResolvingStream = isResolvingStream,
                    isBookmarked = isBookmarked,
                    isShuffleEnabled = isShuffleEnabled,
                    repeatMode = repeatMode,
                    sleepTimerRemainingSec = sleepTimerRemainingSec,
                    playCorner = playCorner,
                    onOpenArtist = onOpenArtist,
                    onDownloadClick = onDownloadClick,
                    onToggleBookmark = onToggleBookmark,
                    onSeekTo = onSeekTo,
                    onPlayPrevious = onPlayPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onPlayNext = onPlayNext,
                    onOpenQueue = onOpenQueue,
                    onOpenSleepTimer = onOpenSleepTimer,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenLyrics = onOpenLyrics,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeatMode = onCycleRepeatMode,
                    onOpenMore = onOpenMore
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingControlsDeck(
    media: StreamMetadata,
    playbackState: PlayerPlaybackState,
    durationMs: Long,
    isResolvingStream: Boolean,
    isBookmarked: Boolean,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    sleepTimerRemainingSec: Long?,
    playCorner: androidx.compose.ui.unit.Dp,
    onOpenArtist: () -> Unit,
    onDownloadClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlayPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayNext: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onOpenMore: () -> Unit
) {
    val mutedInk = NowPlayingLightInk.copy(alpha = 0.78f)
    val secondaryCircleColor = NowPlayingLightInk.copy(alpha = 0.88f)

    // Title + Artist on left; Joined white Download + Heart pill with dark icons on right
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = NowPlayingLightInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .basicMarquee(iterations = Int.MAX_VALUE)
                    .testTag("minimal_player_title")
            )
            Spacer(modifier = Modifier.height(2.dp))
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

        // Joined 2-segment white action pill: Download | Favorite (dark icons)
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
                color = Color.White,
                modifier = Modifier
                    .size(width = 50.dp, height = 48.dp)
                    .testTag("minimal_player_download_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (media.localFilePath.isNullOrBlank()) {
                        DirectSongDownloadButton(
                            metadata = media.copy(isAudioOnly = true),
                            idleTint = NowPlayingDarkInk,
                            completedTint = NowPlayingDarkInk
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
                                tint = NowPlayingDarkInk,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = onToggleBookmark,
                shape = favoriteShape,
                color = Color.White,
                modifier = Modifier
                    .size(width = 50.dp, height = 48.dp)
                    .testTag("minimal_player_favorite_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isBookmarked) "Remove from liked" else "Add to liked",
                        tint = NowPlayingDarkInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Crisp white linear progress bar + timestamps
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val actualFraction = (playbackState.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (isDragging) dragFraction else actualFraction
    val displayPosMs = if (isDragging) (dragFraction * durationMs).toLong() else playbackState.currentPositionMs

    ThickLinearSeekBar(
        fraction = displayFraction,
        activeColor = Color.White,
        trackColor = Color.White.copy(alpha = 0.25f),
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
            style = MaterialTheme.typography.labelMedium,
            color = NowPlayingLightInk.copy(alpha = 0.90f)
        )
        Text(
            text = FormatUtils.formatMillis(durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = NowPlayingLightInk.copy(alpha = 0.90f)
        )
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Primary transport row: Circle Previous | Wide White Play/Pause Pill | Circle Next
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onPlayPrevious,
            shape = CircleShape,
            color = secondaryCircleColor,
            modifier = Modifier
                .size(68.dp)
                .testTag("minimal_player_prev_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = NowPlayingDarkInk,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Surface(
            onClick = onTogglePlayPause,
            shape = RoundedCornerShape(playCorner),
            color = Color.White,
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .testTag("minimal_player_play_pause_button")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isResolvingStream) {
                    CircularProgressIndicator(
                        color = NowPlayingDarkInk,
                        strokeWidth = 2.8.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = NowPlayingDarkInk,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (playbackState.isPlaying) "Pause" else "Play",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = NowPlayingDarkInk,
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            onClick = onPlayNext,
            shape = CircleShape,
            color = secondaryCircleColor,
            modifier = Modifier
                .size(68.dp)
                .testTag("minimal_player_next_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = NowPlayingDarkInk,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(22.dp))

    // Bottom 7-item segmented utility dock + narrow white More pill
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
            .padding(bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        SegmentedUtilitySegment(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = "Open queue",
            shape = dockStartShape,
            active = false,
            onClick = onOpenQueue,
            testTag = "minimal_player_queue_button",
            modifier = Modifier.weight(1f)
        )
        SegmentedUtilitySegment(
            icon = Icons.Rounded.Timer,
            contentDescription = if (hasSleepTimer) "Sleep timer active" else "Sleep timer",
            shape = dockMidShape,
            active = hasSleepTimer,
            onClick = onOpenSleepTimer,
            testTag = "minimal_player_sleep_button",
            modifier = Modifier.weight(1f)
        )
        SegmentedUtilitySegment(
            icon = Icons.Rounded.GraphicEq,
            contentDescription = "Open equalizer",
            shape = dockMidShape,
            active = false,
            onClick = onOpenEqualizer,
            testTag = "minimal_player_eq_button",
            modifier = Modifier.weight(1f)
        )
        SegmentedUtilitySegment(
            icon = Icons.Outlined.ChatBubbleOutline,
            contentDescription = "Open lyrics",
            shape = dockMidShape,
            active = false,
            onClick = onOpenLyrics,
            testTag = "minimal_player_lyrics_button",
            modifier = Modifier.weight(1f)
        )
        SegmentedUtilitySegment(
            icon = Icons.Rounded.Shuffle,
            contentDescription = if (isShuffleEnabled) "Shuffle on" else "Shuffle off",
            shape = dockMidShape,
            active = isShuffleEnabled,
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
            onClick = onCycleRepeatMode,
            testTag = "minimal_player_repeat_button",
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(3.dp))

        // Narrow vertical white pill for More options (keeps >=48dp touch height)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .width(24.dp)
                .height(48.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onOpenMore)
                .testTag("minimal_player_more_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More options",
                tint = NowPlayingDarkInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SegmentedUtilitySegment(
    icon: ImageVector,
    contentDescription: String,
    shape: Shape,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (active) Color.White else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(180),
        label = "seg_util_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) NowPlayingDarkInk else Color.White,
        animationSpec = tween(180),
        label = "seg_util_fg"
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = if (active) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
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
            .height(32.dp)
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
                .height(8.dp)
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

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * t,
        green = start.green + (end.green - start.green) * t,
        blue = start.blue + (end.blue - start.blue) * t,
        alpha = start.alpha + (end.alpha - start.alpha) * t
    )
}
