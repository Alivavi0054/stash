package dev.ali.stash.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.ali.stash.MainActivity
import dev.ali.stash.R
import dev.ali.stash.budget.CategoryStatus
import dev.ali.stash.checkin.CheckInMessage
import dev.ali.stash.money.formatUsd
import dev.ali.stash.wallet.AlertSink

class Notifier(private val context: Context) : AlertSink {
    fun createChannels() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_ALERTS, "Budget alerts", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CH_WALLET, "New shops", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CH_PAYDAY, "Payday", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CH_RECAP, "Weekly recap", NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CH_CHECKIN, "Daily check-ins", NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }

    fun payday(reminders: Set<String>) {
        val text = if (reminders.isEmpty()) "Log the dollars that arrived and grow the laptop jar."
        else "Log the dollars that arrived. You wanted: ${reminders.joinToString(", ")}."
        post(
            ID_PAYDAY,
            NotificationCompat.Builder(context, CH_PAYDAY)
                .setSmallIcon(R.drawable.ic_stat_stash)
                .setContentTitle("Payday")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openApp(OPEN_PAYDAY))
                .setAutoCancel(true)
                .build(),
        )
    }

    override fun newMerchant(txId: Long, merchant: String, amountCents: Long, categoryName: String) {
        val yes = PendingIntent.getBroadcast(
            context,
            txId.toInt(),
            Intent(context, ConfirmReceiver::class.java).setAction(ConfirmReceiver.ACTION).putExtra(ConfirmReceiver.EXTRA_TX, txId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        post(
            newMerchantId(txId),
            NotificationCompat.Builder(context, CH_WALLET)
                .setSmallIcon(R.drawable.ic_stat_stash)
                .setContentTitle("$merchant, ${formatUsd(amountCents)}")
                .setContentText("Is this $categoryName?")
                .addAction(0, "Yes", yes)
                .addAction(0, "Change", openApp(OPEN_REVIEW))
                .setContentIntent(openApp(OPEN_REVIEW))
                .setAutoCancel(true)
                .build(),
        )
    }

    override fun budgetAlert(status: CategoryStatus, threshold: Int) {
        val c = status.category
        val text = if (threshold >= 100) {
            if (status.leftCents < 0) "${c.emoji} ${c.name}: over by ${formatUsd(-status.leftCents)}" else "${c.emoji} ${c.name}: limit reached"
        } else {
            "${c.emoji} ${c.name}: ${formatUsd(status.spentCents)} of ${formatUsd(c.limitCents)}, ${formatUsd(status.leftCents)} left"
        }
        post(
            ID_ALERT_BASE + c.id.toInt(),
            NotificationCompat.Builder(context, CH_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_stash)
                .setContentTitle(if (threshold >= 100) "Budget used up" else "Heads up")
                .setContentText(text)
                .setContentIntent(openApp(OPEN_HOME))
                .setAutoCancel(true)
                .build(),
        )
    }

    fun cancelNewMerchant(txId: Long) = NotificationManagerCompat.from(context).cancel(newMerchantId(txId))

    private fun newMerchantId(txId: Long) = ID_MERCHANT_BASE + (txId % 100_000).toInt()

    fun checkIn(m: CheckInMessage) {
        post(
            ID_CHECKIN,
            NotificationCompat.Builder(context, CH_CHECKIN)
                .setSmallIcon(R.drawable.ic_stat_stash)
                .setContentTitle(m.title)
                .setContentText(m.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(m.text))
                .addAction(0, "Add spending", openApp(OPEN_ADD))
                .setContentIntent(openApp(OPEN_HOME))
                .setAutoCancel(true)
                .build(),
        )
    }

    fun recap(text: String) {
        post(
            ID_RECAP,
            NotificationCompat.Builder(context, CH_RECAP)
                .setSmallIcon(R.drawable.ic_stat_stash)
                .setContentTitle("Your week")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openApp(OPEN_HOME))
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun openApp(target: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            target.hashCode(),
            Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN, target).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun post(id: Int, n: android.app.Notification) {
        val nm = NotificationManagerCompat.from(context)
        if (nm.areNotificationsEnabled()) {
            try {
                nm.notify(id, n)
            } catch (_: SecurityException) {
                // POST_NOTIFICATIONS revoked between the check and the call; nothing to do.
            }
        }
    }

    companion object {
        const val CH_ALERTS = "alerts"
        const val CH_WALLET = "wallet"
        const val CH_PAYDAY = "payday"
        const val CH_RECAP = "recap"
        const val CH_CHECKIN = "checkin"
        const val EXTRA_OPEN = "open"
        const val OPEN_PAYDAY = "payday"
        const val OPEN_REVIEW = "review"
        const val OPEN_HOME = "home"
        const val OPEN_ADD = "add"
        private const val ID_PAYDAY = 1
        private const val ID_RECAP = 2
        private const val ID_CHECKIN = 3
        private const val ID_ALERT_BASE = 1_000
        private const val ID_MERCHANT_BASE = 100_000
    }
}
