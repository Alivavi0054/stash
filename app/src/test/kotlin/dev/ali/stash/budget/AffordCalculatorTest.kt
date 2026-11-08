package dev.ali.stash.budget

import org.junit.Assert.assertEquals
import org.junit.Test

private fun status(name: String = "Other", left: Long) =
    CategoryStatus(cat(1, name, 3500), spentCents = 3500 - left, leftCents = left, fraction = 0f, level = Level.OK)

private fun summary(left: Long) = BudgetSummary(17600, 17600 - left, left, emptyList())

class AffordCalculatorTest {
    @Test fun mockupHeadphones() { // $40, Other has $31 left, $98 left overall
        val r = AffordCalculator.check(4000, status("Other", left = 3100), summary(left = 9800), 170, 20000)
        assertEquals(Verdict.TIGHT, r.verdict)
        assertEquals(10, r.laptopDays)
        assertEquals("Other", r.categoryName)
    }

    @Test fun okAndNo() {
        assertEquals(Verdict.OK, AffordCalculator.check(3100, status(left = 3100), summary(left = 9800), 170, 20000).verdict)
        assertEquals(Verdict.NO, AffordCalculator.check(9801, status(left = 3100), summary(left = 9800), 170, 20000).verdict)
    }

    @Test fun overspentCategoryIsNotNegativeRoom() {
        assertEquals(Verdict.TIGHT, AffordCalculator.check(100, status(left = -500), summary(left = 9800), 170, 20000).verdict)
    }

    @Test fun noParentalSavingMeansNoDays() {
        assertEquals(0, AffordCalculator.check(4000, status(left = 3100), summary(left = 9800), 170, 0).laptopDays)
    }
}
