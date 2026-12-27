package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.local.UserPlaylist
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
import com.example.ui.theme.DefaultCoverPalette
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalCoverPalette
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
    playerStyle: PlayerStyle = PlayerStyle.EXPRESSIVE,
    sleepTimerRemainingSec: Long? = null,
    onSelectPlayerStyle: (PlayerStyle) -> Unit = {},
    onSetSleepTimerMinutes: (Int?) -> Unit = {},
    onToggleEqEnabled: (Boolean) -> Unit = {},
    onSelectEqPreset: (EqPreset) -> Unit = {},
    onEqBandLevelChange: (Short, Short) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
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
    val bgColor = palette.background
    val onBgColor = palette.onBackground
    val primaryColor = palette.primary
    val onPrimaryColor = palette.onPrimary
    val surfaceColor = palette.surface
    val surfaceVariantColor = palette.surfaceVariant
    val tertiaryColor = palette.tertiary
    val onTertiaryColor = palette.onTertiary
    val mutedInk = onBgColor.copy(alpha = 0.74f)

    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 26.dp else 44.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "play_morph_corner"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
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
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
        ) {
            AnimatedContent(
                targetState = activeSubView,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(180)) },
                label = "now_playing_subview_switch",
                modifier = Modifier.weight(1f)
            ) { subView ->
                when (subView) {
                    PlayerSubView.NONE -> {
                    if (playerStyle == PlayerStyle.EXPRESSIVE) {
                        ExpressiveCookieNowPlayingContent(
                            media = media,
                            hdArtworkUrl = hdArtworkUrl,
                            playbackState = playbackState,
                            isResolvingStream = isResolvingStream,
                            isBookmarked = isBookmarked,
                            isShuffleEnabled = isShuffleEnabled,
                            repeatMode = repeatMode,
                            palette = palette,
                            sleepTimerRemainingSec = sleepTimerRemainingSec,
                            onMinimize = onMinimize,
                            onOpenSleepTimer = { showSleepTimerSheet = true },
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
                            onAddToPlaylist = { playlistPickerTarget = media }
                        )
                    } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top bar matching Pixel Music reference
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = surfaceColor,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onMinimize)
                                    .testTag("player_minimize_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.cd_close_player),
                                        tint = onBgColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Now Playing",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 18.sp
                                ),
                                color = onBgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Full-size centered square cover artwork cleanly below the top bar
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(top = 6.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val artSize = minOf(maxWidth, maxHeight).coerceAtLeast(180.dp)
                            Box(
                                modifier = Modifier
                                    .size(artSize)
                                    .scale(artScale)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(surfaceVariantColor),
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
                                            .background(Color.Black.copy(alpha = 0.28f)),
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
                        }

                        // Plain small floating synced lyrics right below artwork (no pill background, hidden when no lyrics)
                        val syncedPreviewLines = lyricsData.activeSyncedLines
                        AnimatedVisibility(
                            visible = syncedPreviewLines.isNotEmpty(),
                            enter = fadeIn(tween(260)) + expandVertically(tween(260)),
                            exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
                        ) {
                            val activeLyricIndex = remember(playbackState.currentPositionMs, syncedPreviewLines) {
                                syncedPreviewLines.indexOfLast { line ->
                                    playbackState.currentPositionMs >= line.startMillis
                                }.coerceAtLeast(0)
                            }
                            val currentLineText = syncedPreviewLines.getOrNull(activeLyricIndex)?.text.orEmpty()
                            val nextLineText = syncedPreviewLines.getOrNull(activeLyricIndex + 1)?.text.orEmpty()

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeSubView = PlayerSubView.LYRICS
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("player_mini_lyrics_strip"),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = activeLyricIndex to currentLineText,
                                    transitionSpec = {
                                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 2 })
                                            .togetherWith(
                                                fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 }
                                            )
                                    },
                                    label = "mini_lyrics_line_transition"
                                ) { (_, activeText) ->
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = activeText,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                lineHeight = 17.sp
                                            ),
                                            color = primaryColor,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (nextLineText.isNotBlank()) {
                                            Text(
                                                text = nextLineText,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 14.sp
                                                ),
                                                color = onBgColor.copy(alpha = 0.48f),
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!playbackState.errorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            ) {
                                Text(
                                    text = playbackState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Song Title / Artist + Grouped Lyrics & More pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (onChannelClick != null && media.uploader.isNotBlank()) {
                                            Modifier.clickable(onClick = onChannelClick)
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Text(
                                    text = media.title,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 24.sp,
                                        lineHeight = 29.sp
                                    ),
                                    color = onBgColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = media.uploader,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp
                                    ),
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val startShape = RoundedCornerShape(
                                    topStart = 24.dp,
                                    bottomStart = 24.dp,
                                    topEnd = 8.dp,
                                    bottomEnd = 8.dp
                                )
                                val midShape = RoundedCornerShape(8.dp)
                                val moreShape = RoundedCornerShape(
                                    topStart = 8.dp,
                                    bottomStart = 8.dp,
                                    topEnd = 24.dp,
                                    bottomEnd = 24.dp
                                )
                                Surface(
                                    shape = startShape,
                                    color = surfaceColor,
                                    modifier = Modifier.size(width = 48.dp, height = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (media.localFilePath.isNullOrBlank()) {
                                            DirectSongDownloadButton(
                                                metadata = media.copy(isAudioOnly = true),
                                                idleTint = onBgColor,
                                                completedTint = tertiaryColor,
                                                modifier = Modifier.testTag("player_audio_download_button")
                                            )
                                        } else {
                                            IconButton(
                                                onClick = onDownloadClick,
                                                modifier = Modifier.testTag("player_audio_download_button")
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Download,
                                                    contentDescription = "Offline file",
                                                    tint = tertiaryColor,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = midShape,
                                    color = surfaceColor,
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 48.dp)
                                        .clip(midShape)
                                        .clickable {
                                            activeSubView = PlayerSubView.LYRICS
                                        }
                                        .testTag("spotify_tab_lyrics")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lyrics,
                                            contentDescription = "Open synced lyrics",
                                            tint = onBgColor,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = moreShape,
                                    color = surfaceColor,
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 48.dp)
                                        .clip(moreShape)
                                        .clickable { showMoreSheet = true }
                                        .testTag("player_more_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.MoreVert,
                                            contentDescription = "More song options",
                                            tint = onBgColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Expressive wavy seekbar with scrubbing preview
                        var isDraggingSeek by remember { mutableStateOf(false) }
                        var dragProgress by remember { mutableFloatStateOf(0f) }
                        val liveProgress = (playbackState.currentPositionMs.coerceIn(0L, durationMs)).toFloat() / durationMs.toFloat()
                        val displayProgress = if (isDraggingSeek) dragProgress else liveProgress
                        val displayTimeMs = if (isDraggingSeek) {
                            (dragProgress * durationMs).toLong()
                        } else {
                            playbackState.currentPositionMs
                        }

                        WavyProgressSeekBar(
                            progress = displayProgress,
                            isPlaying = playbackState.isPlaying && !isResolvingStream && !playbackState.isBuffering,
                            activeColor = primaryColor,
                            inactiveColor = onBgColor.copy(alpha = 0.22f),
                            onProgressChange = { fraction ->
                                isDraggingSeek = true
                                dragProgress = fraction
                            },
                            onProgressChangeFinished = { fraction ->
                                isDraggingSeek = false
                                onSeekTo((fraction * durationMs).toLong())
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spotify_seek_slider")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Timestamps + Connected Audio Output Device + Equalizer Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatUtils.formatMillis(displayTimeMs),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = onBgColor.copy(alpha = 0.86f)
                            )
                            val outputIcon = when (activeOutput.kind) {
                                AudioOutputKind.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                                AudioOutputKind.WIRED_HEADPHONES -> Icons.Rounded.Headphones
                                AudioOutputKind.USB_AUDIO -> Icons.Rounded.Usb
                                AudioOutputKind.SPEAKER -> Icons.Rounded.Speaker
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable { openSystemAudioOutputSwitcher(context) }
                                        .testTag("player_device_output_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = surfaceColor.copy(alpha = 0.72f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = outputIcon,
                                                contentDescription = "Audio output device",
                                                tint = if (activeOutput.kind != AudioOutputKind.SPEAKER) primaryColor else onBgColor.copy(alpha = 0.80f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = activeOutput.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = onBgColor.copy(alpha = 0.86f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 110.dp)
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable { showEqualizerSheet = true }
                                        .testTag("player_equalizer_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (equalizerState.enabled) primaryColor else surfaceColor.copy(alpha = 0.72f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = "Open Equalizer",
                                                tint = if (equalizerState.enabled) onPrimaryColor else onBgColor.copy(alpha = 0.82f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "EQ",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (equalizerState.enabled) onPrimaryColor else onBgColor.copy(alpha = 0.82f)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = FormatUtils.formatMillis(playbackState.durationMs),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = onBgColor.copy(alpha = 0.86f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Large Playback Controls Row matching Pixel Music reference
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val sideWidth = ((maxWidth - 28.dp) * 0.34f).coerceIn(76.dp, 108.dp)
                            val centerWidth = ((maxWidth - 28.dp) * 0.32f).coerceIn(78.dp, 98.dp)
                            val btnHeight = 84.dp

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = surfaceColor,
                                    modifier = Modifier
                                        .size(width = sideWidth, height = btnHeight)
                                        .clip(CircleShape)
                                        .clickable(onClick = onPlayPrevious)
                                        .testTag("player_previous_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipPrevious,
                                            contentDescription = stringResource(R.string.cd_previous_video),
                                            tint = primaryColor,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(playCorner),
                                    color = primaryColor,
                                    modifier = Modifier
                                        .size(width = centerWidth, height = btnHeight)
                                        .clip(RoundedCornerShape(playCorner))
                                        .clickable(onClick = onTogglePlayPause)
                                        .testTag("player_play_pause_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else AppIcons.PlayArrow,
                                            contentDescription = stringResource(R.string.cd_play_pause),
                                            tint = onPrimaryColor,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = surfaceColor,
                                    modifier = Modifier
                                        .size(width = sideWidth, height = btnHeight)
                                        .clip(CircleShape)
                                        .clickable(onClick = onPlayNext)
                                        .testTag("player_next_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = stringResource(R.string.cd_next_video),
                                            tint = primaryColor,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Bottom Floating Pill Capsule: Shuffle | Repeat | Like | Next Up
                        Surface(
                            shape = CircleShape,
                            color = surfaceColor,
                            modifier = Modifier
                                .padding(bottom = 18.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(5.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val startSegShape = RoundedCornerShape(
                                    topStart = 26.dp,
                                    bottomStart = 26.dp,
                                    topEnd = 8.dp,
                                    bottomEnd = 8.dp
                                )
                                val midSegShape = RoundedCornerShape(8.dp)
                                val endSegShape = RoundedCornerShape(
                                    topStart = 8.dp,
                                    bottomStart = 8.dp,
                                    topEnd = 26.dp,
                                    bottomEnd = 26.dp
                                )

                                SegmentedPillAction(
                                    icon = AppIcons.Shuffle,
                                    contentDescription = "Shuffle",
                                    isActive = isShuffleEnabled,
                                    shape = startSegShape,
                                    activeBg = tertiaryColor,
                                    activeTint = onTertiaryColor,
                                    inactiveBg = surfaceVariantColor,
                                    inactiveTint = onBgColor,
                                    onClick = onToggleShuffle,
                                    modifier = Modifier.testTag("spotify_shuffle_button")
                                )
                                SegmentedPillAction(
                                    icon = if (repeatMode == RepeatMode.ONE) {
                                        Icons.Rounded.RepeatOne
                                    } else {
                                        Icons.Rounded.Repeat
                                    },
                                    contentDescription = "Repeat mode",
                                    isActive = repeatMode != RepeatMode.OFF,
                                    shape = midSegShape,
                                    activeBg = tertiaryColor,
                                    activeTint = onTertiaryColor,
                                    inactiveBg = surfaceVariantColor,
                                    inactiveTint = onBgColor,
                                    onClick = onCycleRepeatMode,
                                    modifier = Modifier.testTag("spotify_repeat_button")
                                )
                                SegmentedPillAction(
                                    icon = if (isBookmarked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = stringResource(R.string.cd_bookmark),
                                    isActive = isBookmarked,
                                    shape = midSegShape,
                                    activeBg = tertiaryColor,
                                    activeTint = onTertiaryColor,
                                    inactiveBg = surfaceVariantColor,
                                    inactiveTint = onBgColor,
                                    onClick = onToggleBookmark,
                                    modifier = Modifier.testTag("player_audio_bookmark_button")
                                )
                                SegmentedPillAction(
                                    icon = AppIcons.QueueMusic,
                                    contentDescription = "Open Up Next queue",
                                    isActive = false,
                                    shape = endSegShape,
                                    activeBg = tertiaryColor,
                                    activeTint = onTertiaryColor,
                                    inactiveBg = surfaceVariantColor,
                                    inactiveTint = onBgColor,
                                    onClick = {
                                        activeSubView = PlayerSubView.QUEUE
                                    },
                                    modifier = Modifier.testTag("spotify_open_queue_bottom")
                                )
                            }
                        }
                    }
                    }
                    }

                    PlayerSubView.QUEUE -> {
                        // Dedicated Up Next Queue Screen (Song list only, no Lyrics tab switcher)
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { activeSubView = PlayerSubView.NONE },
                                    modifier = Modifier.testTag("spotify_close_panel")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(surfaceColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Back to Now Playing",
                                            tint = onBgColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Up next",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = onBgColor
                                    )
                                    if (queue.isNotEmpty()) {
                                        Text(
                                            text = if (queue.size == 1) "1 song in queue" else "${queue.size} songs in queue",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mutedInk
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onToggleShuffle,
                                    modifier = Modifier.testTag("queue_header_shuffle")
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Shuffle,
                                        contentDescription = "Shuffle queue",
                                        tint = if (isShuffleEnabled) primaryColor else mutedInk,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onCycleRepeatMode,
                                    modifier = Modifier.testTag("queue_header_repeat")
                                ) {
                                    Icon(
                                        imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        contentDescription = "Repeat mode",
                                        tint = if (repeatMode != RepeatMode.OFF) primaryColor else mutedInk,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            YtMusicUpNextTab(
                                queue = queue,
                                currentIndex = currentQueueIndex,
                                autoPlay = autoPlayNext,
                                queueSourceLabel = queueSourceLabel,
                                relatedQueue = relatedQueue,
                                isLoadingRelated = isLoadingRelated,
                                isLoadingMore = isLoadingMoreRelated,
                                hasMore = hasMoreRelated,
                                relatedError = relatedError,
                                accentColor = primaryColor,
                                onAccentColor = onPrimaryColor,
                                onSurfaceColor = onBgColor,
                                mutedTextColor = mutedInk,
                                surfaceCardColor = palette.surfaceContainerHigh,
                                activeCardColor = palette.primaryContainer,
                                activeTextColor = palette.onPrimaryContainer,
                                draggingCardColor = palette.secondaryContainer,
                                onToggleAutoPlay = onToggleAutoPlayNext,
                                onPlayIndex = onPlayQueueIndex,
                                onMoveItem = onMoveQueueItem,
                                onRemoveItem = onRemoveQueueItem,
                                onPlayRelatedItem = onPlayRelatedItem,
                                onEnqueueNext = onEnqueueNext,
                                onLoadMore = onLoadMoreRelated,
                                onAddToPlaylist = { song -> playlistPickerTarget = song }
                            )
                        }
                    }

                    PlayerSubView.LYRICS -> {
                        // Dedicated Full-Screen Animated Glowing Lyrics Screen with Mini Controls
                        val ambientGlowAnim = remember { androidx.compose.animation.core.Animatable(0.20f) }
                        LaunchedEffect(playbackState.isPlaying) {
                            if (playbackState.isPlaying) {
                                while (true) {
                                    ambientGlowAnim.animateTo(
                                        targetValue = 0.36f,
                                        animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
                                    )
                                    ambientGlowAnim.animateTo(
                                        targetValue = 0.20f,
                                        animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
                                    )
                                }
                            }
                        }
                        val liveGlowAlpha = if (playbackState.isPlaying) ambientGlowAnim.value else 0.14f

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to primaryColor.copy(alpha = liveGlowAlpha * 0.65f),
                                        0.38f to bgColor,
                                        0.76f to bgColor,
                                        1.0f to primaryColor.copy(alpha = liveGlowAlpha * 0.55f)
                                    )
                                )
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Lyrics Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { activeSubView = PlayerSubView.NONE },
                                        modifier = Modifier.testTag("lyrics_screen_back")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(surfaceColor.copy(alpha = 0.85f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Back to Now Playing",
                                                tint = onBgColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AsyncImage(
                                        model = hdArtworkUrl,
                                        contentDescription = media.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(surfaceColor)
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (playbackState.isPlaying) primaryColor else mutedInk
                                                    )
                                            )
                                            Text(
                                                text = media.uploader.ifBlank { "Lyrics" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mutedInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = primaryColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "LYRICS",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                            color = primaryColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // Scrolling Glowing Lyrics Area
                                YtMusicLyricsTab(
                                    lyricsData = lyricsData,
                                    isLoadingLyrics = isLoadingLyrics,
                                    currentPositionMs = playbackState.currentPositionMs,
                                    accentColor = primaryColor,
                                    onSurfaceColor = onBgColor,
                                    mutedTextColor = mutedInk,
                                    onSeekTo = onSeekTo,
                                    isPlaying = playbackState.isPlaying,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )

                                // Pinned Glowing Mini Song Control Bar
                                val miniProgress = (playbackState.currentPositionMs.coerceIn(0L, durationMs)).toFloat() / durationMs.toFloat()
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = surfaceColor.copy(alpha = 0.90f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = 1.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                primaryColor.copy(alpha = liveGlowAlpha * 1.4f),
                                                primaryColor.copy(alpha = 0.12f),
                                                primaryColor.copy(alpha = liveGlowAlpha * 1.2f)
                                            )
                                        )
                                    ),
                                    shadowElevation = 10.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("lyrics_glowing_mini_controls")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Mini progress track + timestamps
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(onBgColor.copy(alpha = 0.14f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(miniProgress.coerceIn(0f, 1f))
                                                        .height(4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                listOf(
                                                                    primaryColor.copy(alpha = 0.78f),
                                                                    primaryColor
                                                                )
                                                            )
                                                        )
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = FormatUtils.formatMillis(playbackState.currentPositionMs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = mutedInk
                                                )
                                                Text(
                                                    text = FormatUtils.formatMillis(durationMs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = mutedInk
                                                )
                                            }
                                        }

                                        // Mini Transport Controls with glowing Play/Pause halo
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = onPlayPrevious,
                                                modifier = Modifier.testTag("lyrics_mini_prev")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SkipPrevious,
                                                    contentDescription = "Previous song",
                                                    tint = onBgColor,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }

                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(64.dp)
                                            ) {
                                                // Animated glowing halo behind play/pause
                                                Box(
                                                    modifier = Modifier
                                                        .size(62.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.radialGradient(
                                                                listOf(
                                                                    primaryColor.copy(alpha = liveGlowAlpha * 1.45f),
                                                                    Color.Transparent
                                                                )
                                                            )
                                                        )
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = primaryColor,
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(CircleShape)
                                                        .clickable(onClick = onTogglePlayPause)
                                                        .testTag("lyrics_mini_play_pause")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else AppIcons.PlayArrow,
                                                            contentDescription = stringResource(R.string.cd_play_pause),
                                                            tint = onPrimaryColor,
                                                            modifier = Modifier.size(28.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = onPlayNext,
                                                modifier = Modifier.testTag("lyrics_mini_next")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SkipNext,
                                                    contentDescription = "Next song",
                                                    tint = onBgColor,
                                                    modifier = Modifier.size(30.dp)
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
                    Icons.Rounded.Fullscreen,
                    if (playerStyle == PlayerStyle.EXPRESSIVE) {
                        "Switch to Classic style"
                    } else {
                        "Switch to Expressive style"
                    }
                ) {
                    showMoreSheet = false
                    val next = if (playerStyle == PlayerStyle.EXPRESSIVE) {
                        PlayerStyle.CLASSIC
                    } else {
                        PlayerStyle.EXPRESSIVE
                    }
                    onSelectPlayerStyle(next)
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
                        val isHighlight = idx == 0
                        CoverSheetActionRow(
                            icon = icon,
                            label = label,
                            shape = expressiveSheetRowShape(idx, primaryActions.size),
                            containerColor = if (isHighlight) palette.primaryContainer else palette.surfaceContainerHigh,
                            badgeColor = if (isHighlight) primaryColor else palette.surfaceContainerHighest,
                            iconTint = if (isHighlight) onPrimaryColor else primaryColor,
                            textColor = if (isHighlight) palette.onPrimaryContainer else onBgColor,
                            onClick = action
                        )
                    }
                }

                CoverSheetActionRow(
                    icon = AppIcons.Download,
                    label = "Download",
                    shape = RoundedCornerShape(22.dp),
                    containerColor = palette.tertiaryContainer,
                    badgeColor = tertiaryColor,
                    iconTint = onTertiaryColor,
                    textColor = palette.onTertiaryContainer,
                    onClick = {
                        showMoreSheet = false
                        onQuickAudioClick()
                    }
                )
            }
        }
    }

    if (showSongInfoSheet) {
        val infoSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val artistList = remember(media.uploader) { parseArtistNames(media.uploader) }
        val detailRows = remember(media, playbackState.durationMs, audioQualityLabel) {
            buildList<Pair<String, String>> {
                if (media.uploader.isNotBlank()) add("Uploader / Channel" to media.uploader)
                add(
                    "Quality" to if (!media.localFilePath.isNullOrBlank()) {
                        "Offline Audio • M4A"
                    } else if (media.isAudioOnly) {
                        "$audioQualityLabel • M4A Audio"
                    } else {
                        "$audioQualityLabel • Stream"
                    }
                )
                val durText = FormatUtils.formatMillis(
                    playbackState.durationMs.takeIf { it > 0L } ?: (media.durationSec * 1000L)
                ).takeIf { playbackState.durationMs > 0L || media.durationSec > 0L }
                if (!durText.isNullOrBlank()) add("Duration" to durText)
                if (media.viewCount > 0L) add("Views" to FormatUtils.formatViewCount(media.viewCount))
                if (!media.metaText.isNullOrBlank()) add("Album / Info" to media.metaText)
                if (!media.fileSizeLabel.isNullOrBlank()) add("File Size" to media.fileSizeLabel)
                if (!media.extractor.isNullOrBlank()) add("Source" to media.extractor)
                if (media.id.isNotBlank()) add("Track ID" to media.id)
                if (media.isLive) add("Stream Type" to "Live broadcast")
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showSongInfoSheet = false },
            sheetState = infoSheetState,
            containerColor = palette.surfaceContainerLow,
            contentColor = onBgColor,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Song Info",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = onBgColor,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MusicArtwork(
                            url = media.thumbnailUrl,
                            contentDescription = stringResource(R.string.cd_audio_art),
                            maskShape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = media.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = onBgColor,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = media.uploader,
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val badgeBits = listOfNotNull(
                                FormatUtils.formatMillis(playbackState.durationMs).takeIf { playbackState.durationMs > 0L },
                                if (!media.localFilePath.isNullOrBlank()) "Offline M4A" else audioQualityLabel
                            ).joinToString(" · ")
                            Text(
                                text = badgeBits,
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (detailRows.isNotEmpty()) {
                    Text(
                        text = "Details",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = mutedInk,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        detailRows.forEachIndexed { idx, (label, value) ->
                            val rowShape = expressiveSheetRowShape(idx, detailRows.size)
                            Surface(
                                shape = rowShape,
                                color = palette.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mutedInk,
                                        modifier = Modifier.width(120.dp)
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onBgColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (media.description.isNotBlank()) {
                    Text(
                        text = "Caption / Description",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = mutedInk,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = media.description.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = onBgColor.copy(alpha = 0.88f),
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (artistList.isNotEmpty()) {
                    Text(
                        text = if (artistList.size == 1) "Artist" else "Artists (${artistList.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = mutedInk,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    // Start-to-end M3 Expressive grouped rounding; tap opens artist profile
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        artistList.forEachIndexed { idx, artistName ->
                            val rowShape = expressiveSheetRowShape(idx, artistList.size)
                            Surface(
                                shape = rowShape,
                                color = palette.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .clickable {
                                        showSongInfoSheet = false
                                        if (onOpenArtistByName != null) {
                                            onOpenArtistByName(artistName)
                                        } else {
                                            onChannelClick?.invoke()
                                        }
                                    }
                                    .testTag("song_info_artist_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(palette.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = palette.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artistName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = onBgColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap to view profile",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mutedInk
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Open $artistName profile",
                                        tint = mutedInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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

@Composable
private fun SegmentedPillAction(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    shape: Shape,
    activeBg: Color,
    activeTint: Color,
    inactiveBg: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (isActive) activeBg else inactiveBg,
        animationSpec = tween(220),
        label = "seg_bg"
    )
    val tint by animateColorAsState(
        targetValue = if (isActive) activeTint else inactiveTint,
        animationSpec = tween(220),
        label = "seg_tint"
    )
    Surface(
        shape = shape,
        color = bg,
        modifier = modifier
            .size(width = 82.dp, height = 50.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
private fun WavyProgressSeekBar(
    progress: Float,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    var lastDragFraction by remember { mutableFloatStateOf(clampedProgress) }
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.28f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "seekbar_thumb_scale"
    )

    Canvas(
        modifier = modifier
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onProgressChangeFinished(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        lastDragFraction = frac
                        onProgressChange(frac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        lastDragFraction = frac
                        onProgressChange(frac)
                    },
                    onDragEnd = {
                        isDragging = false
                        onProgressChangeFinished(lastDragFraction)
                    },
                    onDragCancel = {
                        isDragging = false
                        onProgressChangeFinished(lastDragFraction)
                    }
                )
            }
    ) {
        val centerY = size.height / 2f
        val baseThumbRadius = 7.5.dp.toPx()
        val thumbRadius = baseThumbRadius * thumbScale
        val usableStart = baseThumbRadius
        val usableEnd = size.width - baseThumbRadius
        val usableWidth = (usableEnd - usableStart).coerceAtLeast(1f)
        val thumbX = usableStart + usableWidth * clampedProgress
        val trackStroke = 4.5.dp.toPx()

        // Normal full inactive straight track
        drawLine(
            color = inactiveColor,
            start = Offset(usableStart, centerY),
            end = Offset(usableEnd, centerY),
            strokeWidth = trackStroke,
            cap = StrokeCap.Round
        )

        // Clean active straight track
        if (thumbX > usableStart + 1f) {
            drawLine(
                color = activeColor,
                start = Offset(usableStart, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )
        }

        // Subtle outer glow ring on running circular thumb when playing or scrubbing
        if (isPlaying || isDragging) {
            drawCircle(
                color = activeColor.copy(alpha = if (isDragging) 0.28f else 0.16f),
                radius = thumbRadius + 4.dp.toPx(),
                center = Offset(thumbX, centerY)
            )
        }

        // Crisp running circular thumb
        drawCircle(
            color = activeColor,
            radius = thumbRadius,
            center = Offset(thumbX, centerY)
        )
    }
}


