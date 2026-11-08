package dev.ali.stash.budget

import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.Source
import dev.ali.stash.data.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

fun cat(id: Long, name: String = "C$id", limit: Long = 1000, sort: Int = 0) =
    CategoryEntity(id = id, name = name, emoji = "•", colorKey = "sky", limitCents = limit, sortOrder = sort)

fun tx(cat: Long, cents: Long) =
    TransactionEntity(amountCents = cents, merchant = "m", categoryId = cat, source = Source.MANUAL, timestampMillis = 0)

class BudgetEngineTest {
    @Test fun levels() {
        assertEquals(Level.OK, BudgetEngine.level(2319, 2900))
        assertEquals(Level.WARN, BudgetEngine.level(2320, 2900))
        assertEquals(Level.OVER, BudgetEngine.level(2900, 2900))
    }

    @Test fun zeroLimitNoCrash() { // Review Focus 5
        assertEquals(Level.OK, BudgetEngine.level(0, 0))
        assertEquals(Level.OVER, BudgetEngine.level(1, 0))
        val s = BudgetEngine.summarize(listOf(cat(1, limit = 0)), listOf(tx(cat = 1, cents = 100)), 17647)
        assertEquals(1f, s.categories.single().fraction)
        assertEquals(-100L, s.categories.single().leftCents)
    }

    @Test fun summaryMatchesMockup() {
        val cats = listOf(cat(2, "Food", 8800, 0), cat(3, "Games", 2900, 1), cat(4, "Transport", 2400, 2), cat(1, "Other", 3500, 3))
        val txs = listOf(tx(2, 4100), tx(3, 2700), tx(4, 600), tx(1, 400))
        val s = BudgetEngine.summarize(cats.shuffled(), txs, 17600)
        assertEquals(7800L, s.spentCents)
        assertEquals(9800L, s.leftCents)
        assertEquals(Level.WARN, s.categories[1].level)
        assertEquals(listOf("Food", "Games", "Transport", "Other"), s.categories.map { it.category.name })
    }

    @Test fun unknownCategoryCountsAsOther() {
        val s = BudgetEngine.summarize(listOf(cat(1, "Other", 3500, 1), cat(2, "Food", 8800, 0)), listOf(tx(99, 250)), 17600)
        assertEquals(250L, s.categories.single { it.category.id == 1L }.spentCents)
        assertEquals(250L, s.spentCents)
    }

    @Test fun alertsFireOncePerThreshold() {
        val s = BudgetEngine.summarize(listOf(cat(3, limit = 2900)), listOf(tx(3, 3000)), 17600)
        assertEquals(listOf(AlertKey(3, 80), AlertKey(3, 100)), BudgetEngine.alertsToFire(s, emptySet()))
        assertEquals(listOf(AlertKey(3, 100)), BudgetEngine.alertsToFire(s, setOf(AlertKey(3, 80))))
        assertEquals(emptyList<AlertKey>(), BudgetEngine.alertsToFire(s, setOf(AlertKey(3, 80), AlertKey(3, 100))))
    }
}
