package dev.ali.stash.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.ali.stash.container
import dev.ali.stash.wallet.normalizeMerchant
import kotlinx.coroutines.launch

/** "Yes" on a new-shop notification: keep the suggested category and remember it for that shop. */
class ConfirmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val txId = intent.getLongExtra(EXTRA_TX, -1)
        if (txId < 0) return
        val pending = goAsync()
        val c = context.container
        c.appScope.launch {
            try {
                c.repository.transaction(txId)?.let { t ->
                    c.repository.updateTransaction(t.copy(needsReview = false))
                    c.repository.saveShopRule(normalizeMerchant(t.merchant), t.categoryId)
                }
                c.notifier.cancelNewMerchant(txId)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "dev.ali.stash.CONFIRM"
        const val EXTRA_TX = "txId"
    }
}
