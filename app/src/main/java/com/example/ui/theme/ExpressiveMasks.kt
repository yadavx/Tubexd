package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Clean flat artwork shapes across the entire app (no wavy/squircle/arch masks).
 */
val ArtistMaskShape: Shape = CircleShape
val PlaylistMaskShape: Shape = RoundedCornerShape(8.dp)
val AlbumMaskShape: Shape = RoundedCornerShape(8.dp)
val FlatArtworkShape: Shape = RoundedCornerShape(8.dp)
val NowPlayingHeroMaskShape: Shape = RoundedCornerShape(14.dp)

/**
 * Upgrades Google/YouTube Music/ytimg thumbnail URLs to high resolution (HD)
 * so artwork and blurred backgrounds render sharply.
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
