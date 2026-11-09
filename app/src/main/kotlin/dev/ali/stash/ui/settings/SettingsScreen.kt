package dev.ali.stash.ui.settings

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dev.ali.stash.BuildConfig
import dev.ali.stash.checkin.CheckInReceiver
import dev.ali.stash.work.DailyWorker
import dev.ali.stash.checkin.CheckIn
import dev.ali.stash.data.Currency
import dev.ali.stash.data.ThemeMode
import dev.ali.stash.ui.setup.MoneyField
import dev.ali.stash.money.paydayLabel
import dev.ali.stash.ui.theme.CardShape
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors
import dev.ali.stash.ui.theme.StashPalettes

@Composable
fun SettingsScreen(vm: SettingsViewModel, modelReady: Boolean, onWalletLog: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var listenerOn by remember { mutableStateOf(false) }
    var batteryFree by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        listenerOn = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
        batteryFree = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
        onPauseOrDispose {}
    }
    if (!state.loaded) return

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        Section("Look") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ThemeMode.SYSTEM to "Match phone", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Black", ThemeMode.NOTHING to "Nothing").forEach { (mode, label) ->
                    val selected = state.themeMode == mode
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) StashColors.background else StashColors.ink,
                        modifier = Modifier.clip(PillShape).background(if (selected) StashColors.ink else StashColors.track)
                            .clickable { vm.setTheme(mode) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Section("Daily check-ins") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Remind me to log spending", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = state.checkInsOn, onCheckedChange = vm::setCheckInsOn)
            }
            if (state.checkInsOn) {
                state.checkInMinutes.forEachIndexed { i, m ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(CheckIn.label(m), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        FilledTonalIconButton(onClick = { vm.moveCheckIn(i, -30) }) { Text("−") }
                        FilledTonalIconButton(onClick = { vm.moveCheckIn(i, +30) }) { Text("+") }
                        if (state.checkInMinutes.size > 2) TextButton(onClick = { vm.removeCheckIn(i) }) { Text("Remove", color = StashColors.muted) }
                    }
                }
                if (state.checkInMinutes.size < 3) TextButton(onClick = vm::addCheckIn) { Text("+ Add another check-in", color = StashColors.ink) }
            }
        }

        Section("Money") {
            MoneyField("Sent to you each month", "₼", state.sentText, state.sentError, vm::setSent)
            MoneyField("Parents keep for the laptop", "₼", state.monthlySavedText, state.monthlySavedError, vm::setMonthlySaved)
            OutlinedTextField(
                value = state.rateText,
                onValueChange = vm::setRate,
                label = { Text("1 USD in manat") },
                suffix = { Text(" ₼") },
                isError = state.rateError != null,
                supportingText = state.rateError?.let { { Text(it) } },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = StashColors.ink),
                modifier = Modifier.fillMaxWidth(),
            )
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

        Section("Laptop goal") {
            MoneyField("Goal", if (state.goalCurrency == Currency.USD) "$" else "₼", state.goalText, state.goalError, vm::setGoal)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Currency.entries.forEach { c ->
                    val selected = state.goalCurrency == c
                    Text(
                        if (c == Currency.AZN) "Manat ₼" else "Dollars $",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) StashColors.background else StashColors.ink,
                        modifier = Modifier.clip(PillShape).background(if (selected) StashColors.ink else StashColors.track)
                            .clickable { vm.setGoalCurrency(c) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Text("Categories", style = MaterialTheme.typography.titleMedium)
        state.categories.forEach { c -> CategoryEditor(c, vm) }
        OutlinedButton(onClick = vm::addCategory, shape = PillShape, modifier = Modifier.fillMaxWidth()) { Text("+ Add category", color = StashColors.ink) }

        state.totalError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = StashColors.family("tomato").text) }
        Button(
            onClick = { vm.save() },
            shape = PillShape,
            colors = ButtonDefaults.buttonColors(containerColor = StashColors.ink, contentColor = StashColors.background),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(state.savedMessage ?: "Save changes", style = MaterialTheme.typography.titleMedium) }

        Section("Status") {
            StatusRow("Wallet logging", if (listenerOn) "On" else "Off", if (listenerOn) null else "Turn on") {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            StatusRow("Background running", if (batteryFree) "Allowed" else "Limited", if (batteryFree) null else "Allow") {
                context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")))
            }
            StatusRow(
                "Last Wallet payment seen",
                if (state.lastWalletEventMillis == 0L) "Never" else DateUtils.getRelativeTimeSpanString(state.lastWalletEventMillis).toString(),
                null,
            ) {}
            StatusRow("AI model", if (modelReady) "Ready" else "Not installed", null) {}
            StatusRow("Glyph money ring", "Phone (3) back lights", "Add") {
                // Nothing's Manage Glyph Toys screen (system 20250829+); ignored on other phones.
                runCatching {
                    context.startActivity(Intent().setComponent(ComponentName("com.nothing.thirdparty", "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity")))
                }
            }
            if (BuildConfig.DEBUG) StatusRow("Wallet log", "Debug", "Open", onWalletLog)
            if (BuildConfig.DEBUG) StatusRow("Check-in", "Debug: send one now", "Send") {
                context.sendBroadcast(Intent(context, CheckInReceiver::class.java).setAction(CheckInReceiver.ACTION_FIRE))
            }
            if (BuildConfig.DEBUG) StatusRow("Daily check", "Debug: payday reminder and Sunday recap", "Run now") {
                WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<DailyWorker>().setInputData(workDataOf(DailyWorker.KEY_FORCE to true)).build())
            }
        }
    }
}

@Composable
private fun CategoryEditor(c: EditCategory, vm: SettingsViewModel) {
    val fam = StashColors.family(c.colorKey)
    Column(
        Modifier.fillMaxWidth().clip(CardShape).background(fam.container).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = c.emoji, onValueChange = { vm.setEmoji(c.id, it.take(4)) }, singleLine = true,
                shape = RoundedCornerShape(14.dp), modifier = Modifier.width(72.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = StashColors.card, unfocusedContainerColor = StashColors.card),
            )
            OutlinedTextField(
                value = c.name, onValueChange = { vm.setName(c.id, it) }, singleLine = true, placeholder = { Text("Name") },
                shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = StashColors.card, unfocusedContainerColor = StashColors.card),
            )
        }
        MoneyField("Monthly limit", "$", c.limitText, c.error, { vm.setLimit(c.id, it) }, fieldColor = StashColors.card)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            StashColors.familyKeys.forEach { key ->
                // Swatches always show the real colour, even in the monochrome Nothing theme.
                val swatch = StashPalettes.Light.families.getValue(key).bar
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(swatch)
                        .then(if (key == c.colorKey) Modifier.border(3.dp, StashColors.ink, CircleShape) else Modifier)
                        .clickable { vm.setColor(c.id, key) },
                )
            }
            Box(Modifier.weight(1f))
            if (c.deletable) TextButton(onClick = { vm.delete(c.id) }) { Text("Delete", color = fam.text) }
        }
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
private fun StatusRow(label: String, value: String, action: String?, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(value, style = MaterialTheme.typography.labelMedium, color = StashColors.muted)
        }
        if (action != null) TextButton(onClick = onAction) { Text(action, color = StashColors.ink) }
    }
}
