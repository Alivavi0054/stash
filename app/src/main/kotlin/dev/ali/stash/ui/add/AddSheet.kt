package dev.ali.stash.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(vm: AddViewModel, onDismiss: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StashColors.background,
    ) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(if (state.editingId == null) "Add spending" else "Edit spending", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = state.text,
                onValueChange = vm::onText,
                placeholder = { Text("12 lunch") },
                isError = state.error != null,
                supportingText = state.error?.let { { Text(it) } },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = StashColors.ink),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.categories.forEach { c ->
                    val fam = StashColors.family(c.colorKey)
                    val selected = state.selectedCategoryId == c.id
                    Text(
                        "${c.emoji} ${c.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = fam.text,
                        modifier = Modifier
                            .clip(PillShape)
                            .background(fam.container)
                            .then(if (selected) Modifier.border(2.dp, fam.bar, PillShape) else Modifier)
                            .clickable { vm.selectCategory(c.id) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.editingId != null) {
                    TextButton(onClick = { vm.delete(); onDismiss() }) { Text("Delete", color = StashColors.family("tomato").text) }
                }
                Button(
                    onClick = { if (vm.save()) onDismiss() },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = StashColors.ink, contentColor = StashColors.background),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text("Save", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
    LaunchedEffect(Unit) { if (state.editingId == null) focus.requestFocus() }
}
