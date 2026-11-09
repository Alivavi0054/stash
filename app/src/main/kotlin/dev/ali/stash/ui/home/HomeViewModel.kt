package dev.ali.stash.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.BudgetSummary
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.Period
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HomeState(
    val summary: BudgetSummary,
    val recent: List<TransactionEntity>,
    val reviewCount: Int,
    val paydayLogged: Boolean,
    val feesCents: Long?,
    val listenerEnabled: Boolean,
    val today: LocalDate,
    val period: Period,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(repo: StashData) : ViewModel() {
    val state: StateFlow<HomeState?> = repo.currentPeriod().flatMapLatest { p ->
        combine(repo.categories(), repo.transactionsIn(p), repo.periodMoneyCents(p), repo.payday(p), repo.needsReview()) { cats, txs, money, payday, review ->
            HomeState(
                summary = BudgetEngine.summarize(cats, txs, money),
                recent = txs.filter { it.amountCents > 0 }.take(5), // unreadable $0 payments live in "Needs a look"
                reviewCount = review.size,
                paydayLogged = payday != null,
                feesCents = payday?.let { it.expectedCents - it.receivedCents },
                listenerEnabled = true,
                today = repo.today(),
                period = p,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
