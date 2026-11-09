package dev.ali.stash.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.wallet.normalizeMerchant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReviewState(
    val items: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val error: String? = null,
)

/** "Needs a look": Wallet payments from new shops, and notifications Stash couldn't read. */
class ReviewViewModel(private val repo: StashData) : ViewModel() {
    private val error = MutableStateFlow<String?>(null)
    val state: StateFlow<ReviewState> = combine(repo.needsReview(), repo.categories(), error) { items, cats, err -> ReviewState(items, cats, err) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReviewState())

    /** Confirms the category and remembers it for that shop. Rows without an amount must be edited first. */
    fun pick(txId: Long, categoryId: Long) {
        viewModelScope.launch {
            val t = repo.transaction(txId) ?: return@launch
            if (t.amountCents <= 0) {
                error.value = "Add the amount first"
                return@launch
            }
            error.value = null
            repo.updateTransaction(t.copy(categoryId = categoryId, needsReview = false))
            repo.saveShopRule(normalizeMerchant(t.merchant), categoryId)
        }
    }

    fun delete(txId: Long) {
        viewModelScope.launch { repo.deleteTransaction(txId) }
    }

}
