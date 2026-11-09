package dev.ali.stash.wallet

import dev.ali.stash.data.TransactionEntity
import kotlin.math.abs

/** Wallet can re-post or update one payment's notification; count it once. */
object WalletDedupe {
    private const val WINDOW_MS = 120_000L

    fun isDuplicate(key: String, payment: WalletResult.Payment, postedAt: Long, recent: List<TransactionEntity>): Boolean {
        val shop = normalizeMerchant(payment.merchant)
        return recent.any { t ->
            t.notificationKey == key ||
                (t.amountCents == payment.amountCents && normalizeMerchant(t.merchant) == shop && abs(t.timestampMillis - postedAt) <= WINDOW_MS)
        }
    }
}
