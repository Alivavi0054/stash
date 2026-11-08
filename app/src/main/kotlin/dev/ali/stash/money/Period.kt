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

/** "the 1st", "the 22nd": the payday shown in the UI. */
fun paydayLabel(day: Int): String {
    val suffix = if (day % 100 in 11..13) "th" else when (day % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "the $day$suffix"
}
