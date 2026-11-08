package dev.ali.stash.budget

import dev.ali.stash.money.Period
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Allowance(val perDayCents: Long, val daysLeft: Int)

object Pace {
    /** What's left this period split evenly over the days left, today included. */
    fun dailyAllowance(leftCents: Long, today: LocalDate, period: Period): Allowance {
        val days = ChronoUnit.DAYS.between(today, period.endExclusive).toInt().coerceAtLeast(1)
        return Allowance(leftCents.coerceAtLeast(0) / days, days)
    }

    /** When a category runs out if spending keeps its current speed; null when it lasts the period or nothing's spent yet. */
    fun runOutDate(spentCents: Long, limitCents: Long, today: LocalDate, period: Period): LocalDate? {
        if (spentCents <= 0) return null
        if (spentCents >= limitCents) return today
        val elapsed = ChronoUnit.DAYS.between(period.start, today) + 1
        val date = today.plusDays((limitCents - spentCents) * elapsed / spentCents)
        return if (date.isBefore(period.endExclusive.minusDays(1))) date else null
    }
}
