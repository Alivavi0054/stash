package dev.ali.stash.budget

import dev.ali.stash.money.usdToQepik

enum class Verdict { OK, TIGHT, NO }

data class AffordResult(
    val verdict: Verdict,
    val amountCents: Long,
    val categoryName: String,
    val categoryLeftCents: Long,
    val periodLeftCents: Long,
    val laptopDays: Int,
)

object AffordCalculator {
    fun check(
        amountCents: Long,
        category: CategoryStatus,
        summary: BudgetSummary,
        rateQepikPerUsd: Long,
        monthlySavedQepik: Long,
    ): AffordResult {
        val catLeft = category.leftCents.coerceAtLeast(0)
        val periodLeft = summary.leftCents.coerceAtLeast(0)
        val verdict = when {
            amountCents <= catLeft -> Verdict.OK
            amountCents <= periodLeft -> Verdict.TIGHT
            else -> Verdict.NO
        }
        // Equivalent in days of the parents' monthly saving, not a real delay: spending money never leaves the jar.
        val days = if (monthlySavedQepik <= 0) 0 else
            ((usdToQepik(amountCents, rateQepikPerUsd) * 30 + monthlySavedQepik / 2) / monthlySavedQepik).toInt()
        return AffordResult(verdict, amountCents, category.category.name, catLeft, periodLeft, days)
    }
}
