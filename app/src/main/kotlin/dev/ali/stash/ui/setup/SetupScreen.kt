package dev.ali.stash.ui.setup

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ali.stash.money.paydayLabel
import dev.ali.stash.ui.theme.CardShape
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors

@Composable
fun SetupScreen(vm: SetupViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Let's set up Stash", style = MaterialTheme.typography.headlineSmall)
        Text("A minute now, then it mostly runs itself.", style = MaterialTheme.typography.bodyMedium, color = StashColors.muted)

        Section("Money from home") {
            MoneyField("Sent to you each month", "₼", state.monthlySentText, state.sentError, vm::setMonthlySent)
            if (state.expectedUsdLabel.isNotEmpty()) Text(state.expectedUsdLabel + " before bank fees", style = MaterialTheme.typography.labelMedium, color = StashColors.muted)
            MoneyField("Parents keep for the laptop", "₼", state.monthlySavedText, state.monthlySavedError, vm::setMonthlySaved)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Money arrives on", style = MaterialTheme.typography.titleMedium)
                    Text("Your budget month starts that day", style = MaterialTheme.typography.labelMedium, color = StashColors.muted)
                }
                FilledTonalIconButton(onClick = { vm.setPayday(state.paydayDay - 1) }) { Text("−") }
                Text(paydayLabel(state.paydayDay), style = MaterialTheme.typography.titleMedium)
                FilledTonalIconButton(onClick = { vm.setPayday(state.paydayDay + 1) }) { Text("+") }
            }
        }

        Text("Monthly limits", style = MaterialTheme.typography.titleMedium)
        state.categories.forEach { c ->
            val fam = StashColors.family(c.category.colorKey)
            Column(
                Modifier.fillMaxWidth().background(fam.container, CardShape).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("${c.category.emoji}  ${c.category.name}", style = MaterialTheme.typography.titleMedium, color = fam.text)
                MoneyField("Limit", "$", c.limitText, state.limitErrors[c.category.id], { vm.setLimit(c.category.id, it) }, fieldColor = StashColors.card)
            }
        }

        Section("Laptop goal") {
            MoneyField("Goal", "₼", state.goalText, state.goalError, vm::setGoal)
            MoneyField("Already saved", "₼", state.savedText, state.savedError, vm::setSaved)
        }

        Section("Let Stash help") {
            Text("Stash reads Google Wallet payment notifications to log spending for you. Nothing leaves your phone.", style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) { Text("Allow notification access") }
            OutlinedButton(onClick = { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth()) { Text("Allow budget alerts") }
            OutlinedButton(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Keep running in the background") }
        }

        Button(
            onClick = vm::finish,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = PillShape,
            colors = ButtonDefaults.buttonColors(containerColor = StashColors.ink, contentColor = StashColors.background),
        ) { Text("Start", style = MaterialTheme.typography.titleMedium) }
        Spacer(Modifier.size(8.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(StashColors.card, CardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
fun MoneyField(
    label: String,
    unit: String,
    value: String,
    error: String?,
    onChange: (String) -> Unit,
    fieldColor: Color = StashColors.background,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        prefix = if (unit == "$") ({ Text("$") }) else null,
        suffix = if (unit == "₼") ({ Text(" ₼") }) else null,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldColor,
            unfocusedContainerColor = fieldColor,
            focusedBorderColor = StashColors.ink,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

