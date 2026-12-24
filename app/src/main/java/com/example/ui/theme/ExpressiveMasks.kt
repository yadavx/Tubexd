package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive scalloped cookie mask for Artists, Channels, and Profile DPs.
 */
class ScallopedCookieShape(
    private val lobes: Int = 10,
    private val depthFraction: Float = 0.065f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val baseR = maxR * (1f - depthFraction)
        val ampR = maxR * depthFraction
        val path = Path()
        val steps = 120
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseR + ampR * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Expressive 4-lobed soft squircle mask for Playlists and featured cards.
 */
class PlaylistSquircleShape(
    private val depthFraction: Float = 0.045f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = cx
        val ry = cy
        val path = Path()
        val steps = 96
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val cosT = cos(theta)
            val sinT = sin(theta)
            // Superellipse n=4.2 with subtle pillow modulation for expressive feel
            val mod = 1.0 - depthFraction * (1.0 - cos(4.0 * theta)) * 0.5
            val sx = if (cosT >= 0) 1f else -1f
            val sy = if (sinT >= 0) 1f else -1f
            val x = cx + sx * (Math.pow(kotlin.math.abs(cosT), 0.52).toFloat() * rx * mod.toFloat())
            val y = cy + sy * (Math.pow(kotlin.math.abs(sinT), 0.52).toFloat() * ry * mod.toFloat())
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

val ArtistMaskShape: Shape = ScallopedCookieShape(lobes = 10, depthFraction = 0.065f)
val PlaylistMaskShape: Shape = PlaylistSquircleShape(depthFraction = 0.045f)
val AlbumMaskShape: Shape = RoundedCornerShape(
    topStart = 30.dp,
    topEnd = 30.dp,
    bottomStart = 18.dp,
    bottomEnd = 18.dp
)
val NowPlayingHeroMaskShape: Shape = RoundedCornerShape(
    topStart = 54.dp,
    topEnd = 54.dp,
    bottomStart = 28.dp,
    bottomEnd = 28.dp
)

/**
 * Upgrades Google/YouTube Music/ytimg thumbnail URLs to high resolution (HD)
 * so masked artwork and blurred backgrounds render sharply.
 */
fun String?.toHdArtworkUrl(targetSize: Int = 720): String? {
    val raw = this?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return when {
        raw.contains("googleusercontent.com") || raw.contains("ggpht.com") -> {
            val sizeReplaced = raw
                .replace(Regex("=w\\d+-h\\d+[^?&#]*"), "=w$targetSize-h$targetSize-l90-rj")
                .replace(Regex("=s\\d+[^?&#]*"), "=s$targetSize-c-k-c0x00ffffff-no-rj")
            if (sizeReplaced != raw) sizeReplaced else raw
        }
        raw.contains("i.ytimg.com/vi/") -> {
            raw
                .replace("/default.jpg", "/hqdefault.jpg")
                .replace("/mqdefault.jpg", "/sddefault.jpg")
        }
        else -> raw
    }
}
