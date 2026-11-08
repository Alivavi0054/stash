package dev.ali.stash.ui.ask

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.ai.AiGuard
import dev.ali.stash.ai.Assistant
import dev.ali.stash.ai.Categorizer
import dev.ali.stash.ai.CategoryEmoji
import dev.ali.stash.ai.CategoryHints
import dev.ali.stash.ai.Command
import dev.ali.stash.ai.CommandParser
import dev.ali.stash.ai.Templates
import dev.ali.stash.budget.AffordCalculator
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.BudgetPlanner
import dev.ali.stash.budget.PlanStyle
import dev.ali.stash.budget.Verdict
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.OTHER_CATEGORY_ID
import dev.ali.stash.data.Source
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.AmountInput
import dev.ali.stash.money.formatUsd
import dev.ali.stash.money.periodFor
import dev.ali.stash.wallet.normalizeMerchant
import dev.ali.stash.ui.theme.StashColors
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
    val proposal: Proposal? = null,
    val chatReply: String? = null,
    val canUndo: Boolean = false,
)

/** A change Stash wants to make; nothing happens until the owner taps Apply. */
data class Proposal(val title: String, val lines: List<String> = emptyList(), val footer: String? = null)

class AskViewModel(
    private val repo: StashData,
    private val categorizer: Categorizer,
    private val assistant: Assistant,
) : ViewModel() {
    private val _state = MutableStateFlow(AskState())
    val state: StateFlow<AskState> = _state
    private var pending: AmountInput? = null
    private var checkedCategory: CategoryEntity? = null

    private var pendingChange: (suspend () -> String)? = null
    private var pendingUndoable = false
    private var undoSnapshot: List<CategoryEntity>? = null

    /** Understands commands (add/remove/set/plan) and price checks. Clear commands skip the model. */
    fun ask(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        pending = null
        pendingChange = null
        _state.value = AskState(question = t, thinking = true)
        viewModelScope.launch {
            val cats = repo.categories().first()
            val names = cats.map { it.name }
            val rules = CommandParser.parseRules(t, names)
            val command = if (rules != null && rules !is Command.Afford) rules else {
                val ai = if (assistant.isReady) CommandParser.fromAiJson(assistant.phrase(CommandParser.aiPrompt(t, names)), t, names) else null
                ai ?: rules
            }
            when (command) {
                null -> _state.value = chat(t, cats)
                is Command.Afford -> startAfford(command.input, cats)
                else -> propose(command, cats)
            }
        }
    }

    /** Free questions ("does candy count as food?") answered by the model from the owner's real numbers. */
    private suspend fun chat(question: String, cats: List<CategoryEntity>): AskState {
        if (!assistant.isReady) return AskState(question = question, error = HELP)
        val period = repo.currentPeriod().first()
        val summary = BudgetEngine.summarize(cats, repo.transactionsIn(period).first(), repo.periodMoneyCents(period).first())
        val facts = summary.categories.map { s ->
            "${s.category.emoji} ${s.category.name}: limit ${formatUsd(s.category.limitCents)}, spent ${formatUsd(s.spentCents)}, left ${formatUsd(s.leftCents)}"
        } + "Money left this month: ${formatUsd(summary.leftCents)} of ${formatUsd(summary.periodMoneyCents)}" +
            "What the categories mean: ${CategoryHints.describe(cats.map { it.name })}" +
            "To change limits, the owner can type things like \"make supermarket higher\" or \"move 10 from food to supermarket\"."
        val reply = assistant.phrase(Templates.chatPrompt(question, facts))?.trim()
        return if (reply != null && !AiGuard.claimsAction(reply) && AiGuard.acceptPhrase(reply, facts + question, maxSentences = 3)) AskState(question = question, chatReply = reply)
        else AskState(question = question, error = HELP)
    }

    fun apply() {
        val change = pendingChange ?: return
        pendingChange = null
        val undoable = pendingUndoable
        viewModelScope.launch {
            val before = repo.categories().first()
            val message = change()
            undoSnapshot = if (undoable) before else null
            _state.value = AskState(confirmation = message, canUndo = undoable)
        }
    }

    /** Puts every limit back the way it was before the last applied change, and removes a category it added. */
    fun undo() {
        val snapshot = undoSnapshot ?: return
        undoSnapshot = null
        viewModelScope.launch {
            val byId = snapshot.associateBy { it.id }
            repo.categories().first().forEach { c ->
                val old = byId[c.id]
                when {
                    old == null -> repo.deleteCategory(c.id)
                    old.limitCents != c.limitCents -> repo.upsertCategory(old)
                }
            }
            _state.value = AskState(confirmation = "Undone")
        }
    }

    fun cancel() {
        pendingChange = null
        _state.value = AskState()
    }

    private suspend fun propose(command: Command, cats: List<CategoryEntity>) {
        fun byName(n: String) = cats.first { it.name == n }
        fun line(c: CategoryEntity, newLimit: Long) = "${c.emoji} ${c.name}  ${formatUsd(c.limitCents)} → ${formatUsd(newLimit)}"
        val q = _state.value.question
        when (command) {
            is Command.RemoveCategory -> {
                val c = byName(command.name)
                if (c.id == OTHER_CATEGORY_ID) {
                    _state.value = AskState(question = q, error = "Other can't be removed. It catches everything else.")
                    return
                }
                show(q, Proposal("Remove ${c.emoji} ${c.name}?", listOf("Its spending moves to Other. This can't be undone.")), undoable = false) {
                    repo.deleteCategory(c.id)
                    "Removed ${c.name}"
                }
            }
            is Command.AddCategory -> {
                if (cats.any { it.name.equals(command.name, ignoreCase = true) }) {
                    _state.value = AskState(question = q, error = "You already have ${command.name}.")
                    return
                }
                val emoji = CategoryEmoji.guess(command.name)
                val used = cats.map { it.colorKey }.toSet()
                val color = StashColors.familyKeys.firstOrNull { it !in used } ?: StashColors.familyKeys.first()
                val draft = CategoryEntity(id = NEW_ID, name = command.name, emoji = emoji, colorKey = color, limitCents = 0, sortOrder = (cats.maxOfOrNull { it.sortOrder } ?: 0) + 1)
                proposeFitted(q, cats, draft, command.limitCents ?: DEFAULT_NEW_LIMIT, { "Add $emoji ${command.name}, ${formatUsd(it)} a month?" }) { "Added ${command.name}" }
            }
            is Command.SetLimit -> {
                val c = byName(command.name)
                proposeFitted(q, cats, c, command.limitCents, { "Change ${c.name}'s limit?" }) { "${c.name} is now ${formatUsd(it)} a month" }
            }
            is Command.AdjustLimit -> {
                val c = byName(command.name)
                val step = command.amountCents ?: if (command.up) (c.limitCents * 20 + 9_999) / 10_000 * 100 else c.limitCents * 20 / 10_000 * 100
                val newLimit = if (command.up) c.limitCents + maxOf(step, 100) else maxOf(c.limitCents - maxOf(step, 100), 0)
                proposeFitted(q, cats, c, newLimit, { "${if (command.up) "Raise" else "Lower"} ${c.name}'s limit?" }) { "${c.name} is now ${formatUsd(it)} a month" }
            }
            is Command.Teach -> {
                val c = byName(command.category)
                show(q, Proposal("Count ${command.thing} as ${c.emoji} ${c.name}?", listOf("Stash will put ${command.thing} in ${c.name} from now on.")), undoable = false) {
                    repo.saveShopRule(normalizeMerchant(command.thing), c.id)
                    "Got it: ${command.thing} go in ${c.name}"
                }
            }
            is Command.MoveLimit -> {
                val from = byName(command.from)
                val to = byName(command.to)
                val amount = command.amountCents ?: (from.limitCents * 20 / 100 / 100 * 100)
                if (amount <= 0 || amount > from.limitCents) {
                    _state.value = AskState(question = q, error = "${from.name} only has ${formatUsd(from.limitCents)} to move.")
                    return
                }
                show(q, Proposal("Move ${formatUsd(amount)} from ${from.name} to ${to.name}?", listOf(line(from, from.limitCents - amount), line(to, to.limitCents + amount)))) {
                    repo.upsertCategory(from.copy(limitCents = from.limitCents - amount))
                    repo.upsertCategory(to.copy(limitCents = to.limitCents + amount))
                    "Moved ${formatUsd(amount)} to ${to.name}"
                }
            }
            is Command.Plan -> {
                val s = repo.settings.first()
                val period = repo.currentPeriod().first()
                val prev = periodFor(period.start.minusDays(1), s.paydayDay)
                val prevTx = repo.transactionsIn(prev).first()
                val history = if (prevTx.isEmpty()) null else prevTx.groupBy { it.categoryId }.mapValues { (_, l) -> l.sumOf { it.amountCents } }
                val plan = BudgetPlanner.plan(command.style, cats, history, repo.periodMoneyCents(period).first())
                val footer = when {
                    command.style == PlanStyle.FIT -> "Total ${formatUsd(plan.limits.values.sum())} of the ${formatUsd(repo.periodMoneyCents(period).first())} you get"
                    plan.freedCents > 0 -> "≈ ${formatUsd(plan.freedCents)} more for the laptop each month"
                    plan.freedCents < 0 -> "Uses ${formatUsd(-plan.freedCents)} more of your money each month"
                    else -> null
                }
                val title = when (command.style) {
                    PlanStyle.SAVING -> "Saving plan"
                    PlanStyle.COMFORTABLE -> "Comfortable plan"
                    PlanStyle.FIT -> "Fit to your money"
                }
                if (command.style == PlanStyle.FIT && plan.freedCents == 0L) {
                    _state.value = AskState(question = q, error = "Your limits already fit the money you get.")
                    return
                }
                show(q, Proposal(title, cats.map { line(it, plan.limits.getValue(it.id)) }, footer)) {
                    cats.forEach { repo.upsertCategory(it.copy(limitCents = plan.limits.getValue(it.id))) }
                    "$title applied"
                }
            }
            is Command.Afford -> Unit
        }
    }

    /** One category gets [newLimit]; others give way so the total stays within the month's money. */
    private suspend fun proposeFitted(
        q: String?,
        cats: List<CategoryEntity>,
        target: CategoryEntity,
        newLimit: Long,
        title: (Long) -> String,
        done: (Long) -> String,
    ) {
        val money = repo.periodMoneyCents(repo.currentPeriod().first()).first()
        val isNew = target.id == NEW_ID
        val all = if (isNew) cats + target else cats
        val limits = BudgetPlanner.fitWithTarget(all, target.id, newLimit, money)
        val final = limits.getValue(target.id)
        fun line(c: CategoryEntity) = "${c.emoji} ${c.name}  " +
            (if (c.id == NEW_ID) "new → " else "${formatUsd(c.limitCents)} → ") + formatUsd(limits.getValue(c.id))
        val others = all.filter { it.id != target.id && limits.getValue(it.id) != it.limitCents }
        val footer = "Total ${formatUsd(limits.values.sum())} of the ${formatUsd(money)} you get"
        show(q, Proposal(title(final), (listOf(target) + others).map(::line), footer)) {
            all.forEach { c ->
                val l = limits.getValue(c.id)
                when {
                    c.id == NEW_ID -> repo.upsertCategory(c.copy(id = 0, limitCents = l))
                    l != c.limitCents -> repo.upsertCategory(c.copy(limitCents = l))
                }
            }
            done(final)
        }
    }

    private fun show(question: String?, proposal: Proposal, undoable: Boolean = true, change: suspend () -> String) {
        pendingChange = change
        pendingUndoable = undoable
        _state.value = AskState(question = question, proposal = proposal)
    }

    private suspend fun startAfford(input: AmountInput, cats: List<CategoryEntity>) {
        pending = input
        val id = input.note.takeIf { it.isNotBlank() }?.let { categorizer.categorize(it) }
        if (id == null) _state.update { it.copy(needsCategory = true, categories = cats, thinking = false) } else answer(id)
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

    private companion object {
        const val DEFAULT_NEW_LIMIT = 2000L
        const val NEW_ID = -1L
        const val HELP = "Try “headphones 40” to check a price, or “add gym 20”, “remove games”, “make food 100”, “make a saving plan”."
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
