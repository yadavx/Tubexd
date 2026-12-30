package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Harmonious Material 3 Expressive tonal palette extracted strictly
 * from the currently playing song's cover art.
 */
@Immutable
data class CoverPalette(
    val background: Color,
    val onBackground: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color
)

val DefaultCoverPalette = CoverPalette(
    background = LightBg,
    onBackground = LightOnSurface,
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
    surface = LightSurface,
    surfaceVariant = LightSurfaceContainer,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightOutlineVariant,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

val DefaultDarkCoverPalette = CoverPalette(
    background = ForestBg,
    onBackground = ForestOnSurface,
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
    surface = ForestSurface,
    surfaceVariant = ForestSurfaceContainer,
    surfaceContainerLowest = ForestBg,
    surfaceContainerLow = ForestSurface,
    surfaceContainer = ForestSurfaceLow,
    surfaceContainerHigh = ForestSurfaceContainer,
    surfaceContainerHighest = ForestSurfaceHigh,
    onSurface = ForestOnSurface,
    onSurfaceVariant = ForestOnSurfaceVariant,
    outline = ForestOutline,
    outlineVariant = ForestOutlineVariant
)

/**
 * Provides the currently active animated [CoverPalette] across the composition tree.
 * Null when no song cover is active.
 */
val LocalCoverPalette = compositionLocalOf<CoverPalette?> { null }

private val paletteCache = object : LinkedHashMap<String, CoverPalette>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CoverPalette>?): Boolean {
        return size > 32
    }
}

suspend fun extractCoverPalette(
    context: Context,
    imageUrl: String,
    isDark: Boolean = false
): CoverPalette? = withContext(Dispatchers.IO) {
    val cacheKey = "$imageUrl|${if (isDark) "d" else "l"}"
    synchronized(paletteCache) {
        paletteCache[cacheKey]?.let { return@withContext it }
    }

    runCatching {
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .allowHardware(false)
            .size(72, 72)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return@runCatching null
        val bitmap: Bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null

        var bestScore = -1f
        var bestColor: Int? = null
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0
        val hsv = FloatArray(3)

        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val step = 2
        var y = 0
        while (y < height) {
            val rowOffset = y * width
            var x = 0
            while (x < width) {
                val pixel = pixels[rowOffset + x]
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
                if (v in 0.24f..0.96f && sat > 0.14f) {
                    val vScore = 1f - abs(v - 0.66f)
                    val score = sat * 1.65f + vScore
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = pixel
                    }
                }
                x += step
            }
            y += step
        }

        if (count == 0) return@runCatching null
        val avgColorInt = android.graphics.Color.rgb(
            (sumR / count).toInt(),
            (sumG / count).toInt(),
            (sumB / count).toInt()
        )
        val seedInt = bestColor ?: avgColorInt
        val seedHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seedInt, seedHsv)

        val hue = seedHsv[0]
        val isNearlyNeutral = seedHsv[1] < 0.08f
        val tertiaryHue = hue + 75f

        fun colorFromHsv(h: Float, s: Float, v: Float): Color {
            val wrapped = ((h % 360f) + 360f) % 360f
            return Color(
                android.graphics.Color.HSVToColor(
                    floatArrayOf(wrapped, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
                )
            )
        }

        val palette = if (isDark) {
            val bgSat = if (isNearlyNeutral) 0.04f else seedHsv[1].coerceIn(0.14f, 0.24f)
            val background = colorFromHsv(hue, bgSat, 0.095f)
            val onBackground = colorFromHsv(hue, if (isNearlyNeutral) 0.04f else 0.12f, 0.94f)
            val onSurfaceVariant = colorFromHsv(hue, if (isNearlyNeutral) 0.05f else 0.16f, 0.76f)
            val primary = colorFromHsv(hue, if (isNearlyNeutral) 0.08f else 0.42f, 0.88f)
            val onPrimary = colorFromHsv(hue, if (isNearlyNeutral) 0.12f else 0.72f, 0.18f)
            val primaryContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.10f else 0.46f, 0.30f)
            val onPrimaryContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.04f else 0.22f, 0.95f)
            val secondary = colorFromHsv(hue, if (isNearlyNeutral) 0.06f else 0.26f, 0.80f)
            val onSecondary = colorFromHsv(hue, if (isNearlyNeutral) 0.08f else 0.48f, 0.18f)
            val secondaryContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.07f else 0.26f, 0.24f)
            val onSecondaryContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.04f else 0.16f, 0.92f)
            val tertiary = colorFromHsv(tertiaryHue, if (isNearlyNeutral) 0.14f else 0.34f, 0.82f)
            val onTertiary = colorFromHsv(tertiaryHue, if (isNearlyNeutral) 0.18f else 0.56f, 0.18f)
            val tertiaryContainer = colorFromHsv(tertiaryHue, if (isNearlyNeutral) 0.16f else 0.38f, 0.28f)
            val onTertiaryContainer = colorFromHsv(tertiaryHue, if (isNearlyNeutral) 0.08f else 0.22f, 0.93f)
            val surface = colorFromHsv(hue, if (isNearlyNeutral) 0.04f else 0.18f, 0.115f)
            val surfaceVariant = colorFromHsv(hue, if (isNearlyNeutral) 0.06f else 0.20f, 0.19f)
            val surfaceContainerLowest = colorFromHsv(hue, if (isNearlyNeutral) 0.03f else 0.16f, 0.075f)
            val surfaceContainerLow = colorFromHsv(hue, if (isNearlyNeutral) 0.04f else 0.18f, 0.115f)
            val surfaceContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.05f else 0.20f, 0.145f)
            val surfaceContainerHigh = colorFromHsv(hue, if (isNearlyNeutral) 0.06f else 0.22f, 0.185f)
            val surfaceContainerHighest = colorFromHsv(hue, if (isNearlyNeutral) 0.07f else 0.24f, 0.235f)
            val outline = colorFromHsv(hue, if (isNearlyNeutral) 0.06f else 0.18f, 0.54f)
            val outlineVariant = colorFromHsv(hue, if (isNearlyNeutral) 0.06f else 0.20f, 0.28f)

            CoverPalette(
                background = background,
                onBackground = onBackground,
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary,
                onTertiary = onTertiary,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                surface = surface,
                surfaceVariant = surfaceVariant,
                surfaceContainerLowest = surfaceContainerLowest,
                surfaceContainerLow = surfaceContainerLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                surfaceContainerHighest = surfaceContainerHighest,
                onSurface = onBackground,
                onSurfaceVariant = onSurfaceVariant,
                outline = outline,
                outlineVariant = outlineVariant
            )
        } else {
            val bgSat = if (isNearlyNeutral) 0.03f else seedHsv[1].coerceIn(0.11f, 0.18f)
            val background = colorFromHsv(hue, bgSat, 0.955f)
            val onBackground = colorFromHsv(hue, if (isNearlyNeutral) 0.08f else 0.72f, 0.22f)
            val onSurfaceVariant = colorFromHsv(hue, if (isNearlyNeutral) 0.08f else 0.38f, 0.38f)
            val primary = colorFromHsv(hue, if (isNearlyNeutral) 0.12f else 0.80f, 0.34f)
            val primaryContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.07f else 0.38f, 0.91f)
            val secondary = colorFromHsv(hue, if (isNearlyNeutral) 0.10f else 0.38f, 0.38f)
            val secondaryContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.06f else 0.18f, 0.90f)
            val tertiary = colorFromHsv(tertiaryHue, if (isNearlyNeutral) 0.22f else 0.34f, 0.34f)
            val tertiaryContainer = colorFromHsv(tertiaryHue, if (isNearlyNeutral) 0.14f else 0.28f, 0.89f)
            val onTertiaryContainer = colorFromHsv(tertiaryHue, if (isNearlyNeutral) 0.20f else 0.56f, 0.20f)
            val surface = colorFromHsv(hue, if (isNearlyNeutral) 0.015f else 0.03f, 0.995f)
            val surfaceVariant = colorFromHsv(hue, if (isNearlyNeutral) 0.04f else 0.11f, 0.92f)
            val surfaceContainerLowest = colorFromHsv(hue, if (isNearlyNeutral) 0.015f else 0.03f, 0.995f)
            val surfaceContainerLow = colorFromHsv(hue, if (isNearlyNeutral) 0.025f else 0.06f, 0.975f)
            val surfaceContainer = colorFromHsv(hue, if (isNearlyNeutral) 0.03f else 0.09f, 0.955f)
            val surfaceContainerHigh = colorFromHsv(hue, if (isNearlyNeutral) 0.04f else 0.12f, 0.935f)
            val surfaceContainerHighest = colorFromHsv(hue, if (isNearlyNeutral) 0.07f else 0.16f, 0.895f)
            val outline = colorFromHsv(hue, if (isNearlyNeutral) 0.08f else 0.26f, 0.56f)
            val outlineVariant = colorFromHsv(hue, if (isNearlyNeutral) 0.05f else 0.20f, 0.82f)

            CoverPalette(
                background = background,
                onBackground = onBackground,
                primary = primary,
                onPrimary = Color.White,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onBackground,
                secondary = secondary,
                onSecondary = Color.White,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onBackground,
                tertiary = tertiary,
                onTertiary = Color.White,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                surface = surface,
                surfaceVariant = surfaceVariant,
                surfaceContainerLowest = surfaceContainerLowest,
                surfaceContainerLow = surfaceContainerLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                surfaceContainerHighest = surfaceContainerHighest,
                onSurface = onBackground,
                onSurfaceVariant = onSurfaceVariant,
                outline = outline,
                outlineVariant = outlineVariant
            )
        }
        synchronized(paletteCache) {
            paletteCache[cacheKey] = palette
        }
        palette
    }.getOrNull()
}

@Composable
fun rememberAnimatedCoverPalette(target: CoverPalette): CoverPalette {
    val spec = tween<Color>(durationMillis = 520)
    val bg by animateColorAsState(target.background, spec, label = "cp_bg")
    val onBg by animateColorAsState(target.onBackground, spec, label = "cp_on_bg")
    val primary by animateColorAsState(target.primary, spec, label = "cp_primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "cp_on_primary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "cp_primary_c")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "cp_on_primary_c")
    val secondary by animateColorAsState(target.secondary, spec, label = "cp_secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "cp_on_secondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "cp_secondary_c")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "cp_on_secondary_c")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "cp_tertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "cp_on_tertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "cp_tertiary_c")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "cp_on_tertiary_c")
    val surface by animateColorAsState(target.surface, spec, label = "cp_surface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "cp_surface_v")
    val scLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "cp_sc_lowest")
    val scLow by animateColorAsState(target.surfaceContainerLow, spec, label = "cp_sc_low")
    val sc by animateColorAsState(target.surfaceContainer, spec, label = "cp_sc")
    val scHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "cp_sc_high")
    val scHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "cp_sc_highest")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "cp_on_sv")
    val outline by animateColorAsState(target.outline, spec, label = "cp_outline")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "cp_outline_v")

    return CoverPalette(
        background = bg,
        onBackground = onBg,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        surface = surface,
        surfaceVariant = surfaceVariant,
        surfaceContainerLowest = scLowest,
        surfaceContainerLow = scLow,
        surfaceContainer = sc,
        surfaceContainerHigh = scHigh,
        surfaceContainerHighest = scHighest,
        onSurface = onBg,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant
    )
}

fun CoverPalette.toColorScheme(isDark: Boolean = false): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
        error = StatusErrorRed,
        onError = Color.White
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
        error = StatusErrorRed,
        onError = Color.White
    )
}

@Immutable
data class NowPlayingGradient(
    val topColor: Color,
    val bottomColor: Color
)

val DefaultNowPlayingGradient = NowPlayingGradient(
    topColor = Color(0xFF3E616A),
    bottomColor = Color(0xFF7D5358)
)

private val npGradientCache = object : LinkedHashMap<String, NowPlayingGradient>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, NowPlayingGradient>?): Boolean {
        return size > 32
    }
}

suspend fun extractNowPlayingGradient(
    context: Context,
    imageUrl: String
): NowPlayingGradient? = withContext(Dispatchers.IO) {
    synchronized(npGradientCache) {
        npGradientCache[imageUrl]?.let { return@withContext it }
    }
    runCatching {
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .allowHardware(false)
            .size(64, 64)
            .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return@runCatching null
        val bitmap: Bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return@runCatching null
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val splitTop = (h * 0.42f).toInt().coerceAtLeast(1)
        val splitBottom = (h * 0.55f).toInt().coerceIn(0, h - 1)

        fun avgRegion(yStart: Int, yEnd: Int): Int {
            var sr = 0L
            var sg = 0L
            var sb = 0L
            var c = 0
            for (y in yStart until yEnd step 2) {
                val off = y * w
                for (x in 0 until w step 2) {
                    val p = pixels[off + x]
                    sr += android.graphics.Color.red(p)
                    sg += android.graphics.Color.green(p)
                    sb += android.graphics.Color.blue(p)
                    c++
                }
            }
            if (c == 0) return android.graphics.Color.rgb(62, 97, 106)
            return android.graphics.Color.rgb((sr / c).toInt(), (sg / c).toInt(), (sb / c).toInt())
        }

        fun tuneColor(raw: Int, maxVal: Float, minVal: Float, maxSat: Float): Color {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(raw, hsv)
            hsv[1] = hsv[1].coerceIn(0.14f, maxSat)
            hsv[2] = hsv[2].coerceIn(minVal, maxVal)
            return Color(android.graphics.Color.HSVToColor(hsv))
        }

        val topRaw = avgRegion(0, splitTop)
        val bottomRaw = avgRegion(splitBottom, h)
        val gradient = NowPlayingGradient(
            topColor = tuneColor(topRaw, maxVal = 0.52f, minVal = 0.24f, maxSat = 0.52f),
            bottomColor = tuneColor(bottomRaw, maxVal = 0.42f, minVal = 0.16f, maxSat = 0.56f)
        )
        synchronized(npGradientCache) {
            npGradientCache[imageUrl] = gradient
        }
        gradient
    }.getOrNull()
}

