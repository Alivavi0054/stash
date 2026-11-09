package dev.ali.stash.checkin

import dev.ali.stash.money.formatUsd
import java.time.LocalDateTime

data class CheckInMessage(val title: String, val text: String)

/** Daily reminders to log spending: when the next one is due, and what it says. */
object CheckIn {
    private const val EVENING_FROM = 17 * 60

    /** The next check-in strictly after [now]; times are minutes after midnight. */
    fun next(now: LocalDateTime, minutesOfDay: List<Int>): LocalDateTime? {
        if (minutesOfDay.isEmpty()) return null
        val day = now.toLocalDate().atStartOfDay()
        val sorted = minutesOfDay.sorted()
        return sorted.map { day.plusMinutes(it.toLong()) }.firstOrNull { it.isAfter(now) }
            ?: day.plusDays(1).plusMinutes(sorted.first().toLong())
    }

    fun message(minuteOfDay: Int, spentTodayCents: Long, todayBudgetCents: Long, loggedToday: Boolean): CheckInMessage {
        val spent = formatUsd(spentTodayCents)
        val budget = formatUsd(todayBudgetCents)
        val over = spentTodayCents - todayBudgetCents
        return if (minuteOfDay < EVENING_FROM) {
            CheckInMessage(
                "How's today going?",
                when {
                    !loggedToday -> "Nothing logged yet today. About $budget to spend today."
                    over > 0 -> "You've spent $spent today, ${formatUsd(over)} over today's budget."
                    else -> "You've spent $spent today. About ${formatUsd(-over)} left for today."
                },
            )
        } else {
            CheckInMessage(
                "Log today's spending",
                when {
                    !loggedToday -> "Nothing logged today. Did you buy anything? Your budget for today was about $budget."
                    over > 0 -> "Today: $spent spent, ${formatUsd(over)} over today's budget."
                    else -> "Today: $spent spent of about $budget. Anything else to add?"
                },
            )
        }
    }

    fun label(minuteOfDay: Int): String = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)
}
