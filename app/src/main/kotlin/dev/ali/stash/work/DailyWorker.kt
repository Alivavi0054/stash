package dev.ali.stash.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.ali.stash.budget.BudgetEngine
import dev.ali.stash.budget.Pace
import dev.ali.stash.container
import dev.ali.stash.money.Period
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
        if (WeeklyRecap.isDue(today, s.lastRecapEpochDay)) {
            val cats = repo.categories().first()
            val week = repo.transactionsIn(Period(today.minusDays(6), today.plusDays(1))).first()
            val summary = BudgetEngine.summarize(cats, repo.transactionsIn(period).first(), repo.periodMoneyCents(period).first())
            WeeklyRecap.text(week, cats, Pace.dailyAllowance(summary.leftCents, today, period))?.let { c.notifier.recap(it) }
            repo.updateSettings { it.copy(lastRecapEpochDay = today.toEpochDay()) }
        }
        return Result.success()
    }

    companion object {
        const val NAME = "stash-daily"
    }
}
