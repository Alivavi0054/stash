package dev.ali.stash.ui.home

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ali.stash.budget.Pace
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.formatUsd
import dev.ali.stash.ui.add.AddSheet
import dev.ali.stash.ui.add.AddViewModel
import dev.ali.stash.ui.components.CategoryCard
import dev.ali.stash.ui.components.DotText
import dev.ali.stash.ui.components.PillBar
import dev.ali.stash.ui.components.pressScale
import dev.ali.stash.ui.theme.FabShape
import dev.ali.stash.ui.theme.PillShape
import dev.ali.stash.ui.theme.StashColors
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    repo: StashData,
    suggest: (suspend (String) -> Long?)?,
    onReview: () -> Unit,
    onPayday: () -> Unit,
    onFixLimits: () -> Unit = {},
    startAdd: Boolean = false,
    onStartAddHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val loaded by vm.state.collectAsStateWithLifecycle()
    var listenerOn by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        listenerOn = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
        onPauseOrDispose {}
    }
    var sheetOpen by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var sheetNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(startAdd) {
        if (startAdd) {
            editId = null; sheetNonce++; sheetOpen = true
            onStartAddHandled()
        }
    }

    val state = loaded ?: return
    HomeContent(
        state = state.copy(listenerEnabled = listenerOn),
        onAdd = { editId = null; sheetNonce++; sheetOpen = true },
        onOpenTransaction = { id -> editId = id; sheetNonce++; sheetOpen = true },
        onReview = onReview,
        onPayday = onPayday,
        onEnableListener = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
        onFixLimits = onFixLimits,
    )
    if (sheetOpen) {
        val addVm = viewModel(key = "add-$sheetNonce") { AddViewModel(repo, suggest) }
        val id = editId
        remember(addVm, id) { if (id != null) addVm.load(id); true }
        AddSheet(addVm, onDismiss = { sheetOpen = false })
    }
}

@Composable
fun HomeContent(
    state: HomeState,
    onAdd: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onReview: () -> Unit = {},
    onPayday: () -> Unit = {},
    onEnableListener: () -> Unit = {},
    onFixLimits: () -> Unit = {},
) {
    val s = state.summary
    val limitsTotal = s.categories.sumOf { it.category.limitCents }
    val overBudget = limitsTotal > s.periodMoneyCents
    val fabInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val daysLeft = ChronoUnit.DAYS.between(state.today, state.period.endExclusive)
            Row {
                Text(state.today.month.getDisplayName(TextStyle.FULL, Locale.US), style = MaterialTheme.typography.labelMedium, color = StashColors.muted, modifier = Modifier.weight(1f))
                Text("$daysLeft ${if (daysLeft == 1L) "day" else "days"} left", style = MaterialTheme.typography.labelMedium, color = StashColors.muted)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (StashColors.isNothing) {
                    DotText(formatUsd(s.leftCents), if (s.leftCents < 0) StashColors.accent else StashColors.ink, Modifier.padding(bottom = 4.dp), dot = 5.dp, gap = 2.dp)
                } else {
                    Text(formatUsd(s.leftCents), style = MaterialTheme.typography.displaySmall)
                }
                Text("left of ${formatUsd(s.periodMoneyCents)}", style = MaterialTheme.typography.bodyLarge, color = StashColors.muted, modifier = Modifier.padding(bottom = 6.dp))
            }
            val usedFraction = if (s.periodMoneyCents <= 0) 1f else s.spentCents.toFloat() / s.periodMoneyCents
            PillBar(usedFraction, StashColors.ink, trackColor = StashColors.track, height = 14.dp)
            val allowance = Pace.dailyAllowance(s.leftCents, state.today, state.period)
            Text(
                "≈ ${formatUsd(allowance.perDayCents)} a day for ${allowance.daysLeft} ${if (allowance.daysLeft == 1) "day" else "days"}",
                style = MaterialTheme.typography.bodyMedium,
                color = StashColors.muted,
            )

            if (overBudget || !state.listenerEnabled || state.reviewCount > 0 || !state.paydayLogged || state.feesCents != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (overBudget) Chip("Limits add up to ${formatUsd(limitsTotal)} · Fix", StashColors.family("tomato").container, StashColors.family("tomato").text, onFixLimits)
                    if (!state.listenerEnabled) Chip("Turn on Wallet logging", StashColors.family("tomato").container, StashColors.family("tomato").text, onEnableListener)
                    if (state.reviewCount > 0) Chip("Needs a look (${state.reviewCount})", StashColors.family("sunflower").container, StashColors.family("sunflower").text, onReview)
                    if (!state.paydayLogged) Chip("Log payday", StashColors.family("mint").container, StashColors.family("mint").text, onPayday)
                    state.feesCents?.let { Chip("Transfer fees: ${formatUsd(it)}", StashColors.card, StashColors.muted) {} }
                }
            }

            val dayFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
            s.categories.forEach { st ->
                val runOut = Pace.runOutDate(st.spentCents, st.category.limitCents, state.today, state.period)
                CategoryCard(st, paceNote = runOut?.let { "At this pace, runs out ${it.format(dayFmt)}" })
            }

            if (state.recent.isNotEmpty()) {
                Text("Recent", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                val emojiById = s.categories.associate { it.category.id to it.category.emoji }
                state.recent.forEach { t -> RecentRow(t, emojiById[t.categoryId] ?: "🛍") { onOpenTransaction(t.id) } }
            }
            Spacer(Modifier.height(88.dp))
        }
        FloatingActionButton(
            onClick = onAdd,
            interactionSource = fabInteraction,
            shape = FabShape,
            containerColor = StashColors.accent,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(56.dp).pressScale(fabInteraction, dev.ali.stash.ui.components.rememberReduceMotion()),
        ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
    }
}

@Composable
private fun Chip(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = fg,
        modifier = Modifier.clip(PillShape).background(bg).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
private fun RecentRow(t: TransactionEntity, emoji: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(PillShape).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(emoji)
        Text(t.merchant.ifBlank { "Unknown" }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text("-" + formatUsd(t.amountCents), style = MaterialTheme.typography.bodyLarge)
    }
}
