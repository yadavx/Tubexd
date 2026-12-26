package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = PureGreenPrimary,
    onPrimary = PureGreenOnPrimary,
    primaryContainer = PureGreenContainerDark,
    onPrimaryContainer = OnPureGreenContainerDark,
    secondary = EmeraldSecondary,
    onSecondary = Color(0xFF042613),
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = OnEmeraldContainerDark,
    tertiary = MintTertiary,
    onTertiary = Color(0xFF002619),
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = OnMintContainerDark,
    background = ForestBg,
    onBackground = ForestOnSurface,
    surface = ForestSurface,
    onSurface = ForestOnSurface,
    surfaceVariant = ForestSurfaceContainer,
    onSurfaceVariant = ForestOnSurfaceVariant,
    surfaceContainerLowest = ForestBg,
    surfaceContainerLow = ForestSurface,
    surfaceContainer = ForestSurfaceLow,
    surfaceContainerHigh = ForestSurfaceContainer,
    surfaceContainerHighest = ForestSurfaceHigh,
    outline = ForestOutline,
    outlineVariant = ForestOutlineVariant,
    error = StatusErrorRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LightPureGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPureGreenContainer,
    onPrimaryContainer = LightOnPureGreenContainer,
    secondary = LightEmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightEmeraldContainer,
    onSecondaryContainer = LightOnEmeraldContainer,
    tertiary = LightMintTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightMintContainer,
    onTertiaryContainer = LightOnMintContainer,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightOutlineVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusErrorRed,
    onError = Color.White
)

val StreamVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun StreamVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    overrideColorScheme: ColorScheme? = null,
    coverPalette: CoverPalette? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = overrideColorScheme ?: when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalCoverPalette provides coverPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StreamVaultTypography,
            shapes = StreamVaultShapes,
            content = content
        )
    }
}
