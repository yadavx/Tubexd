package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import com.example.ui.components.AppIcons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.local.UserPlaylist
import com.example.data.model.DownloadStatus
import com.example.data.model.PlayerStyle
import com.example.data.model.RepeatMode
import com.example.data.model.StreamMetadata
import com.example.data.repository.MusicLyricsData
import com.example.player.ActiveAudioOutput
import com.example.player.AudioOutputKind
import com.example.player.EqPreset
import com.example.player.EqualizerState
import com.example.player.PlayerPlaybackState
import com.example.player.observeActiveAudioOutput
import com.example.player.openSystemAudioOutputSwitcher
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.DirectSongDownloadButton
import com.example.ui.components.EqualizerSheet
import com.example.ui.components.PlaybackMode
import com.example.ui.components.SongVideoPlayerArea
import com.example.ui.theme.DefaultCoverPalette
import com.example.ui.theme.DefaultNowPlayingGradient
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalCoverPalette
import com.example.ui.theme.extractNowPlayingGradient
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils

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
    onOpenArtistByName: ((String) -> Unit)? = null,
    onOpenLyrics: (() -> Unit)? = null,
    onOpenRadio: (() -> Unit)? = null,
    playlists: List<UserPlaylist> = emptyList(),
    onAddSongToPlaylist: (String, StreamMetadata) -> Unit = { _, _ -> },
    onCreatePlaylistWithSong: (String, StreamMetadata) -> Unit = { _, _ -> },
    equalizerState: EqualizerState = EqualizerState(),
    audioQualityLabel: String = "High (MAX)",
    playerStyle: PlayerStyle = PlayerStyle.MINIMAL,
    sleepTimerRemainingSec: Long? = null,
    onSelectPlayerStyle: (PlayerStyle) -> Unit = {},
    onSetSleepTimerMinutes: (Int?) -> Unit = {},
    onToggleEqEnabled: (Boolean) -> Unit = {},
    onSelectEqPreset: (EqPreset) -> Unit = {},
    onEqBandLevelChange: (Short, Short) -> Unit = { _, _ -> },
    allDownloads: List<DownloadEntity> = emptyList(),
    playbackMode: PlaybackMode = PlaybackMode.SONG,
    isLoadingVideoMode: Boolean = false,
    onSelectPlaybackMode: (PlaybackMode) -> Unit = {},
    isCollectionQueueActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    SpotifyNowPlayingScreen(
        media = media,
        exoPlayer = exoPlayer,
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
        onQuickAudioClick = onQuickAudioClick,
        onChannelClick = onChannelClick,
        onOpenArtistByName = onOpenArtistByName,
        onPlayQueueIndex = onPlayQueueIndex,
        onMoveQueueItem = onMoveQueueItem,
        onRemoveQueueItem = onRemoveQueueItem,
        onPlayRelatedItem = onPlayRelatedItem,
        onEnqueueNext = onEnqueueNext,
        onLoadMoreRelated = onLoadMoreRelated,
        playlists = playlists,
        onAddSongToPlaylist = onAddSongToPlaylist,
        onCreatePlaylistWithSong = onCreatePlaylistWithSong,
        equalizerState = equalizerState,
        audioQualityLabel = audioQualityLabel,
        playerStyle = playerStyle,
        sleepTimerRemainingSec = sleepTimerRemainingSec,
        onSelectPlayerStyle = onSelectPlayerStyle,
        onSetSleepTimerMinutes = onSetSleepTimerMinutes,
        onToggleEqEnabled = onToggleEqEnabled,
        onSelectEqPreset = onSelectEqPreset,
        onEqBandLevelChange = onEqBandLevelChange,
        allDownloads = allDownloads,
        playbackMode = playbackMode,
        isLoadingVideoMode = isLoadingVideoMode,
        onSelectPlaybackMode = onSelectPlaybackMode,
        isCollectionQueueActive = isCollectionQueueActive,
        modifier = modifier
    )
}

private enum class PlayerSubView {
    NONE,
    QUEUE,
    LYRICS
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpotifyNowPlayingScreen(
    media: StreamMetadata,
    exoPlayer: ExoPlayer,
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
    onQuickAudioClick: () -> Unit,
    onChannelClick: (() -> Unit)?,
    onOpenArtistByName: ((String) -> Unit)?,
    onPlayQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onPlayRelatedItem: (StreamMetadata) -> Unit,
    onEnqueueNext: (StreamMetadata) -> Unit,
    onLoadMoreRelated: () -> Unit,
    playlists: List<UserPlaylist>,
    onAddSongToPlaylist: (String, StreamMetadata) -> Unit,
    onCreatePlaylistWithSong: (String, StreamMetadata) -> Unit,
    equalizerState: EqualizerState,
    audioQualityLabel: String,
    playerStyle: PlayerStyle,
    sleepTimerRemainingSec: Long?,
    onSelectPlayerStyle: (PlayerStyle) -> Unit,
    onSetSleepTimerMinutes: (Int?) -> Unit,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandLevelChange: (Short, Short) -> Unit,
    allDownloads: List<DownloadEntity> = emptyList(),
    playbackMode: PlaybackMode = PlaybackMode.SONG,
    isLoadingVideoMode: Boolean = false,
    onSelectPlaybackMode: (PlaybackMode) -> Unit = {},
    isCollectionQueueActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var activeSubView by remember { mutableStateOf(PlayerSubView.NONE) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showSongInfoSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var playlistPickerTarget by remember { mutableStateOf<StreamMetadata?>(null) }

    val activeOutput by remember(context) {
        observeActiveAudioOutput(context)
    }.collectAsStateWithLifecycle(
        initialValue = ActiveAudioOutput("Phone speaker", AudioOutputKind.SPEAKER)
    )

    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
    }

    BackHandler {
        when {
            playlistPickerTarget != null -> playlistPickerTarget = null
            showSleepTimerSheet -> showSleepTimerSheet = false
            showEqualizerSheet -> showEqualizerSheet = false
            showSongInfoSheet -> showSongInfoSheet = false
            showMoreSheet -> showMoreSheet = false
            activeSubView != PlayerSubView.NONE -> activeSubView = PlayerSubView.NONE
            else -> onMinimize()
        }
    }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.97f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "now_playing_art_scale"
    )

    val hdArtworkUrl = remember(media.thumbnailUrl) { media.thumbnailUrl.toHdArtworkUrl(targetSize = 1080) }
    val palette = LocalCoverPalette.current ?: DefaultCoverPalette
    var coverGradient by remember { mutableStateOf(DefaultNowPlayingGradient) }
    LaunchedEffect(hdArtworkUrl, media.thumbnailUrl) {
        val url = hdArtworkUrl ?: media.thumbnailUrl
        if (!url.isNullOrBlank()) {
            extractNowPlayingGradient(context, url)?.let { coverGradient = it }
        }
    }
    val bgColor = if (activeSubView == PlayerSubView.NONE) {
        coverGradient.bottomColor
    } else {
        MaterialTheme.colorScheme.background
    }
    val onBgColor = MaterialTheme.colorScheme.onBackground
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val mutedInk = MaterialTheme.colorScheme.onSurfaceVariant
    val nowPlayingScrollState = rememberScrollState(initial = 0)
    val dismissOffsetY = remember { Animatable(0f) }
    val overlayScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 120.dp.toPx() } }
    val latestOnMinimize by rememberUpdatedState(onMinimize)
    val hasOpenSheet = playlistPickerTarget != null ||
        showSleepTimerSheet ||
        showEqualizerSheet ||
        showSongInfoSheet ||
        showMoreSheet
    val canSwipeDownAnywhere = activeSubView == PlayerSubView.NONE && !hasOpenSheet

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dismissOffsetY.value
                alpha = (1f - dismissOffsetY.value / 1400f).coerceIn(0.65f, 1f)
            }
            .background(bgColor)
            .pointerInput(canSwipeDownAnywhere) {
                if (!canSwipeDownAnywhere) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var totalDx = 0f
                    var totalDy = 0f
                    var draggingDismiss = false
                    var aborted = false

                    while (!aborted) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            break
                        }
                        val delta = change.positionChange()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        totalDx += delta.x
                        totalDy += delta.y

                        if (!draggingDismiss) {
                            val movedEnough = abs(totalDx) > touchSlop || abs(totalDy) > touchSlop
                            if (movedEnough) {
                                if (abs(totalDx) > abs(totalDy) * 0.9f) {
                                    // Horizontal gesture (e.g. seek bar scrubbing) — yield immediately
                                    aborted = true
                                } else if (totalDy > 0f && nowPlayingScrollState.value == 0) {
                                    draggingDismiss = true
                                    change.consume()
                                    val next = (dismissOffsetY.value + delta.y).coerceAtLeast(0f)
                                    overlayScope.launch { dismissOffsetY.snapTo(next) }
                                } else if (totalDy < 0f) {
                                    // Upward scroll — let ScrollState handle it naturally
                                    aborted = true
                                }
                            }
                        } else {
                            change.consume()
                            val next = (dismissOffsetY.value + delta.y).coerceAtLeast(0f)
                            overlayScope.launch { dismissOffsetY.snapTo(next) }
                        }
                    }

                    if (draggingDismiss) {
                        val vy = velocityTracker.calculateVelocity().y
                        if (dismissOffsetY.value > dismissThresholdPx || vy > 900f) {
                            overlayScope.launch {
                                dismissOffsetY.animateTo(
                                    targetValue = size.height.toFloat().coerceAtLeast(900f),
                                    animationSpec = tween(180)
                                )
                                latestOnMinimize()
                                dismissOffsetY.snapTo(0f)
                            }
                        } else {
                            overlayScope.launch {
                                dismissOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        event.changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            AnimatedContent(
                targetState = activeSubView,
                transitionSpec = {
                    if (targetState == PlayerSubView.QUEUE) {
                        (slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(200))) togetherWith
                            fadeOut(tween(140))
                    } else if (initialState == PlayerSubView.QUEUE) {
                        fadeIn(tween(180)) togetherWith
                            (slideOutVertically(tween(220)) { it / 2 } + fadeOut(tween(180)))
                    } else {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(180))
                    }
                },
                label = "now_playing_subview_switch",
                modifier = Modifier.weight(1f)
            ) { subView ->
                when (subView) {
                    PlayerSubView.NONE -> {
                        MinimalM3NowPlayingContent(
                            media = media,
                            exoPlayer = exoPlayer,
                            hdArtworkUrl = hdArtworkUrl,
                            playbackState = playbackState,
                            isResolvingStream = isResolvingStream,
                            isBookmarked = isBookmarked,
                            isShuffleEnabled = isShuffleEnabled,
                            repeatMode = repeatMode,
                            palette = palette,
                            sleepTimerRemainingSec = sleepTimerRemainingSec,
                            playerStyle = playerStyle,
                            coverGradient = coverGradient,
                            playbackMode = playbackMode,
                            isLoadingVideoMode = isLoadingVideoMode,
                            onSelectPlaybackMode = onSelectPlaybackMode,
                            onMinimize = onMinimize,
                            onOpenSleepTimer = { showSleepTimerSheet = true },
                            onOpenEqualizer = { showEqualizerSheet = true },
                            onOpenLyrics = { activeSubView = PlayerSubView.LYRICS },
                            onOpenMore = { showMoreSheet = true },
                            onOpenQueue = { activeSubView = PlayerSubView.QUEUE },
                            onOpenArtist = {
                                if (onChannelClick != null && media.uploader.isNotBlank()) {
                                    onChannelClick()
                                }
                            },
                            onTogglePlayPause = onTogglePlayPause,
                            onPlayNext = onPlayNext,
                            onPlayPrevious = onPlayPrevious,
                            onSeekTo = onSeekTo,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeatMode = onCycleRepeatMode,
                            onToggleBookmark = onToggleBookmark,
                            onDownloadClick = onDownloadClick,
                            scrollState = nowPlayingScrollState
                        )
                    }

                    PlayerSubView.QUEUE -> {
                        val onCloseQueue = remember { { activeSubView = PlayerSubView.NONE } }
                        val onAddQueueSongToPlaylist = remember { { song: StreamMetadata -> playlistPickerTarget = song } }
                        val onOpenQueueMore = remember { { showMoreSheet = true } }
                        StyledQueueScreen(
                            currentMedia = media,
                            queue = queue,
                            currentIndex = currentQueueIndex,
                            relatedQueue = relatedQueue,
                            isPlaying = playbackState.isPlaying,
                            isBookmarked = isBookmarked,
                            isShuffleEnabled = isShuffleEnabled,
                            repeatMode = repeatMode,
                            autoPlayNext = autoPlayNext,
                            isLoadingRelated = isLoadingRelated,
                            isLoadingMore = isLoadingMoreRelated,
                            hasMore = hasMoreRelated,
                            isCollectionQueueActive = isCollectionQueueActive,
                            queueSourceLabel = queueSourceLabel,
                            palette = palette,
                            onClose = onCloseQueue,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeatMode = onCycleRepeatMode,
                            onToggleAutoPlay = onToggleAutoPlayNext,
                            onToggleBookmark = onToggleBookmark,
                            onPlayQueueIndex = onPlayQueueIndex,
                            onPlayRelatedItem = onPlayRelatedItem,
                            onEnqueueNext = onEnqueueNext,
                            onRemoveQueueItem = onRemoveQueueItem,
                            onLoadMoreRelated = onLoadMoreRelated,
                            onAddToPlaylist = onAddQueueSongToPlaylist,
                            onOpenMore = onOpenQueueMore,
                            modifier = Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        )
                    }

                    PlayerSubView.LYRICS -> {
                        StyledLyricsScreen(
                            media = media,
                            hdArtworkUrl = hdArtworkUrl,
                            playbackState = playbackState,
                            lyricsData = lyricsData,
                            isLoadingLyrics = isLoadingLyrics,
                            palette = palette,
                            onClose = { activeSubView = PlayerSubView.NONE },
                            onOpenQueue = { activeSubView = PlayerSubView.QUEUE },
                            onOpenMore = { showMoreSheet = true },
                            onTogglePlayPause = onTogglePlayPause,
                            onPlayPrevious = onPlayPrevious,
                            onPlayNext = onPlayNext,
                            onSeekTo = onSeekTo,
                            modifier = Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        )
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val primaryActions = buildList<Triple<ImageVector, String, () -> Unit>> {
            add(
                Triple(
                    AppIcons.QueueMusic,
                    "Up Next queue"
                ) {
                    showMoreSheet = false
                    activeSubView = PlayerSubView.QUEUE
                }
            )
            add(
                Triple(
                    AppIcons.PlaylistAdd,
                    "Save to playlist"
                ) {
                    showMoreSheet = false
                    playlistPickerTarget = media
                }
            )
            add(
                Triple(
                    Icons.Rounded.Lyrics,
                    "Synced lyrics"
                ) {
                    showMoreSheet = false
                    activeSubView = PlayerSubView.LYRICS
                }
            )
            add(
                Triple(
                    Icons.Rounded.Tune,
                    "Equalizer"
                ) {
                    showMoreSheet = false
                    showEqualizerSheet = true
                }
            )
            add(
                Triple(
                    Icons.Rounded.Info,
                    "Song Info"
                ) {
                    showMoreSheet = false
                    showSongInfoSheet = true
                }
            )
            if (onChannelClick != null && media.uploader.isNotBlank()) {
                add(
                    Triple(
                        Icons.Rounded.Person,
                        "Go to artist"
                    ) {
                        showMoreSheet = false
                        onChannelClick()
                    }
                )
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = sheetState,
            containerColor = palette.surfaceContainerLow,
            contentColor = onBgColor,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MusicArtwork(
                            url = media.thumbnailUrl,
                            contentDescription = stringResource(R.string.cd_audio_art),
                            maskShape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = media.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = onBgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.uploader,
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    primaryActions.forEachIndexed { idx, (icon, label, action) ->
                        CoverSheetActionRow(
                            icon = icon,
                            label = label,
                            shape = expressiveSheetRowShape(idx, primaryActions.size),
                            containerColor = palette.surfaceContainerHigh,
                            badgeColor = palette.surfaceContainerHighest,
                            iconTint = onBgColor,
                            textColor = onBgColor,
                            onClick = action
                        )
                    }
                }

                val mediaDownload = remember(allDownloads, media.id, media.sourceUrl) {
                    allDownloads.firstOrNull { dl ->
                        (media.sourceUrl.isNotBlank() && dl.videoUrl == media.sourceUrl) ||
                            (media.id.isNotBlank() && dl.videoUrl.contains(media.id)) ||
                            dl.title.equals(media.title, ignoreCase = true)
                    }
                }
                val dlStatus = mediaDownload?.status
                val isDlActive = dlStatus == DownloadStatus.QUEUED.name ||
                    dlStatus == DownloadStatus.DOWNLOADING.name ||
                    dlStatus == DownloadStatus.PROCESSING.name
                val isDlDone = dlStatus == DownloadStatus.COMPLETED.name
                val dlPct = (mediaDownload?.progressPercent ?: 0f).coerceIn(0f, 100f)
                val dlLabel = when {
                    isDlDone -> "Downloaded"
                    isDlActive && dlPct >= 1f -> {
                        val speed = mediaDownload?.speedLabel.orEmpty()
                        if (speed.isNotBlank()) "Downloading… ${dlPct.toInt()}% • $speed"
                        else "Downloading… ${dlPct.toInt()}%"
                    }
                    isDlActive -> "Downloading…"
                    else -> "Download"
                }
                SheetDownloadActionRow(
                    label = dlLabel,
                    isActive = isDlActive,
                    isDone = isDlDone,
                    progressFraction = dlPct / 100f,
                    shape = RoundedCornerShape(22.dp),
                    containerColor = palette.surfaceContainerHigh,
                    badgeColor = palette.surfaceContainerHighest,
                    iconTint = onBgColor,
                    textColor = onBgColor,
                    onClick = {
                        if (!isDlActive) {
                            onQuickAudioClick()
                        }
                    }
                )
            }
        }
    }

    if (showSongInfoSheet) {
        val artistList = remember(media.uploader) { parseArtistNames(media.uploader) }
        SongDetailsSheet(
            media = media,
            durationMs = playbackState.durationMs,
            audioQualityLabel = audioQualityLabel,
            isBookmarked = isBookmarked,
            palette = palette,
            artistList = artistList,
            onToggleBookmark = onToggleBookmark,
            onDownloadClick = onDownloadClick,
            onOpenArtistByName = onOpenArtistByName,
            onChannelClick = onChannelClick,
            onDismiss = { showSongInfoSheet = false }
        )
    }

    if (showEqualizerSheet) {
        EqualizerSheet(
            eqState = equalizerState,
            containerColor = palette.surfaceContainerLow,
            cardColor = palette.surfaceContainerHigh,
            onSurfaceColor = onBgColor,
            mutedTextColor = mutedInk,
            accentColor = primaryColor,
            onAccentColor = onPrimaryColor,
            onToggleEnabled = onToggleEqEnabled,
            onSelectPreset = onSelectEqPreset,
            onBandLevelChange = onEqBandLevelChange,
            onDismiss = { showEqualizerSheet = false }
        )
    }

    playlistPickerTarget?.let { song ->
        AddToPlaylistSheet(
            song = song,
            playlists = playlists,
            containerColor = palette.surfaceContainerLow,
            cardColor = palette.surfaceContainerHigh,
            onSurfaceColor = onBgColor,
            mutedTextColor = mutedInk,
            accentColor = primaryColor,
            onAccentColor = onPrimaryColor,
            onAddToPlaylist = onAddSongToPlaylist,
            onCreatePlaylistWithSong = onCreatePlaylistWithSong,
            onDismiss = { playlistPickerTarget = null }
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            remainingSec = sleepTimerRemainingSec,
            palette = palette,
            onSelectMinutes = onSetSleepTimerMinutes,
            onDismiss = { showSleepTimerSheet = false }
        )
    }
}

private val ARTIST_FEAT_REGEX = Regex("(?i)\\b(feat\\.?|ft\\.?|featuring)\\b")
private val ARTIST_COLLAB_X_REGEX = Regex("\\s+[x×]\\s+")

private fun parseArtistNames(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw
        .replace(ARTIST_FEAT_REGEX, ",")
        .replace(ARTIST_COLLAB_X_REGEX, ",")
        .split(",", "&")
        .map { it.trim().trim('(', ')', '[', ']') }
        .filter { it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true) }
        .distinctBy { it.lowercase() }
}

private fun expressiveSheetRowShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer
        )
        else -> RoundedCornerShape(inner)
    }
}

@Composable
private fun CoverSheetActionRow(
    icon: ImageVector,
    label: String,
    shape: RoundedCornerShape,
    containerColor: Color,
    badgeColor: Color,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}


