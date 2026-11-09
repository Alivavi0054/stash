package dev.ali.stash.wallet

import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.CategoryStatus
import dev.ali.stash.data.OTHER_CATEGORY_ID
import dev.ali.stash.data.Source
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import kotlin.math.abs
import kotlinx.coroutines.flow.first

interface AlertSink {
    fun newMerchant(txId: Long, merchant: String, amountCents: Long, categoryName: String)
    fun budgetAlert(status: CategoryStatus, threshold: Int)
}

/** Turns one Wallet notification into a saved payment, then asks about new shops and fires budget alerts. */
class WalletIngest(
    private val repo: StashData,
    private val categorize: suspend (String) -> Long?,
    private val sink: AlertSink,
    private val allowDebugSource: Boolean = false,
) {
    suspend fun onNotification(key: String, pkg: String, title: String?, text: String?, bigText: String?, postedAt: Long) {
        when (val r = WalletParser.parse(pkg, title, text, bigText, allowDebugSource)) {
            WalletResult.Ignored -> return
            WalletResult.Unreadable -> {
                val raw = listOfNotNull(title?.takeIf { it.isNotBlank() }, (bigText ?: text)?.takeIf { it.isNotBlank() }).joinToString(": ")
                repo.addTransaction(
                    TransactionEntity(amountCents = 0, merchant = title.orEmpty(), note = raw, categoryId = OTHER_CATEGORY_ID,
                        source = Source.WALLET, timestampMillis = postedAt, notificationKey = key, needsReview = true),
                )
            }
            is WalletResult.Payment -> savePayment(key, r, postedAt)
        }
        repo.updateSettings { it.copy(lastWalletEventMillis = postedAt) }
    }

    private suspend fun savePayment(key: String, p: WalletResult.Payment, postedAt: Long) {
        if (WalletDedupe.isDuplicate(key, p, postedAt, repo.recentWalletTransactions(postedAt - DEDUPE_LOOKBACK_MS))) return
        val period = repo.currentPeriod().first()
        // Already logged by hand (Ask's "Buy it" or +) a little earlier: don't count the same purchase twice.
        val loggedByHand = repo.transactionsIn(period).first().any {
            it.source == Source.MANUAL && it.amountCents == p.amountCents && abs(it.timestampMillis - postedAt) <= MANUAL_MATCH_MS
        }
        if (loggedByHand) return

        val rule = repo.shopRule(normalizeMerchant(p.merchant))
        val categoryId = rule ?: categorize(p.merchant) ?: OTHER_CATEGORY_ID
        val id = repo.addTransaction(
            TransactionEntity(amountCents = p.amountCents, merchant = p.merchant, categoryId = categoryId, source = Source.WALLET,
                timestampMillis = postedAt, notificationKey = key, needsReview = rule == null),
        )
        val cats = repo.categories().first()
        if (rule == null) sink.newMerchant(id, p.merchant, p.amountCents, cats.firstOrNull { it.id == categoryId }?.name ?: "Other")

        val summary = BudgetEngine.summarize(cats, repo.transactionsIn(period).first(), repo.periodMoneyCents(period).first())
        val fire = BudgetEngine.alertsToFire(summary, repo.firedAlerts(period))
        if (fire.isEmpty()) return
        repo.recordAlerts(period, fire)
        fire.groupBy { it.categoryId }.forEach { (catId, keys) ->
            summary.categories.firstOrNull { it.category.id == catId }?.let { sink.budgetAlert(it, keys.maxOf { k -> k.threshold }) }
        }
    }

    private companion object {
        const val DEDUPE_LOOKBACK_MS = 600_000L
        const val MANUAL_MATCH_MS = 30 * 60_000L
    }
}
