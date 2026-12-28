package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

private class AsMusicLogoPaths {
    val squircle: Path = PathParser().parsePathString(
        "M140,24 L372,24 A116,116 0 0 1 488,140 L488,372 A116,116 0 0 1 372,488 L140,488 A116,116 0 0 1 24,372 L24,140 A116,116 0 0 1 140,24 Z"
    ).toPath()
    val ring: Path = PathParser().parsePathString(
        "M256,98 A158,158 0 1 0 256,414 A158,158 0 1 0 256,98 Z"
    ).toPath()
    val accentArc: Path = PathParser().parsePathString(
        "M256,98 A158,158 0 0 1 414,256"
    ).toPath()
    val eqBarSmall: Path = PathParser().parsePathString(
        "M123,244 A7,7 0 0 1 130,251 L130,285 A7,7 0 0 1 123,292 A7,7 0 0 1 116,285 L116,251 A7,7 0 0 1 123,244 Z"
    ).toPath()
    val eqBarTall: Path = PathParser().parsePathString(
        "M145,216 A7,7 0 0 1 152,223 L152,313 A7,7 0 0 1 145,320 A7,7 0 0 1 138,313 L138,223 A7,7 0 0 1 145,216 Z"
    ).toPath()
    val letterA: Path = PathParser().parsePathString(
        "M178,320 L226,192 L274,320"
    ).toPath()
    val letterABar: Path = PathParser().parsePathString(
        "M196,278 L256,278"
    ).toPath()
    val letterS: Path = PathParser().parsePathString(
        "M342,204 C296,182 266,228 306,250 C350,274 348,324 294,324 C266,324 252,310 248,296"
    ).toPath()
    val noteStem: Path = PathParser().parsePathString(
        "M368,292 L368,176 L402,192"
    ).toPath()
    val noteHead: Path = PathParser().parsePathString(
        "M352,276 A18,18 0 1 0 352,312 A18,18 0 1 0 352,276 Z"
    ).toPath()
}

/**
 * Multi-color Material 3 dynamic version of the AS monogram squircle logo.
 * Automatically adapts its base, ring, primary/tertiary accents, and monogram
 * to the active MaterialTheme color scheme (light, dark, and dynamic wallpaper colors).
 */
@Composable
fun AsMusicLogoMark(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    baseColor: Color = MaterialTheme.colorScheme.primaryContainer,
    ringColor: Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
    primaryAccentColor: Color = MaterialTheme.colorScheme.primary,
    secondaryAccentColor: Color = MaterialTheme.colorScheme.tertiary,
    monogramColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val paths = remember { AsMusicLogoPaths() }
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        modifier
    }
    Canvas(modifier = semanticsModifier) {
        val factor = minOf(size.width, size.height) / 512f
        val offsetX = (size.width - 512f * factor) / 2f
        val offsetY = (size.height - 512f * factor) / 2f
        translate(left = offsetX, top = offsetY) {
            scale(scaleX = factor, scaleY = factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                drawPath(path = paths.squircle, color = baseColor)
                drawPath(
                    path = paths.ring,
                    color = ringColor,
                    style = Stroke(width = 18f)
                )
                drawPath(
                    path = paths.accentArc,
                    color = primaryAccentColor,
                    style = Stroke(width = 20f, cap = StrokeCap.Round)
                )
                drawPath(path = paths.eqBarSmall, color = primaryAccentColor)
                drawPath(path = paths.eqBarTall, color = primaryAccentColor)
                drawPath(
                    path = paths.letterA,
                    color = monogramColor,
                    style = Stroke(width = 26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = paths.letterABar,
                    color = monogramColor,
                    style = Stroke(width = 22f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = paths.letterS,
                    color = monogramColor,
                    style = Stroke(width = 26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = paths.noteStem,
                    color = secondaryAccentColor,
                    style = Stroke(width = 15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(path = paths.noteHead, color = secondaryAccentColor)
            }
        }
    }
}
