package dev.ali.stash.checkin

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.Pace
import dev.ali.stash.container
import dev.ali.stash.data.Settings
import dev.ali.stash.money.Period
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Fires a daily check-in, then books the next one. Also re-books after a reboot or an app update. */
class CheckInReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val c = context.container
        c.appScope.launch {
            try {
                val s = c.repository.settings.first()
                if (intent.action == ACTION_FIRE && s.checkInsOn) post(context)
                schedule(context, s)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun post(context: Context) {
        val repo = context.container.repository
        val today = repo.today()
        val period = repo.currentPeriod().first()
        val todays = repo.transactionsIn(Period(today, today.plusDays(1))).first()
        val spentToday = todays.sumOf { it.amountCents }
        val summary = BudgetEngine.summarize(repo.categories().first(), repo.transactionsIn(period).first(), repo.periodMoneyCents(period).first())
        // Today's budget as it stood this morning: what's left plus what was spent today, spread over the days left.
        val todayBudget = Pace.dailyAllowance(summary.leftCents + spentToday, today, period).perDayCents
        val now = LocalDateTime.now()
        context.container.notifier.checkIn(CheckIn.message(now.hour * 60 + now.minute, spentToday, todayBudget, todays.isNotEmpty()))
    }

    companion object {
        const val ACTION_FIRE = "dev.ali.stash.CHECK_IN"
        private const val WINDOW_MS = 15 * 60_000L

        /** Books the next check-in, or cancels it when check-ins are off. */
        fun schedule(context: Context, s: Settings) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val pi = PendingIntent.getBroadcast(
                context, 0, Intent(context, CheckInReceiver::class.java).setAction(ACTION_FIRE),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            alarms.cancel(pi)
            if (!s.checkInsOn) return
            val next = CheckIn.next(LocalDateTime.now(), s.checkInMinutes) ?: return
            // A 15-minute window needs no special alarm permission (setAndAllowWhileIdle allowed up to an hour late).
            alarms.setWindow(AlarmManager.RTC_WAKEUP, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), WINDOW_MS, pi)
        }
    }
}
