package dev.ali.stash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.ali.stash.budget.CategoryStatus
import dev.ali.stash.budget.Level
import dev.ali.stash.money.formatUsd
import dev.ali.stash.ui.theme.CardShape
import dev.ali.stash.ui.theme.StashColors

@Composable
fun CategoryCard(status: CategoryStatus, modifier: Modifier = Modifier, paceNote: String? = null, onClick: () -> Unit = {}) {
    val fam = StashColors.family(status.category.colorKey)
    val flagged = status.level != Level.OK
    val nothing = StashColors.isNothing
    val alertColor = if (nothing) StashColors.accent else fam.bar
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .pressScale(interaction, rememberReduceMotion())
            .clip(CardShape)
            .background(fam.container)
            .then(if (flagged) Modifier.border(if (nothing) 1.dp else 2.dp, alertColor, CardShape) else Modifier)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(StashColors.card.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) { Text(status.category.emoji, style = MaterialTheme.typography.titleMedium, modifier = Modifier.monochromeIfNothing()) }
            Text(
                if (nothing) status.category.name.uppercase() else status.category.name,
                style = MaterialTheme.typography.titleMedium,
                color = fam.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${formatUsd(status.spentCents)} / ${formatUsd(status.category.limitCents)}",
                style = MaterialTheme.typography.bodyMedium,
                color = fam.text,
            )
        }
        PillBar(status.fraction, if (nothing && flagged) alertColor else fam.bar)
        when (status.level) {
            Level.WARN -> Text("Only ${formatUsd(status.leftCents)} left for the month", style = MaterialTheme.typography.labelMedium, color = if (nothing) alertColor else fam.text)
            Level.OVER -> if (status.leftCents < 0) {
                Text("${formatUsd(-status.leftCents)} over", style = MaterialTheme.typography.labelMedium, color = if (nothing) alertColor else fam.text)
            } else {
                Text("Limit reached", style = MaterialTheme.typography.labelMedium, color = fam.text)
            }
            Level.OK -> paceNote?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = fam.text) }
        }
    }
}

