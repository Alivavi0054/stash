package dev.ali.stash.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.ali.stash.container
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** Nags once a day while the current period's payday hasn't been logged. */
@Suppress("UNUSED_PARAMETER")
fun shouldNotifyPayday(today: LocalDate, paydayDay: Int, paydayLogged: Boolean, lastNotified: LocalDate?): Boolean =
    !paydayLogged && lastNotified != today

class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext.container
        val repo = c.repository
        val s = repo.settings.first()
        if (!s.setupDone) return Result.success()
        val today = repo.today()
        val period = repo.currentPeriod().first()
        val logged = repo.payday(period).first() != null
        val last = s.lastPaydayNotifiedEpochDay.takeIf { it > 0 }?.let(LocalDate::ofEpochDay)
        if (shouldNotifyPayday(today, s.paydayDay, logged, last)) {
            c.notifier.payday(s.reminders)
            repo.updateSettings { it.copy(lastPaydayNotifiedEpochDay = today.toEpochDay(), reminders = emptySet()) }
        }
        return Result.success()
    }

    companion object {
        const val NAME = "stash-daily"
    }
}
