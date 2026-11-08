package dev.ali.stash.wallet

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class WalletListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        // shortcut: logs any wallet-ish package until milestone 0 confirms the exact Wallet package name.
        if (!pkg.contains("wallet") && pkg != "com.google.android.gms") return
        val extras = sbn.notification.extras
        WalletDebugLog.append(
            this,
            WalletDebugLog.format(
                pkg,
                extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
                sbn.postTime,
            ),
        )
    }
}
