package dev.ali.stash.budget

import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.OTHER_CATEGORY_ID
import dev.ali.stash.data.TransactionEntity

data class AlertKey(val categoryId: Long, val threshold: Int)

enum class Level { OK, WARN, OVER }

data class CategoryStatus(
    val category: CategoryEntity,
    val spentCents: Long,
    val leftCents: Long,
    val fraction: Float,
    val level: Level,
)

data class BudgetSummary(
    val periodMoneyCents: Long,
    val spentCents: Long,
    val leftCents: Long,
    val categories: List<CategoryStatus>,
)

object BudgetEngine {
    fun level(spentCents: Long, limitCents: Long): Level = when {
        limitCents <= 0 -> if (spentCents > 0) Level.OVER else Level.OK
        spentCents * 100 >= limitCents * 100 -> Level.OVER
        spentCents * 100 >= limitCents * 80 -> Level.WARN
        else -> Level.OK
    }

    fun summarize(categories: List<CategoryEntity>, transactions: List<TransactionEntity>, periodMoneyCents: Long): BudgetSummary {
        val known = categories.map { it.id }.toSet()
        val spentBy = transactions.groupBy { if (it.categoryId in known) it.categoryId else OTHER_CATEGORY_ID }
            .mapValues { (_, txs) -> txs.sumOf { it.amountCents } }
        val statuses = categories.sortedWith(compareBy({ it.sortOrder }, { it.id })).map { c ->
            val spent = spentBy[c.id] ?: 0L
            val fraction = when {
                c.limitCents <= 0 -> if (spent > 0) 1f else 0f
                else -> (spent.toFloat() / c.limitCents).coerceIn(0f, 1f)
            }
            CategoryStatus(c, spent, c.limitCents - spent, fraction, level(spent, c.limitCents))
        }
        val spent = transactions.sumOf { it.amountCents }
        return BudgetSummary(periodMoneyCents, spent, periodMoneyCents - spent, statuses)
    }

    fun alertsToFire(summary: BudgetSummary, alreadyFired: Set<AlertKey>): List<AlertKey> =
        summary.categories.flatMap { s ->
            val thresholds = when (s.level) {
                Level.OK -> emptyList()
                Level.WARN -> listOf(80)
                Level.OVER -> listOf(80, 100)
            }
            thresholds.map { AlertKey(s.category.id, it) }.filterNot { it in alreadyFired }
        }
}
