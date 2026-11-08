package dev.ali.stash.ui.payday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ali.stash.money.formatAzn
import dev.ali.stash.money.formatUsd
import dev.ali.stash.ui.setup.MoneyField
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaydaySheet(vm: PaydayViewModel, onDismiss: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StashColors.background,
    ) {
        if (!state.loaded) return@ModalBottomSheet
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Payday", style = MaterialTheme.typography.headlineSmall)
            MoneyField("How many dollars arrived?", "$", state.receivedText, state.error, vm::onReceived)
            state.feesCents?.takeIf { it > 0 }?.let {
                Text("Transfer fees this month: ${formatUsd(it)}", style = MaterialTheme.typography.bodyMedium, color = StashColors.muted)
            }
            ToggleRow("Parents put ${formatAzn(state.monthlySavedQepik)} aside", state.parentsSaved, vm::setParentsSaved)
            if (state.leftoverCents > 0) ToggleRow("Move last month's ${formatUsd(state.leftoverCents)} to the jar", state.moveLeftover, vm::setMoveLeftover)
            Button(
                onClick = { if (vm.save()) onDismiss() },
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = StashColors.ink, contentColor = StashColors.background),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = StashColors.family("mint").bar, checkedThumbColor = androidx.compose.ui.graphics.Color.White),
        )
    }
}
