package dev.ali.stash.ui.jar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.data.Currency
import dev.ali.stash.data.JarEntryEntity
import dev.ali.stash.data.StashData
import dev.ali.stash.jar.JarCalculator
import dev.ali.stash.jar.JarStatus
import dev.ali.stash.money.formatAzn
import dev.ali.stash.money.formatUsd
import dev.ali.stash.money.parsePlainAmount
import dev.ali.stash.money.qepikToUsdCents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JarState(
    val status: JarStatus,
    val totalLabel: String,
    val subLabel: String,
    val progressLabel: String,
    val entries: List<JarEntryEntity>,
)

class JarViewModel(private val repo: StashData) : ViewModel() {
    val state: StateFlow<JarState?> = combine(repo.jarEntries(), repo.settings) { entries, s ->
        val st = JarCalculator.status(entries, s.goalMinor, s.goalCurrency, s.rateQepikPerUsd, s.monthlySavedQepik)
        fun usd(q: Long) = formatUsd(qepikToUsdCents(q, s.rateQepikPerUsd))
        JarState(
            status = st,
            totalLabel = formatAzn(st.totalQepik),
            subLabel = "of ${formatAzn(st.goalQepik)} · ${usd(st.totalQepik)} of ${usd(st.goalQepik)}",
            progressLabel = when (val m = st.monthsLeft) {
                0 -> "Goal reached"
                null -> "${st.percent}%"
                1 -> "${st.percent}% · about 1 month to go"
                else -> "${st.percent}% · about $m months to go"
            },
            entries = entries,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val addError = MutableStateFlow<String?>(null)

    fun add(text: String, currency: Currency): Boolean {
        val minor = parsePlainAmount(text)?.takeIf { it > 0 }
        if (minor == null) {
            addError.value = "Enter an amount like 20"
            return false
        }
        addError.value = null
        viewModelScope.launch { repo.addJarEntry(JarEntryEntity(amountMinor = minor, currency = currency, dateMillis = repo.now(), note = "Added")) }
        return true
    }
}
