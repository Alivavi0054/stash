package dev.ali.stash.ui.ask

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ali.stash.budget.Verdict
import dev.ali.stash.ui.theme.CardShape
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors

@Composable
fun AskScreen(vm: AskViewModel, prefill: String? = null, onPrefillUsed: () -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    // Close the keyboard after sending so the answer or preview is in view.
    val submit = { if (input.isNotBlank()) { focus.clearFocus(); vm.ask(input) } }
    LaunchedEffect(prefill) {
        if (prefill != null) {
            input = prefill
            vm.ask(prefill)
            onPrefillUsed()
        }
    }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { spoken ->
            input = spoken
            vm.ask(spoken)
        }
    }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Ask Stash", style = MaterialTheme.typography.headlineSmall)
        Text("Check a price, or tell Stash how to change your budget.", style = MaterialTheme.typography.bodyMedium, color = StashColors.muted)
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text("headphones 40 · add gym 20") },
            isError = state.error != null,
            supportingText = state.error?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = StashColors.ink, unfocusedContainerColor = StashColors.card, focusedContainerColor = StashColors.card),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val speak = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell Stash what to do")
                    try {
                        voice.launch(speak)
                    } catch (_: ActivityNotFoundException) {
                        // No speech service on this phone; the keyboard mic still works.
                    }
                },
                shape = PillShape,
                modifier = Modifier.height(52.dp),
            ) { Text("🎤", style = MaterialTheme.typography.titleMedium) }
            Button(
                onClick = submit,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = StashColors.ink, contentColor = StashColors.background),
                modifier = Modifier.weight(1f).height(52.dp),
            ) { Text("Send", style = MaterialTheme.typography.titleMedium) }
        }

        state.question?.let { q ->
            Text(q, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(StashColors.track).padding(horizontal = 14.dp, vertical = 10.dp))
        }

        if (state.needsCategory) {
            Text("Which budget would it come from?", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.categories.forEach { c ->
                    val fam = StashColors.family(c.colorKey)
                    Text(
                        "${c.emoji} ${c.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = fam.text,
                        modifier = Modifier.clip(PillShape).background(fam.container).clickable { vm.pickCategory(c.id) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        state.chatReply?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = StashColors.family("sky").text,
                modifier = Modifier.fillMaxWidth().clip(CardShape).background(StashColors.family("sky").container).padding(16.dp))
        }

        state.proposal?.let { p ->
            val sky = StashColors.family("sky")
            Column(
                Modifier.fillMaxWidth().clip(CardShape).background(StashColors.card).border(1.5.dp, sky.bar.copy(alpha = 0.5f), CardShape).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(p.title, style = MaterialTheme.typography.titleMedium)
                p.lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                p.footer?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = StashColors.family("mint").text) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { input = ""; focus.clearFocus(); vm.apply() },
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = StashColors.ink, contentColor = StashColors.background),
                        modifier = Modifier.weight(1f),
                    ) { Text("Apply") }
                    OutlinedButton(onClick = vm::cancel, shape = PillShape, modifier = Modifier.weight(1f)) { Text("Cancel", color = StashColors.ink) }
                }
            }
        }

        state.confirmation?.let {
            val mint = StashColors.family("mint")
            Row(
                Modifier.fillMaxWidth().clip(CardShape).background(mint.container).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(it, style = MaterialTheme.typography.titleMedium, color = mint.text, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                if (state.canUndo) androidx.compose.material3.TextButton(onClick = vm::undo) { Text("Undo", color = mint.text) }
            }
        }

        if (state.thinking) Text("Thinking…", style = MaterialTheme.typography.bodyMedium, color = StashColors.muted)

        state.answer?.let { answer ->
            val fam = StashColors.family(state.colorKey)
            Text(
                answer,
                style = MaterialTheme.typography.bodyLarge,
                color = fam.text,
                modifier = Modifier.fillMaxWidth().clip(CardShape).background(fam.container).border(1.dp, fam.bar.copy(alpha = 0.4f), CardShape).padding(16.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = vm::remindOnPayday,
                    enabled = !state.reminderSaved,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = StashColors.ink, contentColor = StashColors.background),
                    modifier = Modifier.weight(1f),
                ) { Text(if (state.reminderSaved) "Reminder set" else "Remind me ${state.nextPaydayLabel}") }
                OutlinedButton(onClick = { input = ""; vm.buy() }, shape = PillShape, modifier = Modifier.weight(1f)) {
                    Text(if (state.verdict == Verdict.OK) "Buy it" else "Buy anyway", color = StashColors.ink)
                }
            }
        }
    }
}
