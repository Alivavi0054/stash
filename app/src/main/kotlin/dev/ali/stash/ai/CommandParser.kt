package dev.ali.stash.ai

import dev.ali.stash.budget.PlanStyle
import dev.ali.stash.money.AmountInput
import dev.ali.stash.money.parseAmountInput

sealed interface Command {
    data class AddCategory(val name: String, val limitCents: Long?) : Command
    data class RemoveCategory(val name: String) : Command
    data class SetLimit(val name: String, val limitCents: Long) : Command
    data class AdjustLimit(val name: String, val up: Boolean, val amountCents: Long?) : Command
    data class MoveLimit(val from: String, val to: String, val amountCents: Long?) : Command
    data class Plan(val style: PlanStyle) : Command
    data class Teach(val thing: String, val category: String) : Command
    data class Afford(val input: AmountInput) : Command
}

/**
 * Turns what the owner typed into a [Command]. Keyword rules first (fast, predictable, typo-tolerant);
 * the on-device model only handles phrasing the rules miss, and its JSON is checked against the owner's own words.
 */
object CommandParser {
    private val catWord = Regex("""\bcat[aeiou]g\w*""", RegexOption.IGNORE_CASE)
    private val budgetWord = Regex("""\b(cat[aeiou]g\w*|limits?|budgets?|adjust\w*|edit\w*|plans?|money|rebalanc\w*)\b""", RegexOption.IGNORE_CASE)
    private val savingWord = Regex("""\b(sav\w*|cheap\w*|frugal)\b""", RegexOption.IGNORE_CASE)
    private val comfortWord = Regex("""\b(co[mn]f(or|y)\w*|relax\w*|chill\w*)\b""", RegexOption.IGNORE_CASE)
    private val fitWord = Regex("""\b(fit|fix|balance)\w*""", RegexOption.IGNORE_CASE)
    private val teach = Regex("""^(.{2,30}?)\s+(?:counts? as|goes? (?:in|into|to|under)|belongs? (?:in|to)|is|are)\s+(?:a |an |the |my )?(.+?)(?:\s+category)?[.!]?$""", RegexOption.IGNORE_CASE)
    private val questionStart = Regex("""^(does|do|is|are|should|can|would|will|what|which|how|where|why)\b""", RegexOption.IGNORE_CASE)
    private val removeWord = Regex("""\b(remove|delete|drop|get rid of|don'?t need|do not need|no more|stop tracking)\b""", RegexOption.IGNORE_CASE)
    private val addWord = Regex("""\b(add|create|new|make|start|track)\b""", RegexOption.IGNORE_CASE)
    private val moveFromTo = Regex("""\b(?:move|shift|transfer)\b.*?\bfrom\s+(.+?)\s+to\s+(.+)""", RegexOption.IGNORE_CASE)
    private val downWord = Regex("""\b(decrease|lower|reduce|cut|smaller)\b""", RegexOption.IGNORE_CASE)
    private val upWord = Regex("""\b(increase|raise|higher|bigger|bump|boost)\b""", RegexOption.IGNORE_CASE)
    private val setWord = Regex("""\b(make|set|change|put|raise|lower|limit|update)\b""", RegexOption.IGNORE_CASE)
    private val amount = Regex("""\$?(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?(?!\d)""")
    private val nameAfter = Regex("""\b(called|named|for)\b""", RegexOption.IGNORE_CASE)
    private val fillerStart = Regex("""^(a|an|the|new|of|my)\s+""", RegexOption.IGNORE_CASE)
    private val fillerEnd = Regex("""\s+(category|limit|budget|with|of|at|to|dollars|bucks|a month|per month)$""", RegexOption.IGNORE_CASE)

    fun parseRules(text: String, categoryNames: List<String>): Command? {
        val t = text.trim()
        if (t.isEmpty()) return null
        if (budgetWord.containsMatchIn(t)) {
            if (savingWord.containsMatchIn(t)) return Command.Plan(PlanStyle.SAVING)
            if (comfortWord.containsMatchIn(t)) return Command.Plan(PlanStyle.COMFORTABLE)
            if (fitWord.containsMatchIn(t)) return Command.Plan(PlanStyle.FIT)
        }
        teachCommand(t, categoryNames)?.let { return it }
        moveCommand(t, categoryNames)?.let { return it }
        if (removeWord.containsMatchIn(t)) return categoryIn(t, categoryNames)?.let { Command.RemoveCategory(it) }
        if (addWord.containsMatchIn(t) && catWord.containsMatchIn(t)) return addCommand(t)
        adjustCommand(t, categoryNames)?.let { return it }
        val cents = firstAmount(t)
        if (setWord.containsMatchIn(t) && cents != null) {
            categoryIn(t, categoryNames)?.let { return Command.SetLimit(it, cents) }
        }
        return parseAmountInput(t)?.let { Command.Afford(it) }
    }

    /** Reads the model's one-line JSON; anything off-script returns null. Amounts must appear in [userText]. */
    fun fromAiJson(raw: String?, userText: String, categoryNames: List<String>): Command? {
        if (raw == null) return null
        fun field(name: String) = Regex(""""$name"\s*:\s*"([^"]{1,40})"""").find(raw)?.groupValues?.get(1)?.trim()
        val aiAmount = Regex(""""amount"\s*:\s*(\d{1,6}(?:\.\d{1,2})?)""").find(raw)?.groupValues?.get(1)
            ?.let { (it.toBigDecimal() * 100.toBigDecimal()).toLong() }
        val userAmounts = amount.findAll(userText).map { toCents(it) }.toSet()
        val trustedAmount = aiAmount?.takeIf { it in userAmounts }
        return when (field("action")?.lowercase()) {
            "add" -> field("name")?.let(::cleanName)?.takeIf { it.isNotEmpty() }?.let { Command.AddCategory(it, trustedAmount) }
            "remove" -> field("name")?.let { matchCategory(it, categoryNames) }?.let { Command.RemoveCategory(it) }
            "set" -> {
                val name = field("name")?.let { matchCategory(it, categoryNames) }
                if (name != null && trustedAmount != null) Command.SetLimit(name, trustedAmount) else null
            }
            "move" -> {
                val from = field("from")?.let { matchCategory(it, categoryNames) }
                val to = field("to")?.let { matchCategory(it, categoryNames) }
                if (from != null && to != null && from != to) Command.MoveLimit(from, to, trustedAmount) else null
            }
            "teach" -> {
                val thing = field("thing")?.lowercase()?.takeIf { it.length in 2..30 }
                val category = field("category")?.let { matchCategory(it, categoryNames) }
                if (thing != null && category != null) Command.Teach(thing, category) else null
            }
            "adjust" -> {
                val name = field("name")?.let { matchCategory(it, categoryNames) }
                when (field("direction")?.lowercase()) {
                    "up" -> name?.let { Command.AdjustLimit(it, up = true, amountCents = trustedAmount) }
                    "down" -> name?.let { Command.AdjustLimit(it, up = false, amountCents = trustedAmount) }
                    else -> null
                }
            }
            "plan" -> when (field("style")?.lowercase()) {
                "saving" -> Command.Plan(PlanStyle.SAVING)
                "comfortable" -> Command.Plan(PlanStyle.COMFORTABLE)
                "fit" -> Command.Plan(PlanStyle.FIT)
                else -> null
            }
            else -> null
        }
    }

    fun aiPrompt(userText: String, categoryNames: List<String>): String =
        "You control a budget app. Turn the request into exactly one line of JSON and nothing else.\n" +
            "Allowed forms:\n" +
            "{\"action\":\"add\",\"name\":\"<new category>\",\"amount\":<number or null>}\n" +
            "{\"action\":\"remove\",\"name\":\"<existing category>\"}\n" +
            "{\"action\":\"set\",\"name\":\"<existing category>\",\"amount\":<number>}\n" +
            "{\"action\":\"move\",\"from\":\"<existing category>\",\"to\":\"<existing category>\",\"amount\":<number or null>}\n" +
            "{\"action\":\"adjust\",\"name\":\"<existing category>\",\"direction\":\"up\" or \"down\",\"amount\":<number or null>}\n" +
            "{\"action\":\"plan\",\"style\":\"saving\" or \"comfortable\" or \"fit\"}\n" +
            "{\"action\":\"teach\",\"thing\":\"<shop or item>\",\"category\":\"<existing category>\"}  (when they say where something belongs)\n" +
            "{\"action\":\"none\"}  (use this when they ask whether they can afford or buy something)\n" +
            "Existing categories: ${categoryNames.joinToString(", ")}.\n" +
            "Request: $userText"

    /** Forgiving match: "transportation" → Transport, "gaming" → Games, case-insensitive. */
    fun matchCategory(word: String, categoryNames: List<String>): String? {
        val w = word.lowercase().filter { it.isLetter() || it == ' ' }.trim()
        if (w.length < 3) return null
        categoryNames.firstOrNull { it.equals(w, ignoreCase = true) }?.let { return it }
        val ws = stem(w)
        return categoryNames.firstOrNull { n ->
            val ns = stem(n.lowercase())
            (ws.length >= 3 && ws == ns) || (minOf(w.length, n.length) >= 4 && (w.startsWith(n.lowercase()) || n.lowercase().startsWith(w)))
        }
    }

    private fun categoryIn(text: String, names: List<String>): String? {
        val words = text.split(Regex("""[^\p{L}']+""")).filter { it.isNotBlank() }
        return words.indices.firstNotNullOfOrNull { i ->
            words.getOrNull(i + 1)?.let { matchCategory("${words[i]} $it", names) } ?: matchCategory(words[i], names)
        }
    }

    /** "oreos count as supermarket", "McDonalds is food". Questions ("does oreos count as food?") are left for chat. */
    private fun teachCommand(text: String, names: List<String>): Command? {
        if (text.endsWith("?") || questionStart.containsMatchIn(text)) return null
        val m = teach.find(text) ?: return null
        val category = matchCategory(m.groupValues[2].trim(), names) ?: return null
        val thing = m.groupValues[1].trim().lowercase().removePrefix("the ").removePrefix("my ").trim()
        if (thing.isEmpty() || thing.any { it.isDigit() } || matchCategory(thing, names) != null) return null
        return Command.Teach(thing, category)
    }

    private fun moveCommand(text: String, names: List<String>): Command? {
        moveFromTo.find(text)?.let { m ->
            val from = categoryIn(m.groupValues[1], names)
            val to = categoryIn(m.groupValues[2], names)
            if (from != null && to != null && from != to) return Command.MoveLimit(from, to, firstAmount(text))
        }
        val down = downWord.find(text) ?: return null
        val up = upWord.find(text) ?: return null
        val from = categoryIn(text.substring(down.range.last + 1), names)
        val to = categoryIn(text.substring(up.range.last + 1), names)
        return if (from != null && to != null && from != to) Command.MoveLimit(from, to, firstAmount(text)) else null
    }

    /** "make supermarket higher", "lower food by 10": the last direction word wins; its category is the nearest mention before it, else after. */
    private fun adjustCommand(text: String, names: List<String>): Command? {
        val last = (upWord.findAll(text) + downWord.findAll(text)).maxByOrNull { it.range.first } ?: return null
        val up = upWord.matches(last.value)
        val name = lastCategoryIn(text.substring(0, last.range.first), names) ?: categoryIn(text.substring(last.range.last + 1), names) ?: return null
        return Command.AdjustLimit(name, up, firstAmount(text))
    }

    private fun lastCategoryIn(text: String, names: List<String>): String? {
        val words = text.split(Regex("""[^\p{L}']+""")).filter { it.isNotBlank() }
        return words.indices.reversed().firstNotNullOfOrNull { i -> matchCategory(words[i], names) }
    }

    private fun addCommand(text: String): Command? {
        val amountMatch = amount.find(text)
        val withoutAmount = (if (amountMatch != null) text.removeRange(amountMatch.range) else text).replace("$", " ")
        val after = nameAfter.findAll(withoutAmount).lastOrNull()?.let { withoutAmount.substring(it.range.last + 1) }
            ?: catWord.findAll(withoutAmount).lastOrNull()?.let { withoutAmount.substring(it.range.last + 1) }
            ?: return null
        val name = cleanName(after)
        return if (name.isEmpty()) null else Command.AddCategory(name, amountMatch?.let(::toCents))
    }

    private fun cleanName(raw: String): String {
        var s = raw.replace(Regex("""[^\p{L}\p{N} '&-]"""), " ").replace(Regex("""\s+"""), " ").trim()
        repeat(3) { s = s.replace(fillerStart, "").replace(fillerEnd, "").trim() }
        s = s.take(24).trim()
        return s.replaceFirstChar { it.uppercase() }
    }

    private fun firstAmount(text: String) = amount.find(text)?.let(::toCents)

    private fun toCents(m: MatchResult) = m.groupValues[1].replace(",", "").toLong() * 100 + m.groupValues[2].padEnd(2, '0').toLong()

    private fun stem(w: String): String {
        val s = w.filter { it.isLetter() }
        for (suffix in listOf("ation", "ing", "es", "s", "e")) if (s.length > suffix.length + 2 && s.endsWith(suffix)) return s.dropLast(suffix.length)
        return s
    }
}
