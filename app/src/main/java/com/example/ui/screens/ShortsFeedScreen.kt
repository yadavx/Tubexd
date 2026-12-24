package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StreamMetadata
import com.example.ui.components.CreatorInitialAvatar
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShortsFeedScreen(
    shorts: List<StreamMetadata>,
    isLoading: Boolean,
    errorMessage: String?,
    bookmarkedUrls: Set<String>,
    bottomContentPadding: PaddingValues,
    resolveStreamUrl: suspend (String) -> Result<String>,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit = {},
    onDownloadClick: (StreamMetadata) -> Unit,
    onQuickAudioClick: (StreamMetadata) -> Unit,
    onToggleBookmark: (StreamMetadata) -> Unit,
    onChannelClick: (StreamMetadata) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var autoAdvance by remember { mutableStateOf(true) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when {
            isLoading && shorts.isEmpty() -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Loading Shorts...",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            shorts.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = CircleShape,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = errorMessage ?: "No Shorts available right now",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("shorts_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            else -> {
                val pagerState = rememberPagerState(pageCount = { shorts.size })
                val scope = rememberCoroutineScope()

                LaunchedEffect(pagerState.currentPage, shorts.size) {
                    if (shorts.isNotEmpty() && pagerState.currentPage >= shorts.size - 3) {
                        onLoadMore()
                    }
                }

                VerticalPager(
                    state = pagerState,
                    beyondViewportPageCount = 0,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("shorts_vertical_pager")
                ) { page ->
                    val shortItem = shorts[page]
                    val isCurrentPage = pagerState.currentPage == page

                    ShortPlayerPage(
                        video = shortItem,
                        isActive = isCurrentPage,
                        isBookmarked = bookmarkedUrls.contains(shortItem.sourceUrl),
                        autoAdvance = autoAdvance,
                        bottomPadding = bottomContentPadding.calculateBottomPadding(),
                        resolveStreamUrl = resolveStreamUrl,
                        onVideoEnded = {
                            if (autoAdvance && page + 1 < shorts.size) {
                                scope.launch {
                                    pagerState.animateScrollToPage(page + 1)
                                }
                            }
                        },
                        onDownloadClick = { onDownloadClick(shortItem) },
                        onQuickAudioClick = { onQuickAudioClick(shortItem) },
                        onToggleBookmark = { onToggleBookmark(shortItem) },
                        onChannelClick = { onChannelClick(shortItem) },
                        onToggleAutoAdvance = { autoAdvance = !autoAdvance }
                    )
                }

                // Minimal Top Header Overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.58f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Shorts",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${shorts.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("shorts_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh Shorts",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ShortPlayerPage(
    video: StreamMetadata,
    isActive: Boolean,
    isBookmarked: Boolean,
    autoAdvance: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    resolveStreamUrl: suspend (String) -> Result<String>,
    onVideoEnded: () -> Unit,
    onDownloadClick: () -> Unit,
    onQuickAudioClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onChannelClick: () -> Unit,
    onToggleAutoAdvance: () -> Unit
) {
    val context = LocalContext.current
    val currentOnVideoEnded by rememberUpdatedState(onVideoEnded)
    val currentAutoAdvance by rememberUpdatedState(autoAdvance)

    var resolvedUrl by remember(video.sourceUrl) { mutableStateOf<String?>(null) }
    var isResolving by remember(video.sourceUrl) { mutableStateOf(false) }
    var resolveError by remember(video.sourceUrl) { mutableStateOf<String?>(null) }
    var isPlaying by remember(video.sourceUrl) { mutableStateOf(false) }
    var isBuffering by remember(video.sourceUrl) { mutableStateOf(false) }
    var showTapIcon by remember { mutableStateOf(false) }
    var progressFraction by remember(video.sourceUrl) { mutableFloatStateOf(0f) }

    val exoPlayer = remember(video.id, isActive) {
        if (isActive) {
            ExoPlayer.Builder(context.applicationContext)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    true
                )
                .setHandleAudioBecomingNoisy(true)
                .build()
        } else {
            null
        }
    }

    // Properly release player when leaving page or composable
    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) {
                    if (currentAutoAdvance) {
                        currentOnVideoEnded()
                    } else {
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                resolveError = "Stream unavailable — swipe or download"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Lazily resolve direct playable stream URL when page becomes active
    LaunchedEffect(isActive, video.sourceUrl, exoPlayer) {
        if (!isActive || exoPlayer == null) {
            exoPlayer?.pause()
            return@LaunchedEffect
        }
        if (resolvedUrl == null && !isResolving) {
            isResolving = true
            resolveError = null
            val result = resolveStreamUrl(video.sourceUrl)
            isResolving = false
            result.fold(
                onSuccess = { directUrl ->
                    resolvedUrl = directUrl
                    exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(directUrl)))
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                },
                onFailure = {
                    resolveError = "Unable to stream this Short"
                }
            )
        } else if (resolvedUrl != null) {
            exoPlayer.playWhenReady = true
        }
    }

    // Track reel progress bar smoothly while active
    LaunchedEffect(isActive, isPlaying, exoPlayer) {
        while (isActive && isPlaying && exoPlayer != null) {
            val dur = exoPlayer.duration
            if (dur > 0L) {
                progressFraction = (exoPlayer.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            }
            delay(200L)
        }
    }

    // Auto-hide tap indicator
    LaunchedEffect(showTapIcon) {
        if (showTapIcon) {
            delay(700L)
            showTapIcon = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (exoPlayer != null && resolvedUrl != null) {
                    if (exoPlayer.isPlaying) {
                        exoPlayer.pause()
                    } else {
                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                        }
                        exoPlayer.play()
                    }
                    showTapIcon = true
                }
            }
    ) {
        // Poster Thumbnail underneath video surface
        if (!video.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = stringResource(R.string.cd_video_thumbnail),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Video Surface
        if (exoPlayer != null && resolvedUrl != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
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
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.72f),
                            Color.Black.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Loading / Buffering spinner
        if (isActive && (isResolving || isBuffering) && resolveError == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.Center)
            )
        }

        // Transient Play / Pause tap badge
        AnimatedVisibility(
            visible = showTapIcon,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = CircleShape,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        // Error pill if stream cannot resolve
        if (resolveError != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = resolveError.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Bottom overlay: Metadata on left + Action Rail on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 8.dp,
                    bottom = bottomPadding + 16.dp
                ),
            verticalAlignment = Alignment.Bottom
        ) {
            // Creator + Title info
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (!video.uploaderUrl.isNullOrBlank()) {
                                Modifier.clickable(onClick = onChannelClick)
                            } else Modifier
                        )
                ) {
                    CreatorInitialAvatar(
                        name = video.uploader,
                        avatarUrl = video.uploaderAvatarUrl
                    )
                    Column {
                        Text(
                            text = video.uploader,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            val views = FormatUtils.formatViewCount(video.viewCount)
                            if (views.isNotBlank()) append(views)
                            val dur = video.durationLabel ?: FormatUtils.formatDuration(video.durationSec)
                            if (dur.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(dur)
                            }
                        }
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Right floating action rail
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShortsActionItem(
                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    label = if (isBookmarked) "Saved" else "Save",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else Color.White,
                    contentDescription = stringResource(R.string.cd_bookmark),
                    testTag = "shorts_bookmark_button",
                    onClick = onToggleBookmark
                )
                ShortsActionItem(
                    icon = Icons.Rounded.Download,
                    label = "MP4",
                    tint = Color.White,
                    contentDescription = stringResource(R.string.cd_download_media),
                    testTag = "shorts_download_mp4_button",
                    onClick = onDownloadClick
                )
                ShortsActionItem(
                    icon = Icons.Rounded.MusicNote,
                    label = "MP3",
                    tint = MaterialTheme.colorScheme.tertiary,
                    contentDescription = stringResource(R.string.cd_save_mp3),
                    testTag = "shorts_download_mp3_button",
                    onClick = onQuickAudioClick
                )
                ShortsActionItem(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    tint = Color.White,
                    contentDescription = stringResource(R.string.cd_share),
                    testTag = "shorts_share_button",
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${video.title}\n${video.sourceUrl}")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Short"))
                    }
                )
                ShortsActionItem(
                    icon = if (autoAdvance) Icons.Rounded.SkipNext else Icons.Rounded.RepeatOne,
                    label = if (autoAdvance) "Auto" else "Loop",
                    tint = if (autoAdvance) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.8f),
                    contentDescription = stringResource(R.string.cd_auto_next),
                    testTag = "shorts_auto_next_button",
                    onClick = onToggleAutoAdvance
                )
            }
        }

        // Thin playback progress bar at bottom edge above nav bar
        LinearProgressIndicator(
            progress = { progressFraction },
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.White.copy(alpha = 0.24f),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding)
                .height(2.5.dp)
        )
    }
}

@Composable
private fun ShortsActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp))
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.42f), CircleShape)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
