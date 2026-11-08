package dev.ali.stash.jar

import dev.ali.stash.data.Currency
import dev.ali.stash.data.JarEntryEntity
import dev.ali.stash.money.usdToQepik

data class JarStatus(
    val totalQepik: Long,
    val goalQepik: Long,
    val percent: Int,
    val segmentsFilled: Int,
    val monthsLeft: Int?,
)

object JarCalculator {
    fun status(
        entries: List<JarEntryEntity>,
        goalMinor: Long,
        goalCurrency: Currency,
        rateQepikPerUsd: Long,
        monthlySavedQepik: Long,
    ): JarStatus {
        fun toQepik(minor: Long, c: Currency) = if (c == Currency.USD) usdToQepik(minor, rateQepikPerUsd) else minor
        val total = entries.sumOf { toQepik(it.amountMinor, it.currency) }
        val goal = toQepik(goalMinor, goalCurrency)
        val percent = if (goal <= 0) 100 else (total * 100 / goal).coerceIn(0, 100).toInt()
        val remaining = (goal - total).coerceAtLeast(0)
        val months = when {
            remaining == 0L -> 0
            monthlySavedQepik <= 0 -> null
            else -> ((remaining + monthlySavedQepik - 1) / monthlySavedQepik).toInt()
        }
        return JarStatus(total, goal, percent, percent / 10, months)
    }
}
