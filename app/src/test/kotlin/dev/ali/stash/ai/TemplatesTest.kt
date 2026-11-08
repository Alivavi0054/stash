package dev.ali.stash.ai

import dev.ali.stash.budget.AffordResult
import dev.ali.stash.budget.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplatesTest {
    @Test fun tightTemplate() {
        assertEquals(
            "Not from Other: it only has $31 left. You'd have to take it from another category. That's about 10 days of laptop saving.",
            Templates.afford(AffordResult(Verdict.TIGHT, 4000, "Other", 3100, 9800, 10)),
        )
    }

    @Test fun okAndNoTemplates() {
        assertEquals("Yes. You'd still have $7 left for Food.", Templates.afford(AffordResult(Verdict.OK, 1200, "Food", 1900, 9800, 0)))
        assertEquals("Not this month. You only have $98 left in total. That's about 26 days of laptop saving.", Templates.afford(AffordResult(Verdict.NO, 10000, "Other", 3100, 9800, 26)))
    }

    @Test fun templatesPassTheirOwnGuard() {
        Verdict.entries.forEach { v ->
            val r = AffordResult(v, 4000, "Other", 3100, 9800, 10)
            assertTrue(v.name, AiGuard.acceptPhrase(Templates.afford(r).substringBefore(" That's"), Templates.facts(r)))
        }
    }

    @Test fun promptContainsTemplate() {
        val r = AffordResult(Verdict.TIGHT, 4000, "Other", 3100, 9800, 10)
        assertTrue(Templates.prompt(r).contains(Templates.afford(r)))
    }

    @Test fun oneDayIsSingular() {
        assertEquals("Yes. You'd still have $95 left for Supermarket. That's about 1 day of laptop saving.", Templates.afford(AffordResult(Verdict.OK, 500, "Supermarket", 10000, 17000, 1)))
    }
}
