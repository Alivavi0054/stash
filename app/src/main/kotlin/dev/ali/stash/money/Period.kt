package dev.ali.stash.money

import java.time.LocalDate
import java.time.YearMonth

data class Period(val start: LocalDate, val endExclusive: LocalDate) {
    fun contains(date: LocalDate): Boolean = !date.isBefore(start) && date.isBefore(endExclusive)
}

/** Budget period that contains [date]: from the most recent payday to the next one. Payday 31 falls on a short month's last day. */
fun periodFor(date: LocalDate, paydayDay: Int): Period {
    fun paydayIn(ym: YearMonth) = ym.atDay(minOf(paydayDay, ym.lengthOfMonth()))
    val month = YearMonth.from(date)
    val thisMonths = paydayIn(month)
    val start = if (!thisMonths.isAfter(date)) thisMonths else paydayIn(month.minusMonths(1))
    return Period(start, paydayIn(YearMonth.from(start).plusMonths(1)))
}
