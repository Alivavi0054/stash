package dev.ali.stash.wallet

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.ali.stash.BuildConfig
import dev.ali.stash.container
import kotlinx.coroutines.launch

class WalletListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg !in WALLET_PACKAGES && !(BuildConfig.DEBUG && pkg == DEBUG_PACKAGE)) return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        // Debug builds keep the raw log so the real Wallet wording can be checked after the first real payment.
        if (BuildConfig.DEBUG) WalletDebugLog.append(this, WalletDebugLog.format(pkg, title, text, bigText, sbn.postTime))
        val c = container
        c.appScope.launch { c.walletIngest.onNotification(sbn.key, pkg, title, text, bigText, sbn.postTime) }
    }
}
