package dev.ali.stash.budget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetPlannerTest {
    private val cats = listOf(cat(2, "Food", 8800, 0), cat(3, "Games", 2900, 1), cat(1, "Other", 3500, 2))

    @Test fun savingIsEightyPercentOfLastMonthWholeDollars() {
        val plan = BudgetPlanner.plan(PlanStyle.SAVING, cats, lastSpent = mapOf(2L to 9000L, 3L to 2000L, 1L to 1000L), monthlyMoneyCents = 17647)
        assertEquals(mapOf(2L to 7200L, 3L to 1600L, 1L to 800L), plan.limits)
        assertEquals(15200L - 9600L, plan.freedCents)
    }

    @Test fun savingHasAFloor() {
        val plan = BudgetPlanner.plan(PlanStyle.SAVING, cats, lastSpent = mapOf(2L to 9000L, 3L to 0L, 1L to 200L), monthlyMoneyCents = 17647)
        assertEquals(500L, plan.limits[3L])
        assertEquals(500L, plan.limits[1L])
    }

    @Test fun comfortableAddsRoomAndRoundsUp() {
        val plan = BudgetPlanner.plan(PlanStyle.COMFORTABLE, cats, lastSpent = mapOf(2L to 9010L, 3L to 2000L, 1L to 1000L), monthlyMoneyCents = 17647)
        assertEquals(mapOf(2L to 10400L, 3L to 2300L, 1L to 1200L), plan.limits)
    }

    @Test fun neverExceedsMonthlyMoney() {
        val plan = BudgetPlanner.plan(PlanStyle.COMFORTABLE, cats, lastSpent = mapOf(2L to 15000L, 3L to 5000L, 1L to 5000L), monthlyMoneyCents = 17647)
        assertTrue(plan.limits.values.sum() <= 17647)
        assertTrue(plan.limits.values.all { it % 100 == 0L && it > 0 })
    }

    @Test fun withoutHistoryStartsFromCurrentLimits() {
        val plan = BudgetPlanner.plan(PlanStyle.SAVING, cats, lastSpent = null, monthlyMoneyCents = 17647)
        assertEquals(mapOf(2L to 7000L, 3L to 2300L, 1L to 2800L), plan.limits)
    }
}
