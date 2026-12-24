package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.EngineStatus
import com.example.data.model.StreamMetadata
import com.example.player.PlayerPlaybackState
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.util.FormatUtils

@Composable
fun BrandWordmark(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.app_name),
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1.0).sp,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun EngineStatusPill(
    status: EngineStatus,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    val (label, dotColor, isLoading, clickable) = when (status) {
        is EngineStatus.Initializing -> Quad("Init", StatusWarningAmber, true, false)
        is EngineStatus.Ready -> Quad(
            if (status.ffmpegReady) "Ready" else "yt-dlp",
            StatusReadyGreen,
            false,
            false
        )
        is EngineStatus.Error -> Quad("Retry", StatusErrorRed, false, true)
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .then(if (clickable) Modifier.clickable(onClick = onRetry) else Modifier)
            .testTag("engine_status_pill"),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when {
                isLoading -> CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.8.dp,
                    color = dotColor
                )
                clickable -> Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = dotColor,
                    modifier = Modifier.size(13.dp)
                )
                else -> Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(pulse)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun VideoResultCard(
    item: StreamMetadata,
    onPlay: () -> Unit,
    onMoreClick: () -> Unit,
    onChannelClick: (() -> Unit)? = null,
    resumeFraction: Float = 0f,
    subtitleOverride: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onPlay)
            .testTag("video_result_card")
    ) {
        // Material 3 Expressive rounded 16:9 media thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = stringResource(R.string.cd_video_thumbnail),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = stringResource(R.string.cd_video_thumbnail),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Expressive pill Duration / LIVE badge
            val durationText = item.durationLabel ?: FormatUtils.formatDuration(item.durationSec)
            if (durationText.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    color = if (item.isLive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Black.copy(alpha = 0.78f)
                    },
                    shape = CircleShape
                ) {
                    Text(
                        text = durationText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // Subtle primary resume bar when continuing watched video
            if (resumeFraction > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.30f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(resumeFraction.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        // Clean expressive metadata row: Avatar | Title + Channel/Views | Overflow menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            val avatarClickModifier = if (onChannelClick != null && !item.uploaderUrl.isNullOrBlank()) {
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onChannelClick)
            } else {
                Modifier
            }
            ChannelAvatar(
                name = item.uploader,
                avatarUrl = item.uploaderAvatarUrl,
                size = 38.dp,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .then(avatarClickModifier)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val meta = subtitleOverride ?: item.metaText ?: buildString {
                    append(item.uploader)
                    val views = FormatUtils.formatViewCount(item.viewCount)
                    if (views.isNotBlank()) {
                        append(" · ")
                        append(views)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isUploaderVerified) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified channel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("video_more_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ChannelAvatar(
    name: String,
    avatarUrl: String?,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    val cleanUrl = avatarUrl?.trim()?.takeIf { it.startsWith("http") }
    if (cleanUrl != null) {
        SubcomposeAsyncImage(
            model = cleanUrl,
            contentDescription = "$name channel logo",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            loading = {
                CreatorInitialAvatarFallback(name = name, size = size)
            },
            error = {
                CreatorInitialAvatarFallback(name = name, size = size)
            }
        )
    } else {
        CreatorInitialAvatarFallback(
            name = name,
            size = size,
            modifier = modifier
        )
    }
}

@Composable
fun CreatorInitialAvatar(
    name: String,
    avatarUrl: String? = null,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    ChannelAvatar(
        name = name,
        avatarUrl = avatarUrl,
        size = size,
        modifier = modifier
    )
}

@Composable
private fun CreatorInitialAvatarFallback(
    name: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        Color(0xFFFF3B5C),
        Color(0xFF3B82F6),
        Color(0xFF10B981),
        Color(0xFFF59E0B),
        Color(0xFF8B5CF6),
        Color(0xFF06B6D4),
        Color(0xFFEC4899)
    )
    val index = (name.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }) % palette.size
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette[index].copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = if (size <= 28.dp) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette[index]
        )
    }
}

@Composable
fun VideoSkeletonCard(modifier: Modifier = Modifier) {
    val shimmerAlpha by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = shimmerAlpha)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(22.dp))
                .background(placeholderColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(placeholderColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(placeholderColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(placeholderColor)
                )
            }
        }
    }
}

@Composable
fun CompactEngineDot(
    status: EngineStatus,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "dotPulse").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "dotPulseAlpha"
    )
    when (status) {
        is EngineStatus.Initializing -> CircularProgressIndicator(
            modifier = modifier.size(10.dp),
            strokeWidth = 1.6.dp,
            color = StatusWarningAmber
        )
        is EngineStatus.Ready -> Box(
            modifier = modifier
                .size(8.dp)
                .alpha(pulse)
                .clip(CircleShape)
                .background(StatusReadyGreen)
        )
        is EngineStatus.Error -> IconButton(
            onClick = onRetry,
            modifier = modifier
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Retry engine",
                tint = StatusErrorRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun EmptyVaultCard(
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_vault),
                contentDescription = stringResource(R.string.cd_empty_illustration),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(20.dp))
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onCtaClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("empty_state_cta")
                ) {
                    Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    media: StreamMetadata,
    playbackState: PlayerPlaybackState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val glassBase = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color(0xFF262834).copy(alpha = 0.78f),
                Color(0xFF14161E).copy(alpha = 0.86f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.84f),
                Color(0xFFF0F2F8).copy(alpha = 0.76f)
            )
        }
    )
    val glassSheen = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
            0.45f to Color.Transparent,
            1f to Color.White.copy(alpha = if (isDark) 0.05f else 0.25f)
        )
    )
    val glassRim = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.White.copy(alpha = if (isDark) 0.34f else 0.90f),
            0.5f to Color.White.copy(alpha = if (isDark) 0.08f else 0.32f),
            1f to Color.White.copy(alpha = if (isDark) 0.18f else 0.60f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.22f)
            )
            .clip(CircleShape)
            .background(glassBase)
            .background(glassSheen)
            .border(BorderStroke(1.dp, glassRim), CircleShape)
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle bottom progress strip clipped cleanly inside the pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = if (isDark) 0.08f else 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(
                            if (media.isAudioOnly) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = if (isDark) 0.20f else 0.65f),
                            shape = CircleShape
                        )
                ) {
                    if (media.isAudioOnly && media.thumbnailUrl.isNullOrBlank()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_audio_disc),
                            contentDescription = stringResource(R.string.cd_audio_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (!media.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = media.thumbnailUrl,
                            contentDescription = stringResource(R.string.cd_video_thumbnail),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = stringResource(R.string.cd_video_thumbnail),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (media.isAudioOnly) "Audio · ${media.uploader}" else media.uploader,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_toggle")
                ) {
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mini_player_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_player),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
