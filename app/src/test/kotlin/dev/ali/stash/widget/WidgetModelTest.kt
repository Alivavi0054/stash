package dev.ali.stash.widget

import dev.ali.stash.budget.Allowance
import dev.ali.stash.jar.JarStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetModelTest {
    @Test fun showsLeftDailyAndLaptop() {
        val m = WidgetModel.from(leftCents = 9800, allowance = Allowance(426, 23), jar = JarStatus(64000, 150000, 42, 4, 5))
        assertEquals(WidgetModel("$98", "left this month", "≈ $4.26 a day", "💻 Laptop 42%", 4), m)
    }

    @Test fun overspentShowsHowMuch() {
        val m = WidgetModel.from(leftCents = -550, allowance = Allowance(0, 10), jar = JarStatus(0, 150000, 0, 0, 8))
        assertEquals("$5.50", m.bigNumber)
        assertEquals("over this month", m.caption)
        assertEquals("Try not to spend today", m.perDay)
    }
}
