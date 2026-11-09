package dev.ali.stash.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.Currency
import dev.ali.stash.data.OTHER_CATEGORY_ID
import dev.ali.stash.data.StashData
import dev.ali.stash.data.ThemeMode
import dev.ali.stash.money.formatPlain
import dev.ali.stash.money.formatUsd
import dev.ali.stash.money.qepikToUsdCents
import dev.ali.stash.money.parsePlainAmount
import dev.ali.stash.ui.theme.StashColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditCategory(
    val id: Long,
    val name: String,
    val emoji: String,
    val colorKey: String,
    val limitText: String,
    val sortOrder: Int,
    val deletable: Boolean,
    val error: String? = null,
)

data class SettingsState(
    val loaded: Boolean = false,
    val rateText: String = "",
    val paydayDay: Int = 1,
    val sentText: String = "",
    val monthlySavedText: String = "",
    val goalText: String = "",
    val goalCurrency: Currency = Currency.AZN,
    val categories: List<EditCategory> = emptyList(),
    val rateError: String? = null,
    val sentError: String? = null,
    val monthlySavedError: String? = null,
    val goalError: String? = null,
    val lastWalletEventMillis: Long = 0,
    val savedMessage: String? = null,
    val totalError: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val checkInsOn: Boolean = true,
    val checkInMinutes: List<Int> = listOf(750, 1200),
)

class SettingsViewModel(private val repo: StashData) : ViewModel() {
    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state
    private var nextTempId = -1L
    private var receivedThisPeriod: Long? = null

    init {
        viewModelScope.launch {
            val s = repo.settings.first()
            val cats = repo.categories().first()
            receivedThisPeriod = repo.payday(repo.currentPeriod().first()).first()?.receivedCents
            _state.value = SettingsState(
                loaded = true,
                rateText = formatPlain(s.rateQepikPerUsd),
                paydayDay = s.paydayDay,
                sentText = formatPlain(s.monthlySentQepik),
                monthlySavedText = formatPlain(s.monthlySavedQepik),
                goalText = formatPlain(s.goalMinor),
                goalCurrency = s.goalCurrency,
                categories = cats.map { it.toEdit() },
                lastWalletEventMillis = s.lastWalletEventMillis,
                themeMode = s.themeMode,
                checkInsOn = s.checkInsOn,
                checkInMinutes = s.checkInMinutes,
            )
        }
    }

    /** Saved straight away so the whole app switches immediately. */
    fun setTheme(mode: ThemeMode) {
        _state.update { it.copy(themeMode = mode) }
        viewModelScope.launch { repo.updateSettings { it.copy(themeMode = mode) } }
    }

    fun setCheckInsOn(on: Boolean) {
        _state.update { it.copy(checkInsOn = on) }
        viewModelScope.launch { repo.updateSettings { it.copy(checkInsOn = on) } }
    }

    /** Moves one check-in by [deltaMinutes], wrapping around midnight. */
    fun moveCheckIn(index: Int, deltaMinutes: Int) = saveCheckIns { list ->
        list.mapIndexed { i, m -> if (i == index) Math.floorMod(m + deltaMinutes, 24 * 60) else m }
    }

    fun addCheckIn() = saveCheckIns { list -> if (list.size >= 3 || 1020 in list) list else list + 1020 }

    /** At least two check-ins a day stay while they're on. */
    fun removeCheckIn(index: Int) = saveCheckIns { list -> if (list.size <= 2) list else list.filterIndexed { i, _ -> i != index } }

    private fun saveCheckIns(change: (List<Int>) -> List<Int>) {
        val updated = change(_state.value.checkInMinutes).distinct().sorted()
        _state.update { it.copy(checkInMinutes = updated) }
        viewModelScope.launch { repo.updateSettings { it.copy(checkInMinutes = updated) } }
    }

    fun setRate(t: String) = _state.update { it.copy(rateText = t, rateError = null, savedMessage = null) }
    fun setPayday(day: Int) = _state.update { it.copy(paydayDay = day.coerceIn(1, 31), savedMessage = null) }
    fun setSent(t: String) = _state.update { it.copy(sentText = t, sentError = null, savedMessage = null) }
    fun setMonthlySaved(t: String) = _state.update { it.copy(monthlySavedText = t, monthlySavedError = null, savedMessage = null) }
    fun setGoal(t: String) = _state.update { it.copy(goalText = t, goalError = null, savedMessage = null) }
    fun setGoalCurrency(c: Currency) = _state.update { it.copy(goalCurrency = c, savedMessage = null) }
    fun setName(id: Long, t: String) = edit(id) { it.copy(name = t, error = null) }
    fun setEmoji(id: Long, t: String) = edit(id) { it.copy(emoji = t) }
    fun setColor(id: Long, key: String) = edit(id) { it.copy(colorKey = key) }
    fun setLimit(id: Long, t: String) {
        edit(id) { it.copy(limitText = t, error = null) }
        _state.update { it.copy(totalError = null) }
    }

    fun addCategory() = _state.update { s ->
        val used = s.categories.map { it.colorKey }.toSet()
        val color = StashColors.familyKeys.firstOrNull { it !in used } ?: StashColors.familyKeys.first()
        val sort = (s.categories.maxOfOrNull { it.sortOrder } ?: 0) + 1
        s.copy(categories = s.categories + EditCategory(nextTempId--, "", "✨", color, "", sort, deletable = true), savedMessage = null)
    }

    /** Deletes straight away; its spending moves to Other. Unsaved new rows are just dropped. */
    fun delete(id: Long) {
        if (id == OTHER_CATEGORY_ID) return
        _state.update { s -> s.copy(categories = s.categories.filterNot { it.id == id }) }
        if (id > 0) viewModelScope.launch { repo.deleteCategory(id) }
    }

    fun save(): Boolean {
        val s = _state.value
        val rate = parsePlainAmount(s.rateText)?.takeIf { it in 100..1000 }
        val sent = parsePlainAmount(s.sentText)?.takeIf { it > 0 }
        val monthlySaved = parsePlainAmount(s.monthlySavedText)
        val goal = parsePlainAmount(s.goalText)?.takeIf { it > 0 }
        val cats = s.categories.map { c ->
            when {
                c.name.isBlank() -> c.copy(error = "Give it a name")
                parsePlainAmount(c.limitText) == null -> c.copy(error = "Enter an amount like 88")
                else -> c.copy(error = null)
            }
        }
        _state.update {
            it.copy(
                rateError = if (rate == null) "Enter a rate between 1.00 and 10.00" else null,
                sentError = if (sent == null) "Enter an amount like 300" else null,
                monthlySavedError = if (monthlySaved == null) "Enter an amount like 200" else null,
                goalError = if (goal == null) "Enter an amount like 1500" else null,
                categories = cats,
                savedMessage = null,
            )
        }
        if (rate == null || sent == null || monthlySaved == null || goal == null || cats.any { it.error != null }) return false
        val money = receivedThisPeriod ?: qepikToUsdCents(sent, rate)
        val total = cats.sumOf { parsePlainAmount(it.limitText)!! }
        if (total > money) {
            _state.update { it.copy(totalError = "Your limits add up to ${formatUsd(total)}, more than the ${formatUsd(money)} you get. Lower some first.") }
            return false
        }
        viewModelScope.launch {
            cats.forEach { c ->
                val id = repo.upsertCategory(
                    CategoryEntity(
                        id = c.id.coerceAtLeast(0),
                        name = c.name.trim(),
                        emoji = c.emoji.ifBlank { "✨" },
                        colorKey = c.colorKey,
                        limitCents = parsePlainAmount(c.limitText)!!,
                        sortOrder = c.sortOrder,
                    ),
                )
                if (c.id < 0) edit(c.id) { it.copy(id = id) }
            }
            repo.updateSettings {
                it.copy(
                    rateQepikPerUsd = rate,
                    paydayDay = s.paydayDay,
                    monthlySentQepik = sent,
                    monthlySavedQepik = monthlySaved,
                    goalMinor = goal,
                    goalCurrency = s.goalCurrency,
                )
            }
            _state.update { it.copy(savedMessage = "Saved") }
        }
        return true
    }

    private fun edit(id: Long, change: (EditCategory) -> EditCategory) =
        _state.update { s -> s.copy(categories = s.categories.map { if (it.id == id) change(it) else it }, savedMessage = null) }

    private fun CategoryEntity.toEdit() =
        EditCategory(id, name, emoji, colorKey, formatPlain(limitCents), sortOrder, deletable = id != OTHER_CATEGORY_ID)
}
