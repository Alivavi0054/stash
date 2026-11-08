package dev.ali.stash.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Ten chunky segments, a nod to Nothing's glyph style. */
@Composable
fun SegmentBar(filled: Int, filledColor: Color, emptyColor: Color, modifier: Modifier = Modifier, total: Int = 10) {
    val shown by animateFloatAsState(filled.toFloat(), barSpec(rememberReduceMotion()), label = "segments")
    Row(
        modifier.fillMaxWidth().semantics { contentDescription = "$filled of $total" },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(total) { i ->
            Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(7.dp)).background(if (i + 0.5f < shown) filledColor else emptyColor))
        }
    }
}
