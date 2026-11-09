package dev.ali.stash.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors

@Composable
fun PillBar(
    fraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = StashColors.card.copy(alpha = 0.55f),
    height: Dp = 10.dp,
) {
    if (StashColors.isNothing) {
        DotBar(fraction, barColor, StashColors.track, modifier, dot = height.coerceAtMost(8.dp))
        return
    }
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), barSpec(rememberReduceMotion()), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(PillShape).background(trackColor)) {
        Box(Modifier.fillMaxWidth(animated).fillMaxHeight().clip(PillShape).background(barColor))
    }
}
