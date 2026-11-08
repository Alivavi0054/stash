package dev.ali.stash.ui.payday

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.data.Currency
import dev.ali.stash.data.JarEntryEntity
import dev.ali.stash.data.PaydayEntity
import dev.ali.stash.data.StashData
import dev.ali.stash.money.Period
import dev.ali.stash.money.formatPlain
import dev.ali.stash.money.parsePlainAmount
import dev.ali.stash.money.periodFor
import dev.ali.stash.money.qepikToUsdCents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaydayState(
    val loaded: Boolean = false,
    val receivedText: String = "",
    val expectedCents: Long = 0,
    val feesCents: Long? = null,
    val parentsSaved: Boolean = true,
    val monthlySavedQepik: Long = 0,
    val leftoverCents: Long = 0,
    val moveLeftover: Boolean = true,
    val error: String? = null,
)

class PaydayViewModel(private val repo: StashData) : ViewModel() {
    private val _state = MutableStateFlow(PaydayState())
    val state: StateFlow<PaydayState> = _state
    private var period: Period? = null

    init {
        viewModelScope.launch {
            val s = repo.settings.first()
            val p = repo.currentPeriod().first()
            period = p
            val expected = qepikToUsdCents(s.monthlySentQepik, s.rateQepikPerUsd)
            // Leftover only counts when the previous period was tracked; otherwise its whole budget looks unspent.
            val prev = periodFor(p.start.minusDays(1), s.paydayDay)
            val leftover = if (repo.payday(prev).first() == null) 0L else {
                BudgetEngine.summarize(repo.categories().first(), repo.transactionsIn(prev).first(), repo.periodMoneyCents(prev).first())
                    .leftCents.coerceAtLeast(0)
            }
            _state.value = PaydayState(
                loaded = true,
                receivedText = formatPlain(expected),
                expectedCents = expected,
                feesCents = 0,
                monthlySavedQepik = s.monthlySavedQepik,
                leftoverCents = leftover,
            )
        }
    }

    fun onReceived(text: String) = _state.update { s ->
        val received = parsePlainAmount(text)
        s.copy(receivedText = text, error = null, feesCents = received?.let { s.expectedCents - it })
    }

    fun setParentsSaved(on: Boolean) = _state.update { it.copy(parentsSaved = on) }
    fun setMoveLeftover(on: Boolean) = _state.update { it.copy(moveLeftover = on) }

    fun save(): Boolean {
        val s = _state.value
        val p = period ?: return false
        val received = parsePlainAmount(s.receivedText)?.takeIf { it > 0 }
        if (received == null) {
            _state.update { it.copy(error = "Enter the dollars that arrived, like 172.40") }
            return false
        }
        viewModelScope.launch {
            repo.savePayday(PaydayEntity(p.start.toString(), receivedCents = received, expectedCents = s.expectedCents))
            val now = repo.now()
            if (s.parentsSaved && s.monthlySavedQepik > 0) {
                repo.addJarEntry(JarEntryEntity(amountMinor = s.monthlySavedQepik, currency = Currency.AZN, dateMillis = now, note = "From parents"))
            }
            if (s.moveLeftover && s.leftoverCents > 0) {
                repo.addJarEntry(JarEntryEntity(amountMinor = s.leftoverCents, currency = Currency.USD, dateMillis = now, note = "Leftover"))
            }
        }
        return true
    }
}
