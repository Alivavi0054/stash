package dev.ali.stash.budget

import dev.ali.stash.data.CategoryEntity

enum class PlanStyle { SAVING, COMFORTABLE, FIT }

/** New limit per category id, and how much less (or more, if negative) the limits add up to than before. */
data class BudgetPlan(val limits: Map<Long, Long>, val freedCents: Long)

/** All plan numbers come from here, never from the AI. Limits are whole dollars. */
object BudgetPlanner {
    private const val FLOOR_CENTS = 500L

    /** [lastSpent] is last period's spending per category id, or null when there is no history yet (then current limits are the base). */
    fun plan(style: PlanStyle, categories: List<CategoryEntity>, lastSpent: Map<Long, Long>?, monthlyMoneyCents: Long): BudgetPlan {
        val raw = categories.associate { c ->
            val base = lastSpent?.get(c.id) ?: if (lastSpent == null) c.limitCents else 0L
            when (style) {
                PlanStyle.SAVING -> c.id to maxOf(base * 80 / 10_000 * 100, FLOOR_CENTS) // 80%, rounded down to a dollar
                PlanStyle.COMFORTABLE -> c.id to maxOf((base * 115 + 9_999) / 10_000 * 100, FLOOR_CENTS) // +15%, rounded up
                PlanStyle.FIT -> c.id to c.limitCents // keep the owner's split, only scale if over
            }
        }
        val total = raw.values.sum()
        val fitted = if (total <= monthlyMoneyCents || total == 0L) raw else raw.mapValues { (_, v) ->
            maxOf(v * monthlyMoneyCents / total / 100 * 100, 100L)
        }
        return BudgetPlan(fitted, categories.sumOf { it.limitCents } - fitted.values.sum())
    }

    /**
     * Sets one category to [newLimit] and keeps the total within [monthlyMoneyCents] by taking the difference
     * from the other categories in proportion to their limits (bigger limits give more), never below $5 each.
     * If even that can't make room, the target is capped.
     */
    fun fitWithTarget(categories: List<CategoryEntity>, targetId: Long, newLimit: Long, monthlyMoneyCents: Long): Map<Long, Long> {
        val others = categories.filter { it.id != targetId }
        val othersTotal = others.sumOf { it.limitCents }
        val room = monthlyMoneyCents - newLimit
        if (othersTotal <= room) return categories.associate { it.id to if (it.id == targetId) newLimit else it.limitCents }
        val floors = others.sumOf { minOf(it.limitCents, FLOOR_CENTS) }
        if (room < floors) {
            val capped = ((monthlyMoneyCents - floors) / 100 * 100).coerceAtLeast(0)
            return categories.associate { it.id to if (it.id == targetId) capped else minOf(it.limitCents, FLOOR_CENTS) }
        }
        return categories.associate { c ->
            c.id to if (c.id == targetId) newLimit else maxOf(c.limitCents * room / othersTotal / 100 * 100, minOf(c.limitCents, FLOOR_CENTS))
        }
    }
}
