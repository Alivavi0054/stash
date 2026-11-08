package dev.ali.stash.work

import dev.ali.stash.budget.Allowance
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.formatUsd
import java.time.DayOfWeek
import java.time.LocalDate

/** Sunday notification text for the last 7 days. */
object WeeklyRecap {
    fun isDue(today: LocalDate, lastSentEpochDay: Long): Boolean =
        today.dayOfWeek == DayOfWeek.SUNDAY && lastSentEpochDay != today.toEpochDay()

    fun text(weekTransactions: List<TransactionEntity>, categories: List<CategoryEntity>, allowance: Allowance): String? {
        val total = weekTransactions.sumOf { it.amountCents }
        if (total <= 0) return null
        val (topId, topCents) = weekTransactions.groupBy { it.categoryId }.mapValues { (_, l) -> l.sumOf { it.amountCents } }.maxBy { it.value }
        val top = categories.firstOrNull { it.id == topId }
        val topPart = top?.let { " Most went to ${it.emoji} ${it.name} (${formatUsd(topCents)})." } ?: ""
        return "This week you spent ${formatUsd(total)}.$topPart You can spend about ${formatUsd(allowance.perDayCents)} a day for the rest of the month."
    }
}
