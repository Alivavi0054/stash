package dev.ali.stash.budget

import dev.ali.stash.data.CategoryEntity

enum class PlanStyle { SAVING, COMFORTABLE }

/** New limit per category id, and how much less (or more, if negative) the limits add up to than before. */
data class BudgetPlan(val limits: Map<Long, Long>, val freedCents: Long)

/** All plan numbers come from here, never from the AI. Limits are whole dollars. */
object BudgetPlanner {
    private const val FLOOR_CENTS = 500L

    /** [lastSpent] is last period's spending per category id, or null when there is no history yet (then current limits are the base). */
    fun plan(style: PlanStyle, categories: List<CategoryEntity>, lastSpent: Map<Long, Long>?, monthlyMoneyCents: Long): BudgetPlan {
        val raw = categories.associate { c ->
            val base = lastSpent?.get(c.id) ?: if (lastSpent == null) c.limitCents else 0L
            val limit = when (style) {
                PlanStyle.SAVING -> base * 80 / 10_000 * 100 // 80%, rounded down to a dollar
                PlanStyle.COMFORTABLE -> (base * 115 + 9_999) / 10_000 * 100 // +15%, rounded up to a dollar
            }
            c.id to maxOf(limit, FLOOR_CENTS)
        }
        val total = raw.values.sum()
        val fitted = if (total <= monthlyMoneyCents || total == 0L) raw else raw.mapValues { (_, v) ->
            maxOf(v * monthlyMoneyCents / total / 100 * 100, 100L)
        }
        return BudgetPlan(fitted, categories.sumOf { it.limitCents } - fitted.values.sum())
    }
}
