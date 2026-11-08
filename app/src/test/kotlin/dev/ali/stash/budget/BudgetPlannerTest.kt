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

    private val mine = listOf(cat(2, "Food", 9500, 0), cat(1, "Other", 3800, 1), cat(5, "Supermarket", 3000, 2))

    @Test fun raisingOneTakesFromOthersByShare() {
        val fitted = BudgetPlanner.fitWithTarget(mine, targetId = 5, newLimit = 10000, monthlyMoneyCents = 17647)
        assertEquals(mapOf(2L to 5400L, 1L to 2100L, 5L to 10000L), fitted)
    }

    @Test fun targetIsCappedSoOthersKeepTheFloor() {
        val fitted = BudgetPlanner.fitWithTarget(mine, targetId = 5, newLimit = 20000, monthlyMoneyCents = 17647)
        assertEquals(mapOf(2L to 500L, 1L to 500L, 5L to 16600L), fitted)
    }

    @Test fun loweringLeavesOthersAlone() {
        val fitted = BudgetPlanner.fitWithTarget(mine, targetId = 2, newLimit = 5000, monthlyMoneyCents = 17647)
        assertEquals(mapOf(2L to 5000L, 1L to 3800L, 5L to 3000L), fitted)
    }

    @Test fun fitPlanScalesEverythingDownWhenOver() {
        val over = listOf(cat(2, "Food", 9500, 0), cat(1, "Other", 3800, 1), cat(5, "Supermarket", 10000, 2))
        val plan = BudgetPlanner.plan(PlanStyle.FIT, over, lastSpent = null, monthlyMoneyCents = 17647)
        assertEquals(mapOf(2L to 7100L, 1L to 2800L, 5L to 7500L), plan.limits)
        assertTrue(plan.limits.values.sum() <= 17647)
    }

    @Test fun fitPlanKeepsLimitsThatAlreadyFit() {
        assertEquals(mapOf(2L to 9500L, 1L to 3800L, 5L to 3000L), BudgetPlanner.plan(PlanStyle.FIT, mine, null, 17647).limits)
    }
}
