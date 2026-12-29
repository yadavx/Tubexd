package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.data.model.StreamMetadata
import com.example.player.PlayerPlaybackState
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.toHdArtworkUrl
import com.example.util.FormatUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
                    imageVector = AppIcons.MoreVert,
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
    onPlayNext: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val isRunning = playbackState.isPlaying && !playbackState.isBuffering

    // Smoothly rotating circular artwork that pauses cleanly in place
    val rotationAnim = remember { Animatable(0f) }
    LaunchedEffect(media.id) {
        rotationAnim.snapTo(0f)
    }
    LaunchedEffect(isRunning, media.id) {
        if (isRunning) {
            while (true) {
                val start = rotationAnim.value % 360f
                rotationAnim.snapTo(start)
                rotationAnim.animateTo(
                    targetValue = start + 360f,
                    animationSpec = tween(durationMillis = 14000, easing = LinearEasing)
                )
            }
        }
    }

    // Animated circular wavy seek ring phase (runs only while actively playing)
    val wavePhaseAnim = remember { Animatable(0f) }
    LaunchedEffect(isRunning) {
        if (isRunning) {
            val twoPi = (2.0 * PI).toFloat()
            while (true) {
                wavePhaseAnim.snapTo(0f)
                wavePhaseAnim.animateTo(
                    targetValue = twoPi,
                    animationSpec = tween(durationMillis = 1600, easing = LinearEasing)
                )
            }
        }
    }
    val wavePhase = wavePhaseAnim.value
    val waveAmpFactor by animateFloatAsState(
        targetValue = if (isRunning) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "mini_ring_amp"
    )

    // Expressive morphing Play/Pause shape (rounded square when playing ↔ circle when paused)
    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 12.dp else 21.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "mini_play_morph_corner"
    )

    val activeRingColor = MaterialTheme.colorScheme.primary
    val inactiveRingColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f)
    val hazeState = LocalHazeState.current
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current && hazeState != null
    val themeBg = MaterialTheme.colorScheme.background
    val miniBaseSurface = MaterialTheme.colorScheme.surfaceContainer
    val isLightBg = themeBg.luminance() > 0.5f
    val miniGlassTint = miniBaseSurface.copy(alpha = 0.62f)
    val miniFallbackTint = liquidGlassFrostedSurfaceColor(miniBaseSurface)
    val miniGlassBorder = if (liquidGlassEnabled) liquidGlassBorder(isLightBg) else null
    val miniShape = if (liquidGlassEnabled) RoundedCornerShape(32.dp) else CircleShape
    val miniGlassStyle = rememberLiquidGlassStyle(
        shape = RoundedCornerShape(32.dp),
        tintColor = miniGlassTint,
        backgroundColor = themeBg,
        specularIntensity = 0.55f
    )
    val titleColor = if (liquidGlassEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer
    val subtitleColor = if (liquidGlassEnabled) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .liquidGlass(
                hazeState = hazeState,
                style = miniGlassStyle,
                enabled = liquidGlassEnabled,
                shape = RoundedCornerShape(32.dp),
                fallbackTint = miniFallbackTint
            )
            .liquidGlassReflectionSheen(
                enabled = liquidGlassEnabled,
                isLightBackground = isLightBg
            )
            .clip(miniShape)
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
        color = if (liquidGlassEnabled) Color.Transparent else MaterialTheme.colorScheme.primaryContainer,
        border = miniGlassBorder,
        tonalElevation = if (liquidGlassEnabled) 0.dp else 3.dp,
        shadowElevation = if (liquidGlassEnabled) 0.dp else 6.dp,
        shape = miniShape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular rotating artwork wrapped inside an animated wavy progress ring
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.6.dp.toPx()
                    val baseRadius = (size.minDimension / 2f) - 2.6.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Subtle full background ring
                    drawCircle(
                        color = inactiveRingColor,
                        radius = baseRadius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )

                    // Active clockwise wavy progress arc starting at 12 o'clock (-90°)
                    val sweepDeg = (progress.coerceIn(0f, 1f) * 360f).coerceAtLeast(if (isRunning) 18f else 0f)
                    if (sweepDeg > 1f) {
                        val path = Path()
                        val startRad = -PI / 2.0
                        val sweepRad = sweepDeg * (PI / 180.0)
                        val segments = (sweepDeg * 0.8f).toInt().coerceIn(16, 180)
                        val waveCount = 10.0
                        val maxAmp = 1.6.dp.toPx() * waveAmpFactor

                        for (i in 0..segments) {
                            val t = i.toDouble() / segments.toDouble()
                            val angle = startRad + sweepRad * t
                            val r = baseRadius + (sin(angle * waveCount - wavePhase) * maxAmp).toFloat()
                            val x = center.x + (cos(angle) * r).toFloat()
                            val y = center.y + (sin(angle) * r).toFloat()
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = activeRingColor,
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer { rotationZ = rotationAnim.value }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    val hdThumb = media.thumbnailUrl.toHdArtworkUrl(targetSize = 256)
                    if (!hdThumb.isNullOrBlank()) {
                        AsyncImage(
                            model = hdThumb,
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
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.uploader,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (liquidGlassEnabled) FontWeight.Medium else FontWeight.Normal,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Morphing rounded-square Play/Pause button (48.dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("mini_player_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(playCorner),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else AppIcons.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Next track button (48.dp touch target with expressive tonal badge)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onPlayNext)
                    .testTag("mini_player_next"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_video),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Add to playlist (+) button replacing remove icon (48.dp touch target)
            IconButton(
                onClick = onAddToPlaylist,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mini_player_add_playlist")
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = "Add to playlist",
                    tint = titleColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

