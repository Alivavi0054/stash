package dev.ali.stash.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ali.stash.data.StashData
import dev.ali.stash.money.formatUsd
import dev.ali.stash.ui.add.AddSheet
import dev.ali.stash.ui.add.AddViewModel
import dev.ali.stash.ui.theme.CardShape
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors

@Composable
fun ReviewScreen(vm: ReviewViewModel, repo: StashData) {
    val state by vm.state.collectAsStateWithLifecycle()
    var editId by remember { mutableStateOf<Long?>(null) }
    var nonce by remember { mutableIntStateOf(0) }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Needs a look", style = MaterialTheme.typography.headlineSmall)
        Text("New shops and payments Stash couldn't read. Pick a category and Stash remembers the shop.", style = MaterialTheme.typography.bodyMedium, color = StashColors.muted)
        state.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = StashColors.family("tomato").text) }
        if (state.items.isEmpty()) Text("All caught up.", style = MaterialTheme.typography.titleMedium)
        state.items.forEach { t ->
            Column(
                Modifier.fillMaxWidth().clip(CardShape).background(StashColors.card).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.merchant.ifBlank { "Unknown shop" }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(if (t.amountCents > 0) formatUsd(t.amountCents) else "Amount unknown", style = MaterialTheme.typography.titleMedium)
                }
                if (t.amountCents <= 0 && t.note.isNotBlank()) Text("“${t.note}”", style = MaterialTheme.typography.bodyMedium, color = StashColors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.categories.forEach { c ->
                        val fam = StashColors.family(c.colorKey)
                        Text(
                            "${c.emoji} ${c.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = fam.text,
                            modifier = Modifier.clip(PillShape).background(fam.container)
                                .then(if (c.id == t.categoryId) Modifier.border(2.dp, fam.bar, PillShape) else Modifier)
                                .clickable { vm.pick(t.id, c.id) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
                Row {
                    TextButton(onClick = { editId = t.id; nonce++ }) { Text("Edit", color = StashColors.ink) }
                    TextButton(onClick = { vm.delete(t.id) }) { Text("Delete", color = StashColors.family("tomato").text) }
                }
            }
        }
    }

    editId?.let { id ->
        val addVm = viewModel(key = "review-edit-$nonce") { AddViewModel(repo) }
        remember(addVm) { addVm.load(id); true }
        AddSheet(addVm, onDismiss = { editId = null })
    }
}
