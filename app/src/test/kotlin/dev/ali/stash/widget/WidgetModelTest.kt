package dev.ali.stash.widget

import dev.ali.stash.budget.Allowance
import dev.ali.stash.jar.JarStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetModelTest {
    @Test fun showsLeftDailyAndLaptop() {
        val m = WidgetModel.from(leftCents = 9800, moneyCents = 17600, allowance = Allowance(426, 23), jar = JarStatus(64000, 150000, 42, 4, 5))
        assertEquals(WidgetModel("$98", "LEFT THIS MONTH", "≈ $4.26 A DAY", "LAPTOP 42%", spentFraction = 0.44318181f, laptopFraction = 0.42f), m)
    }

    @Test fun overspentShowsHowMuch() {
        val m = WidgetModel.from(leftCents = -550, moneyCents = 17600, allowance = Allowance(0, 10), jar = JarStatus(0, 150000, 0, 0, 8))
        assertEquals("$5.50", m.bigNumber)
        assertEquals("OVER THIS MONTH", m.caption)
        assertEquals("TRY NOT TO SPEND TODAY", m.perDay)
        assertEquals(1f, m.spentFraction)
    }
}
