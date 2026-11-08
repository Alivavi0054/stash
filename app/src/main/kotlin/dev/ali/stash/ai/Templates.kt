package dev.ali.stash.ai

import dev.ali.stash.budget.AffordResult
import dev.ali.stash.budget.Verdict
import dev.ali.stash.money.formatUsd

object Templates {
    fun afford(r: AffordResult): String {
        val main = when (r.verdict) {
            Verdict.OK -> "Yes. You'd still have ${formatUsd(r.categoryLeftCents - r.amountCents)} left for ${r.categoryName}."
            Verdict.TIGHT -> "Not from ${r.categoryName}: it only has ${formatUsd(r.categoryLeftCents)} left. You'd have to take it from another category."
            Verdict.NO -> "Not this month. You only have ${formatUsd(r.periodLeftCents)} left in total."
        }
        val days = if (r.laptopDays == 1) "1 day" else "${r.laptopDays} days"
        return if (r.laptopDays > 0) "$main That's about $days of laptop saving." else main
    }

    fun facts(r: AffordResult): List<String> = listOf(
        formatUsd(r.amountCents),
        formatUsd(r.categoryLeftCents),
        formatUsd(r.categoryLeftCents - r.amountCents),
        formatUsd(r.periodLeftCents),
        r.laptopDays.toString(),
    )

    fun prompt(r: AffordResult): String =
        "Rewrite this message for a student in a friendly, casual tone. Use at most 2 sentences. " +
            "Keep every amount exactly as written and do not add any other numbers. Reply with only the rewritten message.\n" +
            "Message: ${afford(r)}"

    fun chatPrompt(question: String, facts: List<String>): String =
        "You are Stash, a friendly budgeting helper for a student. Answer the question in at most 3 short sentences. " +
            "Only use numbers that appear in these facts, and never invent amounts. " +
            "You cannot change the budget yourself, so never say you changed, will change, or fixed anything. Facts:\n" +
            facts.joinToString("\n") + "\nQuestion: $question"

    fun categoryPrompt(merchant: String, names: List<String>): String =
        "Which spending category fits \"$merchant\" best? Categories: ${CategoryHints.describe(names)}. " +
            "Answer with only one category name from the list."
}
