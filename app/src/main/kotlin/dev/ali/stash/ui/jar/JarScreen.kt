package dev.ali.stash.ui.jar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ali.stash.data.Currency
import dev.ali.stash.money.formatAzn
import dev.ali.stash.money.formatUsd
import dev.ali.stash.ui.components.DotText
import dev.ali.stash.ui.components.SegmentBar
import dev.ali.stash.ui.components.monochromeIfNothing
import dev.ali.stash.ui.setup.MoneyField
import dev.ali.stash.ui.theme.CardShape
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun JarScreen(vm: JarViewModel) {
    val loaded by vm.state.collectAsStateWithLifecycle()
    val addError by vm.addError.collectAsStateWithLifecycle()
    var amount by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf(Currency.AZN) }
    val state = loaded ?: return
    val sun = StashColors.family("sunflower")
    val nothing = StashColors.isNothing
    val jarBg = if (nothing) StashColors.card else StashColors.ink
    val jarText = if (nothing) StashColors.ink else StashColors.background
    val jarFilled = if (nothing) StashColors.ink else sun.bar

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Laptop jar", style = MaterialTheme.typography.labelMedium, color = StashColors.muted)
        Column(
            Modifier.fillMaxWidth().clip(CardShape).background(jarBg).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (nothing) {
                    DotText(state.totalLabel.removeSuffix(" ₼"), jarText, Modifier.weight(1f, fill = false), dot = 6.dp, gap = 2.dp)
                    Text(" ₼", style = MaterialTheme.typography.headlineSmall, color = jarText, modifier = Modifier.weight(1f))
                } else {
                    Text(state.totalLabel, style = MaterialTheme.typography.displaySmall, color = jarText, modifier = Modifier.weight(1f))
                }
                Text("💻", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.monochromeIfNothing())
            }
            Text(state.subLabel, style = MaterialTheme.typography.bodyMedium, color = StashColors.onInkMuted)
            SegmentBar(state.status.segmentsFilled, jarFilled, StashColors.jarEmpty)
            Text(state.progressLabel, style = MaterialTheme.typography.bodyLarge, color = jarText)
        }

        Column(
            Modifier.fillMaxWidth().clip(CardShape).background(StashColors.card).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Add to the jar", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Currency.entries.forEach { c ->
                    val selected = currency == c
                    Text(
                        if (c == Currency.AZN) "Manat ₼" else "Dollars $",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) StashColors.background else StashColors.ink,
                        modifier = Modifier.clip(PillShape).background(if (selected) StashColors.ink else StashColors.track)
                            .clickable { currency = c }.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
            MoneyField("Amount", if (currency == Currency.USD) "$" else "₼", amount, addError, { amount = it })
            Button(
                onClick = { if (vm.add(amount, currency)) amount = "" },
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = if (nothing) StashColors.ink else sun.bar, contentColor = if (nothing) StashColors.background else Color(0xFF1F1A17)), // dark text reads on bright yellow in both themes
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Add", style = MaterialTheme.typography.titleMedium) }
        }

        if (state.entries.isNotEmpty()) {
            Text("History", style = MaterialTheme.typography.titleMedium)
            val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
            state.entries.forEach { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(e.note.ifBlank { "Added" }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(
                        Instant.ofEpochMilli(e.dateMillis).atZone(ZoneId.systemDefault()).format(fmt),
                        style = MaterialTheme.typography.labelMedium,
                        color = StashColors.muted,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Text("+" + if (e.currency == Currency.USD) formatUsd(e.amountMinor) else formatAzn(e.amountMinor), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
