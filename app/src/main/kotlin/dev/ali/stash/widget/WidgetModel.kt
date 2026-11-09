package dev.ali.stash.widget

import dev.ali.stash.budget.Allowance
import dev.ali.stash.jar.JarStatus
import dev.ali.stash.money.formatUsd

/** Everything the home-screen widget shows, already as text and bar fractions. */
data class WidgetModel(
    val bigNumber: String,
    val caption: String,
    val perDay: String,
    val laptop: String,
    val spentFraction: Float,
    val laptopFraction: Float,
) {
    companion object {
        fun from(leftCents: Long, moneyCents: Long, allowance: Allowance, jar: JarStatus): WidgetModel {
            val over = leftCents < 0
            val spent = moneyCents - leftCents
            return WidgetModel(
                bigNumber = formatUsd(if (over) -leftCents else leftCents),
                caption = if (over) "OVER THIS MONTH" else "LEFT THIS MONTH",
                perDay = if (allowance.perDayCents <= 0) "TRY NOT TO SPEND TODAY" else "≈ ${formatUsd(allowance.perDayCents)} A DAY",
                laptop = "LAPTOP ${jar.percent}%",
                spentFraction = if (moneyCents <= 0) 1f else (spent.toFloat() / moneyCents).coerceIn(0f, 1f),
                laptopFraction = jar.percent / 100f,
            )
        }
    }
}
