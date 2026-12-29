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
 * Ambient HazeState capturing scrollable screen content behind floating Liquid Glass bars.
 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Global toggle controlled from Settings -> Appearance -> Liquid Glass.
 */
val LocalLiquidGlassEnabled = compositionLocalOf { false }

/**
 * Builds a memoized Haze 2.1 [GlassStyle] with strong frost blur and low refraction ghosting
 * so foreground navigation and mini-player text always stays crisp and legible.
 */
@Composable
fun rememberLiquidGlassStyle(
    shape: RoundedCornerShape = CircleShape,
    tintColor: Color,
    backgroundColor: Color = Color.Unspecified
): GlassStyle {
    val resolvedBg = if (backgroundColor == Color.Unspecified) {
        tintColor.copy(alpha = 0.78f)
    } else {
        backgroundColor
    }
    return remember(shape, tintColor, resolvedBg) {
        GlassStyle.regular.then {
            shape(shape)
            tint(tintColor)
            backgroundColor(resolvedBg)
            alpha(1f)
            optics {
                copy(
                    blurRadius = OpticalSizeValue.Fixed(30.dp),
                    refractionDetailIntensity = 0.14f,
                    refractionFoldStrength = 0.25f
                )
            }
        }
    }
}

private val DefaultLiquidGlassBlurStyle = HazeBlurStyle {
    blurRadius(28.dp)
    noiseFactor(0.06f)
}

/**
 * Frosted translucent backing color layered cleanly over the blurred backdrop so background text
 * never overpowers foreground titles, artist names, or navigation labels.
 */
@Composable
fun liquidGlassFrostedSurfaceColor(baseColor: Color): Color {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return baseColor.copy(alpha = if (isLight) 0.68f else 0.60f)
}

/**
 * Crisp subtle specular border framing floating Liquid Glass pills on both light and dark themes.
 */
@Composable
fun liquidGlassBorder(isLightBackground: Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f): BorderStroke {
    val edgeColor = if (isLightBackground) {
        Color.White.copy(alpha = 0.58f)
    } else {
        Color.White.copy(alpha = 0.18f)
    }
    return remember(edgeColor) { BorderStroke(1.dp, edgeColor) }
}

/**
 * Applies hardware-accelerated Haze refraction-driven Liquid Glass when [enabled] is true
 * and a valid [hazeState] is provided. On devices/emulators where AGSL RuntimeShader glass is
 * unavailable, falls back to real Haze RenderEffect blur so background text stays heavily blurred
 * instead of bleeding sharply through the pill.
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
                style = DefaultLiquidGlassBlurStyle
            )
        if (fallbackTint != Color.Unspecified) {
            base.background(fallbackTint, shape)
        } else {
            base
        }
    }
}
