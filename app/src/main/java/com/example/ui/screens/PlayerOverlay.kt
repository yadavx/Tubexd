package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import com.example.data.repository.MusicLyricsData
import com.example.player.PlayerPlaybackState
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.DirectSongDownloadButton
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.NowPlayingHeroMaskShape
import com.example.ui.theme.toHdArtworkUrl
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
    isShuffleEnabled: Boolean = false,
    repeatMode: RepeatMode = RepeatMode.OFF,
    queueSourceLabel: String = "Playing from Radio",
    lyricsData: MusicLyricsData = MusicLyricsData(),
    isLoadingLyrics: Boolean = false,
    relatedQueue: List<StreamMetadata> = emptyList(),
    isLoadingRelated: Boolean = false,
    isLoadingMoreRelated: Boolean = false,
    hasMoreRelated: Boolean = false,
    relatedError: String? = null,
    onToggleAutoPlayNext: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onCycleRepeatMode: () -> Unit = {},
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
    if (media.isAudioOnly && !isFullscreen) {
        SpotifyNowPlayingScreen(
            media = media,
            playbackState = playbackState,
            isResolvingStream = isResolvingStream,
            isBookmarked = isBookmarked,
            queue = queue,
            currentQueueIndex = currentQueueIndex,
            autoPlayNext = autoPlayNext,
            isShuffleEnabled = isShuffleEnabled,
            repeatMode = repeatMode,
            queueSourceLabel = queueSourceLabel,
            lyricsData = lyricsData,
            isLoadingLyrics = isLoadingLyrics,
            relatedQueue = relatedQueue,
            isLoadingRelated = isLoadingRelated,
            isLoadingMoreRelated = isLoadingMoreRelated,
            hasMoreRelated = hasMoreRelated,
            relatedError = relatedError,
            onMinimize = onMinimize,
            onTogglePlayPause = onTogglePlayPause,
            onSeekTo = onSeekTo,
            onPlayNext = onPlayNext,
            onPlayPrevious = onPlayPrevious,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeatMode = onCycleRepeatMode,
            onToggleAutoPlayNext = onToggleAutoPlayNext,
            onToggleBookmark = onToggleBookmark,
            onDownloadClick = onDownloadClick,
            onChannelClick = onChannelClick,
            onPlayQueueIndex = onPlayQueueIndex,
            onMoveQueueItem = onMoveQueueItem,
            onRemoveQueueItem = onRemoveQueueItem,
            onPlayRelatedItem = onPlayRelatedItem,
            onEnqueueNext = onEnqueueNext,
            onLoadMoreRelated = onLoadMoreRelated,
            modifier = modifier
        )
        return
    }

    VideoPlayerOverlayContent(
        media = media,
        exoPlayer = exoPlayer,
        playbackState = playbackState,
        isResolvingStream = isResolvingStream,
        isFullscreen = isFullscreen,
        isBookmarked = isBookmarked,
        onMinimize = onMinimize,
        onToggleFullscreen = onToggleFullscreen,
        onTogglePlayPause = onTogglePlayPause,
        onSeekTo = onSeekTo,
        onSeekBy = onSeekBy,
        onChangeSpeed = onChangeSpeed,
        onDownloadClick = onDownloadClick,
        onQuickAudioClick = onQuickAudioClick,
        onToggleBookmark = onToggleBookmark,
        queue = queue,
        currentQueueIndex = currentQueueIndex,
        onPlayQueueIndex = onPlayQueueIndex,
        onPlayNext = onPlayNext,
        onPlayPrevious = onPlayPrevious,
        onChannelClick = onChannelClick,
        onOpenLyrics = onOpenLyrics,
        onOpenRadio = onOpenRadio,
        modifier = modifier
    )
}

@Composable
private fun SpotifyNowPlayingScreen(
    media: StreamMetadata,
    playbackState: PlayerPlaybackState,
    isResolvingStream: Boolean,
    isBookmarked: Boolean,
    queue: List<StreamMetadata>,
    currentQueueIndex: Int,
    autoPlayNext: Boolean,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    queueSourceLabel: String,
    lyricsData: MusicLyricsData,
    isLoadingLyrics: Boolean,
    relatedQueue: List<StreamMetadata>,
    isLoadingRelated: Boolean,
    isLoadingMoreRelated: Boolean,
    hasMoreRelated: Boolean,
    relatedError: String?,
    onMinimize: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onToggleAutoPlayNext: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDownloadClick: () -> Unit,
    onChannelClick: (() -> Unit)?,
    onPlayQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onPlayRelatedItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onLoadMoreRelated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPanel by remember { mutableStateOf(false) }
    var panelTab by remember { mutableIntStateOf(0) }

    BackHandler {
        if (showPanel) showPanel = false else onMinimize()
    }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "spotify_art_scale"
    )

    val hdArtworkUrl = media.thumbnailUrl.toHdArtworkUrl(targetSize = 1080)
    val defaultAccent = MaterialTheme.colorScheme.primary
    var extractedAccent by remember { mutableStateOf<Color?>(null) }
    var extractedBase by remember { mutableStateOf<Color?>(null) }

    LaunchedEffect(hdArtworkUrl) {
        if (hdArtworkUrl.isNullOrBlank()) {
            extractedAccent = null
            extractedBase = null
            return@LaunchedEffect
        }
        val (accentColor, baseColor) = extractDynamicSongColors(context, hdArtworkUrl)
        extractedAccent = accentColor
        extractedBase = baseColor
    }

    val accent by animateColorAsState(
        targetValue = extractedAccent ?: defaultAccent,
        animationSpec = tween(durationMillis = 550),
        label = "dynamic_song_accent"
    )
    val dynamicBase by animateColorAsState(
        targetValue = extractedBase ?: Color(0xFF0E1018),
        animationSpec = tween(durationMillis = 550),
        label = "dynamic_song_base"
    )
    val onAccent = if (accent.luminance() > 0.52f) Color(0xFF101218) else Color.White

    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 24.dp else 38.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "play_morph_corner"
    )

    val scrimGradient = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to dynamicBase.copy(alpha = 0.45f),
            0.48f to dynamicBase.copy(alpha = 0.68f),
            1f to Color(0xFF090A0E).copy(alpha = 0.94f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(dynamicBase),
        contentAlignment = Alignment.TopCenter
    ) {
        // Full-bleed blurred HD artwork background tinted by dynamic song color
        if (!hdArtworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = hdArtworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.18f)
                    .blur(radius = 64.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.42f), Color(0xFF0B0C12))
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimGradient)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
        ) {
            AnimatedContent(
                targetState = showPanel,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                label = "spotify_panel_switch",
                modifier = Modifier.weight(1f)
            ) { panelVisible ->
                if (!panelVisible) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onMinimize,
                                modifier = Modifier.testTag("player_minimize_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_close_player),
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "PLAYING FROM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.4.sp,
                                        fontSize = 10.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.64f),
                                    maxLines = 1
                                )
                                Text(
                                    text = queueSourceLabel.removePrefix("Playing from ").ifBlank { "Queue" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            IconButton(
                                onClick = {
                                    panelTab = 0
                                    showPanel = true
                                },
                                modifier = Modifier.testTag("spotify_open_queue_top")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QueueMusic,
                                    contentDescription = "Open queue",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Full large YouTube Music-style square cover artwork
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .aspectRatio(1f)
                                .scale(artScale)
                                .shadow(
                                    elevation = 24.dp,
                                    shape = RoundedCornerShape(10.dp),
                                    ambientColor = Color.Black,
                                    spotColor = accent.copy(alpha = 0.42f)
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .background(dynamicBase),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!hdArtworkUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = hdArtworkUrl,
                                    contentDescription = stringResource(R.string.cd_audio_art),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_audio_disc),
                                    contentDescription = stringResource(R.string.cd_audio_art),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isResolvingStream || playbackState.isBuffering) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.36f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (!playbackState.errorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                Text(
                                    text = playbackState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (onChannelClick != null && !media.uploaderUrl.isNullOrBlank()) {
                                            Modifier.clickable(onClick = onChannelClick)
                                        } else Modifier
                                    )
                            ) {
                                Text(
                                    text = media.title,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    lineHeight = 28.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = media.uploader,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (media.localFilePath.isNullOrBlank()) {
                                DirectSongDownloadButton(
                                    metadata = media.copy(isAudioOnly = true),
                                    idleTint = Color.White.copy(alpha = 0.85f),
                                    completedTint = accent,
                                    modifier = Modifier.testTag("player_audio_download_button")
                                )
                            }
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("player_audio_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = stringResource(R.string.cd_bookmark),
                                    tint = if (isBookmarked) accent else Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Slider(
                            value = playbackState.currentPositionMs.coerceIn(0L, durationMs).toFloat(),
                            onValueChange = { onSeekTo(it.toLong()) },
                            valueRange = 0f..durationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spotify_seek_slider")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = FormatUtils.formatMillis(playbackState.currentPositionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = FormatUtils.formatMillis(playbackState.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onToggleShuffle,
                                modifier = Modifier.testTag("spotify_shuffle_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = "Shuffle",
                                        tint = if (isShuffleEnabled) accent else Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    if (isShuffleEnabled) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onPlayPrevious,
                                modifier = Modifier.testTag("player_previous_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = stringResource(R.string.cd_previous_video),
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(playCorner))
                                    .clickable(onClick = onTogglePlayPause)
                                    .testTag("player_play_pause_button"),
                                shape = RoundedCornerShape(playCorner),
                                color = accent
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_pause),
                                        tint = onAccent,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onPlayNext,
                                modifier = Modifier.testTag("player_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = stringResource(R.string.cd_next_video),
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            IconButton(
                                onClick = onCycleRepeatMode,
                                modifier = Modifier.testTag("spotify_repeat_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = if (repeatMode == RepeatMode.ONE) {
                                            Icons.Rounded.RepeatOne
                                        } else {
                                            Icons.Rounded.Repeat
                                        },
                                        contentDescription = "Repeat mode",
                                        tint = if (repeatMode != RepeatMode.OFF) accent else Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    if (repeatMode != RepeatMode.OFF) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Material 3 Expressive start-rounded / middle / end-rounded bottom bar (Up Next, Lyrics, Share)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpotifyBottomPill(
                                label = "UP NEXT",
                                icon = Icons.Rounded.QueueMusic,
                                shape = RoundedCornerShape(
                                    topStart = 50.dp,
                                    bottomStart = 50.dp,
                                    topEnd = 10.dp,
                                    bottomEnd = 10.dp
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("spotify_tab_up_next"),
                                onClick = {
                                    panelTab = 0
                                    showPanel = true
                                }
                            )
                            SpotifyBottomPill(
                                label = "LYRICS",
                                icon = Icons.Rounded.Lyrics,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("spotify_tab_lyrics"),
                                onClick = {
                                    panelTab = 1
                                    showPanel = true
                                }
                            )
                            SpotifyBottomPill(
                                label = "Share",
                                icon = Icons.Rounded.Share,
                                shape = RoundedCornerShape(
                                    topStart = 10.dp,
                                    bottomStart = 10.dp,
                                    topEnd = 50.dp,
                                    bottomEnd = 50.dp
                                ),
                                modifier = Modifier.testTag("player_share_button"),
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${media.title}\n${media.sourceUrl}")
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share song"))
                                }
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF232533))
                                    .clickable { showPanel = false }
                            ) {
                                if (!media.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = media.thumbnailUrl,
                                        contentDescription = stringResource(R.string.cd_audio_art),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showPanel = false }
                            ) {
                                Text(
                                    text = media.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = media.uploader,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onTogglePlayPause) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            IconButton(
                                onClick = { showPanel = false },
                                modifier = Modifier.testTag("spotify_close_panel")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Back to Now Playing",
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            color = dynamicBase.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ) {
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
                                initialTab = panelTab,
                                accentColor = accent,
                                onToggleAutoPlay = onToggleAutoPlayNext,
                                onPlayQueueIndex = onPlayQueueIndex,
                                onMoveQueueItem = onMoveQueueItem,
                                onRemoveQueueItem = onRemoveQueueItem,
                                onSeekTo = onSeekTo,
                                onPlayRelatedItem = onPlayRelatedItem,
                                onEnqueueNext = onEnqueueNext,
                                onLoadMoreRelated = onLoadMoreRelated,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun extractDynamicSongColors(
    context: android.content.Context,
    imageUrl: String
): Pair<Color?, Color?> = withContext(Dispatchers.IO) {
    runCatching {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .allowHardware(false)
            .size(64, 64)
            .build()
        val result = loader.execute(request) as? SuccessResult ?: return@runCatching null to null
        val bitmap: Bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null to null

        var bestScore = -1f
        var bestColor: Int? = null
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0
        val hsv = FloatArray(3)

        val step = 2
        for (y in 0 until bitmap.height step step) {
            for (x in 0 until bitmap.width step step) {
                val pixel = bitmap.getPixel(x, y)
                val r = android.graphics.Color.red(pixel)
                val g = android.graphics.Color.green(pixel)
                val b = android.graphics.Color.blue(pixel)
                sumR += r
                sumG += g
                sumB += b
                count++

                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                val sat = hsv[1]
                val v = hsv[2]
                // Prefer rich, vibrant colors that aren't too dark or washed out
                if (v in 0.22f..0.96f && sat > 0.16f) {
                    val vScore = 1f - kotlin.math.abs(v - 0.65f)
                    val score = sat * 1.6f + vScore
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = pixel
                    }
                }
            }
        }

        if (count == 0) return@runCatching null to null
        val avgColorInt = android.graphics.Color.rgb(
            (sumR / count).toInt(),
            (sumG / count).toInt(),
            (sumB / count).toInt()
        )
        val rawAccent = bestColor ?: avgColorInt
        val accentHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(rawAccent, accentHsv)
        accentHsv[1] = accentHsv[1].coerceIn(0.32f, 0.85f)
        accentHsv[2] = accentHsv[2].coerceIn(0.68f, 0.96f)
        val finalAccent = Color(android.graphics.Color.HSVToColor(accentHsv))

        val baseHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(rawAccent, baseHsv)
        baseHsv[1] = baseHsv[1].coerceIn(0.22f, 0.65f)
        baseHsv[2] = 0.22f
        val finalBase = Color(android.graphics.Color.HSVToColor(baseHsv))

        finalAccent to finalBase
    }.getOrElse { null to null }
}

@Composable
private fun SpotifyBottomPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerOverlayContent(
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
    queue: List<StreamMetadata>,
    currentQueueIndex: Int,
    onPlayQueueIndex: (Int) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onChannelClick: (() -> Unit)?,
    onOpenLyrics: (() -> Unit)?,
    onOpenRadio: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var controlsVisible by remember { mutableStateOf(true) }
    var expandDescription by remember { mutableStateOf(false) }

    BackHandler {
        if (isFullscreen) onToggleFullscreen() else onMinimize()
    }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val progressFraction = (playbackState.currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val accentColor = MaterialTheme.colorScheme.primary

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

            if (isResolvingStream || playbackState.isBuffering) {
                CircularProgressIndicator(
                    color = accentColor,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(38.dp)
                )
            }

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
                        Spacer(modifier = Modifier.weight(1f))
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
                        IconButton(onClick = { onSeekBy(-10_000L) }) {
                            Icon(Icons.Rounded.Replay10, stringResource(R.string.cd_rewind_10), tint = Color.White, modifier = Modifier.size(28.dp))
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
                        IconButton(onClick = { onSeekBy(10_000L) }) {
                            Icon(Icons.Rounded.Forward10, stringResource(R.string.cd_forward_10), tint = Color.White, modifier = Modifier.size(28.dp))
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

        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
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
                    }
                }

                item(key = "channel_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (onChannelClick != null && !media.uploaderUrl.isNullOrBlank()) {
                                    Modifier.clickable(onClick = onChannelClick)
                                } else Modifier
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                contentDescription = "Verified",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                item(key = "action_pills") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (media.localFilePath.isNullOrBlank() && onOpenLyrics != null) {
                            item {
                                SlimVideoPill(Icons.Rounded.Lyrics, "Lyrics", onOpenLyrics)
                            }
                        }
                        if (media.localFilePath.isNullOrBlank() && onOpenRadio != null) {
                            item {
                                SlimVideoPill(Icons.Rounded.QueueMusic, "Queue", onOpenRadio)
                            }
                        }
                        if (media.localFilePath.isNullOrBlank()) {
                            item {
                                SlimVideoPill(Icons.Rounded.Download, "MP4", onDownloadClick, accent = true)
                            }
                            item {
                                SlimVideoPill(Icons.Rounded.MusicNote, "M4A", onQuickAudioClick)
                            }
                        }
                        item {
                            SlimVideoPill(
                                icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                label = if (isBookmarked) "Saved" else "Save",
                                onClick = onToggleBookmark
                            )
                        }
                        item {
                            SlimVideoPill(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${media.title}\n${media.sourceUrl}")
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share link"))
                                }
                            )
                        }
                    }
                }

                if (expandDescription && media.description.isNotBlank()) {
                    item(key = "desc") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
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

                if (queue.size > 1) {
                    item(key = "up_next_header") {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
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
                                text = "${queue.size} items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    itemsIndexed(items = queue, key = { idx, item -> "vq_${idx}_${item.id}" }) { index, item ->
                        val isCurrent = index == currentQueueIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                    else Color.Transparent
                                )
                                .clickable { onPlayQueueIndex(index) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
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
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.uploader,
                                    style = MaterialTheme.typography.bodySmall,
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

@Composable
private fun SlimVideoPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    accent: Boolean = false
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = if (accent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
