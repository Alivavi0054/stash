package dev.ali.stash.ui.ask

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.ai.AiGuard
import dev.ali.stash.ai.Assistant
import dev.ali.stash.ai.Categorizer
import dev.ali.stash.ai.Templates
import dev.ali.stash.budget.AffordCalculator
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.Verdict
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.Source
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.AmountInput
import dev.ali.stash.money.formatUsd
import dev.ali.stash.money.parseAmountInput
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AskState(
    val question: String? = null,
    val needsCategory: Boolean = false,
    val categories: List<CategoryEntity> = emptyList(),
    val thinking: Boolean = false,
    val answer: String? = null,
    val verdict: Verdict? = null,
    val colorKey: String = "sky",
    val error: String? = null,
    val nextPaydayLabel: String = "",
    val reminderSaved: Boolean = false,
    val confirmation: String? = null,
)

class AskViewModel(
    private val repo: StashData,
    private val categorizer: Categorizer,
    private val assistant: Assistant,
) : ViewModel() {
    private val _state = MutableStateFlow(AskState())
    val state: StateFlow<AskState> = _state
    private var pending: AmountInput? = null
    private var checkedCategory: CategoryEntity? = null

    fun ask(text: String) {
        val input = parseAmountInput(text)
        if (input == null) {
            _state.value = AskState(error = "Add a price, like headphones 40")
            return
        }
        pending = input
        _state.value = AskState(question = text.trim(), thinking = true)
        viewModelScope.launch {
            val cats = repo.categories().first()
            val id = input.note.takeIf { it.isNotBlank() }?.let { categorizer.categorize(it) }
            if (id == null) _state.update { it.copy(needsCategory = true, categories = cats, thinking = false) } else answer(id)
        }
    }

    fun pickCategory(id: Long) {
        _state.update { it.copy(needsCategory = false, thinking = true) }
        viewModelScope.launch { answer(id) }
    }

    fun remindOnPayday() {
        val p = pending ?: return
        val label = listOf(p.note, formatUsd(p.amountCents)).filter(String::isNotBlank).joinToString(" ")
        viewModelScope.launch {
            repo.updateSettings { it.copy(reminders = it.reminders + label) }
            _state.update { it.copy(reminderSaved = true) }
        }
    }

    /** Records the purchase in the category that was checked, then resets the screen. */
    fun buy() {
        val p = pending ?: return
        val c = checkedCategory ?: return
        viewModelScope.launch {
            repo.addTransaction(
                TransactionEntity(
                    amountCents = p.amountCents,
                    merchant = p.note.ifBlank { c.name },
                    note = p.note,
                    categoryId = c.id,
                    source = Source.MANUAL,
                    timestampMillis = repo.now(),
                ),
            )
            pending = null
            checkedCategory = null
            _state.value = AskState(confirmation = "Logged ${formatUsd(p.amountCents)} in ${c.name}")
        }
    }

    fun clear() {
        pending = null
        _state.value = AskState()
    }

    private suspend fun answer(categoryId: Long) {
        val p = pending ?: return
        val period = repo.currentPeriod().first()
        val settings = repo.settings.first()
        val summary = BudgetEngine.summarize(repo.categories().first(), repo.transactionsIn(period).first(), repo.periodMoneyCents(period).first())
        val status = summary.categories.firstOrNull { it.category.id == categoryId } ?: return
        checkedCategory = status.category
        val r = AffordCalculator.check(p.amountCents, status, summary, settings.rateQepikPerUsd, settings.monthlySavedQepik)
        val template = Templates.afford(r)
        val ai = if (assistant.isReady) assistant.phrase(Templates.prompt(r)) else null
        val text = if (ai != null && AiGuard.acceptPhrase(ai, Templates.facts(r))) ai else template
        _state.update {
            it.copy(
                thinking = false,
                answer = text,
                verdict = r.verdict,
                colorKey = status.category.colorKey,
                nextPaydayLabel = period.endExclusive.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)),
            )
        }
    }
}
