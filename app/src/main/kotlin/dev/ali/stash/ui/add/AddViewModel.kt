package dev.ali.stash.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.OTHER_CATEGORY_ID
import dev.ali.stash.data.Source
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.parseAmountInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddState(
    val text: String = "",
    val selectedCategoryId: Long? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val error: String? = null,
    val editingId: Long? = null,
)

/** [suggest] maps a note or merchant to a category id (shop rules, then AI). Wired in once the AI layer exists. */
class AddViewModel(
    private val repo: StashData,
    private val suggest: (suspend (String) -> Long?)? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(AddState())
    val state: StateFlow<AddState> = _state
    private var editing: TransactionEntity? = null
    private var userPicked = false
    private var suggestJob: Job? = null

    init {
        viewModelScope.launch { repo.categories().collect { cats -> _state.update { it.copy(categories = cats) } } }
    }

    fun onText(text: String) {
        _state.update { it.copy(text = text, error = null) }
        val s = suggest ?: return
        if (userPicked) return
        suggestJob?.cancel()
        suggestJob = viewModelScope.launch {
            delay(300)
            val note = parseAmountInput(text)?.note ?: text.trim()
            if (note.isBlank()) return@launch
            s(note.lowercase())?.let { id -> if (!userPicked) _state.update { it.copy(selectedCategoryId = id) } }
        }
    }

    fun selectCategory(id: Long) {
        userPicked = true
        suggestJob?.cancel()
        _state.update { it.copy(selectedCategoryId = id) }
    }

    fun load(existingId: Long) {
        viewModelScope.launch {
            val t = repo.transaction(existingId) ?: return@launch
            editing = t
            userPicked = true
            val amount = if (t.amountCents % 100 == 0L) (t.amountCents / 100).toString() else "%d.%02d".format(t.amountCents / 100, t.amountCents % 100)
            val label = if (t.source == Source.MANUAL) t.note else ""
            _state.update {
                it.copy(
                    text = if (t.amountCents == 0L) label else listOf(amount, label).filter(String::isNotBlank).joinToString(" "),
                    selectedCategoryId = t.categoryId,
                    editingId = t.id,
                    error = null,
                )
            }
        }
    }

    /** Validates synchronously; returns false and sets an error when the text has no positive amount. */
    fun save(): Boolean {
        val input = parseAmountInput(_state.value.text)
        if (input == null) {
            _state.update { it.copy(error = "Add an amount, like 12 lunch") }
            return false
        }
        val s = _state.value
        val categoryId = s.selectedCategoryId ?: OTHER_CATEGORY_ID
        val categoryName = s.categories.firstOrNull { it.id == categoryId }?.name ?: "Other"
        val existing = editing
        viewModelScope.launch {
            if (existing == null) {
                repo.addTransaction(
                    TransactionEntity(
                        amountCents = input.amountCents,
                        merchant = input.note.ifBlank { categoryName },
                        note = input.note,
                        categoryId = categoryId,
                        source = Source.MANUAL,
                        timestampMillis = repo.now(),
                    ),
                )
            } else {
                repo.updateTransaction(
                    existing.copy(
                        amountCents = input.amountCents,
                        merchant = if (existing.source == Source.MANUAL) input.note.ifBlank { categoryName } else existing.merchant,
                        note = input.note,
                        categoryId = categoryId,
                        needsReview = false,
                    ),
                )
            }
        }
        return true
    }

    fun delete() {
        val id = editing?.id ?: return
        viewModelScope.launch { repo.deleteTransaction(id) }
    }
}
