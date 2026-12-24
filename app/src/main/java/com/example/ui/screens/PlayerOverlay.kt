package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.data.repository.MusicLyricsData
import com.example.player.PlayerPlaybackState
import com.example.ui.components.ChannelAvatar
import com.example.util.FormatUtils

private val PlaybackSpeeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@OptIn(UnstableApi::class)
@Composable
fun PlayerOverlay(
    media: StreamMetadata,
    exoPlayer: ExoPlayer,
    playbackState: PlayerPlaybackState,
    isResolvingStream: Boolean,
    isFullscreen: Boolean,
    isBookmarked: Boolean,
    onMinimize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onChangeSpeed: (Float) -> Unit,
    onDownloadClick: () -> Unit,
    onQuickAudioClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    queue: List<StreamMetadata> = emptyList(),
    currentQueueIndex: Int = -1,
    autoPlayNext: Boolean = true,
    queueSourceLabel: String = "Playing from Radio",
    lyricsData: MusicLyricsData = MusicLyricsData(),
    isLoadingLyrics: Boolean = false,
    relatedQueue: List<StreamMetadata> = emptyList(),
    isLoadingRelated: Boolean = false,
    isLoadingMoreRelated: Boolean = false,
    hasMoreRelated: Boolean = false,
    relatedError: String? = null,
    onToggleAutoPlayNext: () -> Unit = {},
    onPlayQueueIndex: (Int) -> Unit = {},
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onRemoveQueueItem: (Int) -> Unit = {},
    onPlayRelatedItem: (StreamMetadata) -> Unit = {},
    onEnqueueNext: (StreamMetadata) -> Unit = {},
    onLoadMoreRelated: () -> Unit = {},
    onPlayNext: () -> Unit = {},
    onPlayPrevious: () -> Unit = {},
    onChannelClick: (() -> Unit)? = null,
    onOpenLyrics: (() -> Unit)? = null,
    onOpenRadio: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var controlsVisible by remember { mutableStateOf(true) }
    var expandDescription by remember { mutableStateOf(false) }

    BackHandler {
        if (isFullscreen) onToggleFullscreen() else onMinimize()
    }

    val discRotation by rememberInfiniteTransition(label = "disc").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "discAngle"
    )

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val progressFraction = (playbackState.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val accentColor = if (media.isAudioOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

    val containerModifier = if (isFullscreen) {
        modifier
            .fillMaxSize()
            .background(Color.Black)
    } else {
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    }

    Column(modifier = containerModifier) {
        // Slim YouTube-style 16:9 video stage
        val stageModifier = if (isFullscreen) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        }

        Box(
            modifier = stageModifier
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { controlsVisible = !controlsVisible },
            contentAlignment = Alignment.Center
        ) {
            if (media.isAudioOnly) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF281622),
                                    Color(0xFF0C0C10)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!media.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = media.thumbnailUrl,
                            contentDescription = stringResource(R.string.cd_audio_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(156.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_audio_disc),
                            contentDescription = stringResource(R.string.cd_audio_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(144.dp)
                                .rotate(if (playbackState.isPlaying) discRotation else 0f)
                                .clip(CircleShape)
                        )
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (isResolvingStream && !media.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = media.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_video_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (isResolvingStream || playbackState.isBuffering) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(38.dp)
                )
            }

            // Razor-thin YouTube progress hairline when controls are hidden
            if (!controlsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(2.5.dp)
                            .background(accentColor)
                    )
                }
            }

            // Clean slim Controls Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                ) {
                    // Slim Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (isFullscreen) onToggleFullscreen() else onMinimize() },
                            modifier = Modifier.testTag("player_minimize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.cd_close_player),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        if (media.isLive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (!media.localFilePath.isNullOrBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (media.isAudioOnly) "MP3" else "OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (queue.size > 1) {
                            IconButton(
                                onClick = onToggleAutoPlayNext,
                                modifier = Modifier.testTag("player_autoplay_toggle_overlay")
                            ) {
                                Icon(
                                    imageVector = if (autoPlayNext) Icons.Rounded.SkipNext else Icons.Rounded.RepeatOne,
                                    contentDescription = stringResource(R.string.cd_auto_next),
                                    tint = if (autoPlayNext) accentColor else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val idx = PlaybackSpeeds.indexOfFirst { it == playbackState.playbackSpeed }
                                    val next = PlaybackSpeeds[(idx + 1) % PlaybackSpeeds.size]
                                    onChangeSpeed(next)
                                }
                                .testTag("player_speed_button"),
                            color = Color.Transparent
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Text(
                                    text = "${playbackState.playbackSpeed}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Slim Center Transport Controls
                    val hasPrev = currentQueueIndex > 0
                    val hasNext = currentQueueIndex in 0 until queue.lastIndex
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (queue.size > 1) {
                            IconButton(
                                onClick = onPlayPrevious,
                                enabled = hasPrev,
                                modifier = Modifier.testTag("player_previous_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = stringResource(R.string.cd_previous_video),
                                    tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSeekBy(-10_000L) },
                            modifier = Modifier.testTag("player_rewind_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = stringResource(R.string.cd_rewind_10),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("player_play_pause_button"),
                            color = Color.Black.copy(alpha = 0.52f),
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSeekBy(10_000L) },
                            modifier = Modifier.testTag("player_forward_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = stringResource(R.string.cd_forward_10),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        if (queue.size > 1) {
                            IconButton(
                                onClick = onPlayNext,
                                enabled = hasNext,
                                modifier = Modifier.testTag("player_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = stringResource(R.string.cd_next_video),
                                    tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // Slim Bottom Timestamp + Scrubber + Fullscreen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatUtils.formatMillis(playbackState.currentPositionMs),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = " / ${FormatUtils.formatMillis(playbackState.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (!media.isAudioOnly) {
                                IconButton(
                                    onClick = onToggleFullscreen,
                                    modifier = Modifier.testTag("player_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                        contentDescription = stringResource(R.string.cd_fullscreen),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Slider(
                            value = playbackState.currentPositionMs.coerceIn(0L, durationMs).toFloat(),
                            onValueChange = { onSeekTo(it.toLong()) },
                            valueRange = 0f..durationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = Color.White.copy(alpha = 0.30f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .height(26.dp)
                        )
                    }
                }
            }
        }

        // Authentic YT Music 3-tab bottom panel for audio/music playback
        if (!isFullscreen && media.isAudioOnly) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (!playbackState.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = playbackState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = media.uploader,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("player_audio_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_bookmark),
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (media.localFilePath.isNullOrBlank()) {
                        IconButton(
                            onClick = onDownloadClick,
                            modifier = Modifier.testTag("player_audio_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.cd_download_media),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                YtMusicBottomTabs(
                    queue = queue,
                    currentIndex = currentQueueIndex,
                    autoPlay = autoPlayNext,
                    queueSourceLabel = queueSourceLabel,
                    lyricsData = lyricsData,
                    isLoadingLyrics = isLoadingLyrics,
                    relatedQueue = relatedQueue,
                    isLoadingRelated = isLoadingRelated,
                    isLoadingMoreRelated = isLoadingMoreRelated,
                    hasMoreRelated = hasMoreRelated,
                    relatedError = relatedError,
                    currentPositionMs = playbackState.currentPositionMs,
                    initialTab = 0,
                    onToggleAutoPlay = onToggleAutoPlayNext,
                    onPlayQueueIndex = onPlayQueueIndex,
                    onMoveQueueItem = onMoveQueueItem,
                    onRemoveQueueItem = onRemoveQueueItem,
                    onSeekTo = onSeekTo,
                    onPlayRelatedItem = onPlayRelatedItem,
                    onEnqueueNext = onEnqueueNext,
                    onLoadMoreRelated = onLoadMoreRelated,
                    modifier = Modifier.weight(1f)
                )
            }
        } else if (!isFullscreen) {
            // Slim YouTube-style Watch Details & Up Next List for video playback
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                // Playback error banner (only if present)
                if (!playbackState.errorMessage.isNullOrBlank()) {
                    item(key = "error") {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = playbackState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Compact Title + Tap-to-Expand Stats/Description
                item(key = "title_meta") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandDescription = !expandDescription }
                            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = if (expandDescription) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val slimMeta = buildString {
                            val views = FormatUtils.formatViewCount(media.viewCount)
                            if (views.isNotBlank()) append(views)
                            if (!media.fileSizeLabel.isNullOrBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(media.fileSizeLabel)
                            }
                            if (media.description.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(if (expandDescription) "less" else "...more")
                            }
                        }
                        if (slimMeta.isNotBlank()) {
                            Text(
                                text = slimMeta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Slim Channel Row with Real Channel Logo (tap to open Channel View!)
                item(key = "channel_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (onChannelClick != null && !media.uploaderUrl.isNullOrBlank()) {
                                    Modifier.clickable(onClick = onChannelClick)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("player_channel_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelAvatar(
                            name = media.uploader,
                            avatarUrl = media.uploaderAvatarUrl,
                            size = 34.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = media.uploader,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (media.isUploaderVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verified channel",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (queue.size > 1) {
                            val idxLabel = if (currentQueueIndex >= 0) currentQueueIndex + 1 else 1
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "$idxLabel / ${queue.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Slim Horizontal YouTube Action Pill Strip
                item(key = "action_pills") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (media.localFilePath.isNullOrBlank() && onOpenLyrics != null) {
                            item {
                                SlimActionPill(
                                    icon = Icons.Rounded.Lyrics,
                                    label = "Lyrics",
                                    testTag = "player_lyrics_button",
                                    onClick = onOpenLyrics
                                )
                            }
                        }
                        if (media.localFilePath.isNullOrBlank() && onOpenRadio != null) {
                            item {
                                SlimActionPill(
                                    icon = Icons.Rounded.QueueMusic,
                                    label = "Radio",
                                    testTag = "player_radio_button",
                                    onClick = onOpenRadio
                                )
                            }
                        }
                        if (media.localFilePath.isNullOrBlank()) {
                            item {
                                SlimActionPill(
                                    icon = Icons.Rounded.Download,
                                    label = "Download",
                                    accent = true,
                                    testTag = "player_download_mp4",
                                    onClick = onDownloadClick
                                )
                            }
                            item {
                                SlimActionPill(
                                    icon = Icons.Rounded.MusicNote,
                                    label = "MP3",
                                    testTag = "player_download_mp3",
                                    onClick = onQuickAudioClick
                                )
                            }
                        }
                        item {
                            SlimActionPill(
                                icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                label = if (isBookmarked) "Saved" else "Save",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                testTag = "player_bookmark_button",
                                onClick = onToggleBookmark
                            )
                        }
                        item {
                            SlimActionPill(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                testTag = "player_share_button",
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${media.title}\n${media.sourceUrl}")
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share link"))
                                }
                            )
                        }
                        if (queue.size > 1) {
                            item {
                                SlimActionPill(
                                    icon = if (autoPlayNext) Icons.Rounded.SkipNext else Icons.Rounded.RepeatOne,
                                    label = if (autoPlayNext) "Autoplay On" else "Autoplay Off",
                                    tint = if (autoPlayNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    testTag = "player_autoplay_pill",
                                    onClick = onToggleAutoPlayNext
                                )
                            }
                        }
                    }
                }

                // Expandable Description Panel
                if (expandDescription && media.description.isNotBlank()) {
                    item(key = "description_box") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { expandDescription = false },
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = media.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Slim YouTube-style Up Next Feed
                if (queue.size > 1) {
                    item(key = "up_next_header") {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Up Next",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${queue.size} videos",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    itemsIndexed(
                        items = queue,
                        key = { idx, item -> "q_${idx}_${item.id}" }
                    ) { index, item ->
                        val isCurrent = index == currentQueueIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { onPlayQueueIndex(index) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("queue_item_$index"),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(126.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!item.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = stringResource(R.string.cd_video_thumbnail),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val dur = item.durationLabel ?: FormatUtils.formatDuration(item.durationSec)
                                if (isCurrent) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = "PLAYING",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                } else if (dur.isNotBlank()) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.80f),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = dur,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 1.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    ChannelAvatar(
                                        name = item.uploader,
                                        avatarUrl = item.uploaderAvatarUrl,
                                        size = 18.dp
                                    )
                                    Text(
                                        text = item.metaText ?: item.uploader,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlimActionPill(
    icon: ImageVector,
    label: String,
    accent: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                color = if (accent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (accent) Color.White else tint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (accent) Color.White else tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
