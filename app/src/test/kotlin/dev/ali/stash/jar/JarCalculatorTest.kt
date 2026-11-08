package dev.ali.stash.jar

import dev.ali.stash.data.Currency
import dev.ali.stash.data.JarEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private fun azn(q: Long) = JarEntryEntity(amountMinor = q, currency = Currency.AZN, dateMillis = 0)
private fun usd(c: Long) = JarEntryEntity(amountMinor = c, currency = Currency.USD, dateMillis = 0)

class JarCalculatorTest {
    @Test fun jarMatchesMockup() {
        val s = JarCalculator.status(listOf(azn(64000)), 150000, Currency.AZN, 170, 20000)
        assertEquals(42, s.percent)
        assertEquals(4, s.segmentsFilled)
        assertEquals(5, s.monthsLeft)
    }

    @Test fun jarMixedCurrencyAndDone() {
        val s = JarCalculator.status(listOf(azn(140000), usd(5900)), 150000, Currency.AZN, 170, 20000) // $59 = 100.30 ₼
        assertEquals(150030L, s.totalQepik)
        assertEquals(100, s.percent)
        assertEquals(0, s.monthsLeft)
    }

    @Test fun usdGoalConverted() {
        val s = JarCalculator.status(emptyList(), 88200, Currency.USD, 170, 20000) // $882 = 1,499.40 ₼
        assertEquals(149940L, s.goalQepik)
        assertEquals(8, s.monthsLeft)
    }

    @Test fun noSavingNoEta() {
        assertNull(JarCalculator.status(listOf(azn(1000)), 150000, Currency.AZN, 170, 0).monthsLeft)
    }
}
