package dev.ali.stash.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.Currency
import dev.ali.stash.data.JarEntryEntity
import dev.ali.stash.data.StashData
import dev.ali.stash.money.formatUsd
import dev.ali.stash.money.parsePlainAmount
import dev.ali.stash.money.qepikToUsdCents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SetupCategory(val category: CategoryEntity, val limitText: String)

data class SetupState(
    val monthlySentText: String = "300",
    val monthlySavedText: String = "200",
    val expectedUsdLabel: String = "",
    val paydayDay: Int = 1,
    val categories: List<SetupCategory> = emptyList(),
    val goalText: String = "1500",
    val savedText: String = "",
    val sentError: String? = null,
    val monthlySavedError: String? = null,
    val goalError: String? = null,
    val savedError: String? = null,
    val limitErrors: Map<Long, String> = emptyMap(),
    val rateQepikPerUsd: Long = 170,
)

class SetupViewModel(private val repo: StashData) : ViewModel() {
    private val _state = MutableStateFlow(SetupState())
    val state: StateFlow<SetupState> = _state

    init {
        viewModelScope.launch {
            val s = repo.settings.first()
            val cats = repo.categories().first()
            _state.update {
                it.copy(
                    rateQepikPerUsd = s.rateQepikPerUsd,
                    paydayDay = s.paydayDay,
                    categories = cats.map { c -> SetupCategory(c, plain(c.limitCents)) },
                ).withExpected()
            }
        }
    }

    fun setMonthlySent(text: String) = _state.update { it.copy(monthlySentText = text, sentError = null).withExpected() }
    fun setMonthlySaved(text: String) = _state.update { it.copy(monthlySavedText = text, monthlySavedError = null) }
    fun setPayday(day: Int) = _state.update { it.copy(paydayDay = day.coerceIn(1, 31)) }
    fun setGoal(text: String) = _state.update { it.copy(goalText = text, goalError = null) }
    fun setSaved(text: String) = _state.update { it.copy(savedText = text, savedError = null) }
    fun setLimit(categoryId: Long, text: String) = _state.update { s ->
        s.copy(
            categories = s.categories.map { if (it.category.id == categoryId) it.copy(limitText = text) else it },
            limitErrors = s.limitErrors - categoryId,
        )
    }

    /** Validates every field; on success writes settings, limits and the starting jar amount. */
    fun finish() {
        val s = _state.value
        val sent = parsePlainAmount(s.monthlySentText)?.takeIf { it > 0 }
        val monthlySaved = parsePlainAmount(s.monthlySavedText)
        val goal = parsePlainAmount(s.goalText)?.takeIf { it > 0 }
        val saved = if (s.savedText.isBlank()) 0L else parsePlainAmount(s.savedText)
        val limits = s.categories.associate { it.category.id to parsePlainAmount(it.limitText) }
        val limitErrors = limits.filterValues { it == null }.mapValues { "Enter an amount like 88" }
        _state.update {
            it.copy(
                sentError = if (sent == null) "Enter an amount like 300" else null,
                monthlySavedError = if (monthlySaved == null) "Enter an amount like 200" else null,
                goalError = if (goal == null) "Enter an amount like 1500" else null,
                savedError = if (saved == null) "Enter an amount like 640" else null,
                limitErrors = limitErrors,
            )
        }
        if (sent == null || monthlySaved == null || goal == null || saved == null || limitErrors.isNotEmpty()) return
        viewModelScope.launch {
            s.categories.forEach { repo.upsertCategory(it.category.copy(limitCents = limits.getValue(it.category.id)!!)) }
            if (saved > 0) repo.addJarEntry(JarEntryEntity(amountMinor = saved, currency = Currency.AZN, dateMillis = repo.now(), note = "Already saved"))
            repo.updateSettings {
                it.copy(
                    monthlySentQepik = sent,
                    monthlySavedQepik = monthlySaved,
                    paydayDay = s.paydayDay,
                    goalMinor = goal,
                    goalCurrency = Currency.AZN,
                    setupDone = true,
                )
            }
        }
    }

    private fun SetupState.withExpected(): SetupState {
        val q = parsePlainAmount(monthlySentText)
        return copy(expectedUsdLabel = if (q == null) "" else "≈ " + formatUsd(qepikToUsdCents(q, rateQepikPerUsd)))
    }

    private fun plain(minor: Long) = if (minor % 100 == 0L) (minor / 100).toString() else "%d.%02d".format(minor / 100, minor % 100)
}
