package com.example.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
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
 * Builds a memoized Haze 2.1 [GlassStyle] tinted dynamically for light or dark themes.
 */
@Composable
fun rememberLiquidGlassStyle(
    shape: RoundedCornerShape = CircleShape,
    tintColor: Color
): GlassStyle {
    return remember(shape, tintColor) {
        GlassStyle.regular.then {
            shape(shape)
            tint(tintColor)
        }
    }
}

/**
 * Applies hardware-accelerated Haze refraction-driven Liquid Glass when [enabled] is true
 * and a valid [hazeState] is provided; otherwise returns the receiver unchanged.
 */
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    style: GlassStyle,
    enabled: Boolean
): Modifier {
    return if (enabled && hazeState != null) {
        this.hazeGlass(
            input = HazeInput.Sources(hazeState),
            style = style
        )
    } else {
        this
    }
}
