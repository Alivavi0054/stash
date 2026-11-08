package dev.ali.stash.widget

import dev.ali.stash.budget.Allowance
import dev.ali.stash.jar.JarStatus
import dev.ali.stash.money.formatUsd

/** Everything the home-screen widget shows, already as text. */
data class WidgetModel(val bigNumber: String, val caption: String, val perDay: String, val laptop: String, val segments: Int) {
    companion object {
        fun from(leftCents: Long, allowance: Allowance, jar: JarStatus): WidgetModel {
            val over = leftCents < 0
            return WidgetModel(
                bigNumber = formatUsd(if (over) -leftCents else leftCents),
                caption = if (over) "over this month" else "left this month",
                perDay = if (allowance.perDayCents <= 0) "Try not to spend today" else "≈ ${formatUsd(allowance.perDayCents)} a day",
                laptop = "💻 Laptop ${jar.percent}%",
                segments = jar.segmentsFilled,
            )
        }
    }
}
