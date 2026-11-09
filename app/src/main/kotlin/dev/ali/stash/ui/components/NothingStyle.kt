package dev.ali.stash.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ali.stash.ui.theme.StashColors
import dev.ali.stash.widget.DotMatrix

/** Text drawn as dots with the same 7-row font as the widget (Nothing's dot-matrix look). */
@Composable
fun DotText(text: String, color: Color, modifier: Modifier = Modifier, dot: Dp = 6.dp, gap: Dp = 2.dp) {
    val pitch = dot + gap
    Canvas(
        modifier.size(pitch * DotMatrix.columns(text), pitch * 7).semantics { contentDescription = text },
    ) {
        val p = pitch.toPx()
        val r = dot.toPx() / 2
        var x = 0
        text.forEach { c ->
            val g = DotMatrix.glyph(c) ?: return@forEach
            g.forEachIndexed { row, line ->
                line.forEachIndexed { col, cell -> if (cell == '#') drawCircle(color, r, Offset((x + col) * p + r, row * p + r)) }
            }
            x += g.first().length + 1
        }
    }
}

/** A progress bar made of dots, like Nothing's Glyph and widgets. */
@Composable
fun DotBar(fraction: Float, color: Color, emptyColor: Color, modifier: Modifier = Modifier, dot: Dp = 6.dp) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), barSpec(rememberReduceMotion()), label = "dots")
    Canvas(modifier.fillMaxWidth().height(dot)) {
        val d = dot.toPx()
        val count = ((size.width + d) / (d * 2)).toInt().coerceAtLeast(1)
        val step = if (count > 1) (size.width - d) / (count - 1) else 0f
        val filled = (shown * count).toInt()
        repeat(count) { i -> drawCircle(if (i < filled) color else emptyColor, d / 2, Offset(d / 2 + i * step, d / 2)) }
    }
}

/** Greys out colourful content (emoji) in the Nothing theme; no effect otherwise. */
@Composable
fun Modifier.monochromeIfNothing(): Modifier =
    if (!StashColors.isNothing) this else graphicsLayer {
        renderEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })).asComposeRenderEffect()
    }
