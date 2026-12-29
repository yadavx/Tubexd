package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass

/**
 * Ambient HazeState capturing scrollable screen content behind floating Liquid Glass bars
 * (used exclusively on the Mini Player, Bottom Navigation Bar, and detached Search button).
 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Global toggle controlled from Settings -> Appearance -> Liquid Glass.
 */
val LocalLiquidGlassEnabled = compositionLocalOf { false }

private val FullLiquidGlassBlurStyle = HazeBlurStyle {
    blurRadius(32.dp)
    noiseFactor(0.06f)
}

/**
 * Builds a memoized Haze 2.1 [GlassStyle] using an opaque [backgroundColor] combined with
 * a heavy frosted [tintColor] at full opacity and a gentle specular highlight so sharp content
 * scrolling behind the bar is cleanly obscured while keeping true frosted-glass depth.
 */
@Composable
fun rememberLiquidGlassStyle(
    shape: RoundedCornerShape = CircleShape,
    tintColor: Color,
    backgroundColor: Color = Color.Unspecified,
    specularIntensity: Float = 0.55f
): GlassStyle {
    val resolvedBg = if (backgroundColor == Color.Unspecified) {
        MaterialTheme.colorScheme.background
    } else {
        backgroundColor
    }
    return remember(shape, tintColor, resolvedBg, specularIntensity) {
        GlassStyle.regular.then {
            shape(shape)
            backgroundColor(resolvedBg)
            tint(tintColor)
            alpha(1f)
            specularIntensity(specularIntensity)
        }
    }
}

/**
 * Translucent glass tint color helper for fallback rendering on Android 12 and below.
 */
@Composable
fun liquidGlassFrostedSurfaceColor(baseColor: Color): Color {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return baseColor.copy(alpha = if (isLight) 0.78f else 0.74f)
}

/**
 * Subtle reflective specular glass rim framing floating Liquid Glass pills.
 */
@Composable
fun liquidGlassBorder(
    isLightBackground: Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f
): BorderStroke {
    val brush = remember(isLightBackground) {
        if (isLightBackground) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.42f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.22f)
                )
            )
        }
    }
    return remember(brush) { BorderStroke(1.dp, brush) }
}

/**
 * Subtle curved top-left internal light reflection sheen giving floating glass pills depth
 * without washing out foreground text or icons.
 */
fun Modifier.liquidGlassReflectionSheen(
    enabled: Boolean,
    isLightBackground: Boolean
): Modifier {
    if (!enabled) return this
    return this.drawWithContent {
        drawContent()
        val topAlpha = if (isLightBackground) 0.14f else 0.10f
        val botAlpha = if (isLightBackground) 0.04f else 0.03f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = topAlpha),
                    Color.Transparent,
                    Color.White.copy(alpha = botAlpha)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
    }
}

/**
 * Applies hardware-accelerated Haze Liquid Glass (opaque frosted backdrop + specular highlight)
 * when [enabled] is true and a valid [hazeState] is provided. Falls back to real Haze 32.dp blur
 * with a frosted tint on Android 12 and below so the backdrop is always softly blurred.
 */
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    style: GlassStyle,
    enabled: Boolean,
    shape: RoundedCornerShape = CircleShape,
    fallbackTint: Color = Color.Unspecified
): Modifier {
    if (!enabled || hazeState == null) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        this
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = style
            )
    } else {
        val base = this
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = FullLiquidGlassBlurStyle
            )
        if (fallbackTint != Color.Unspecified) {
            base.background(fallbackTint, shape)
        } else {
            base
        }
    }
}
