package dev.ali.stash.glyph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphRingTest {
    private fun ringCells() = (0 until 25).flatMap { y -> (0 until 25).map { x -> x to y } }.filter { (x, y) -> GlyphRing.isRing(x, y) }

    @Test fun outsideTheDiscIsDark() {
        val g = GlyphRing.grid(leftCents = 13400, moneyCents = 17647, daysLeft = 23)
        assertEquals(0, g[0][0]); assertEquals(0, g[24][24]); assertEquals(0, g[0][24])
    }

    @Test fun ringFillMatchesMoneyLeft() {
        val g = GlyphRing.grid(leftCents = 13400, moneyCents = 17647, daysLeft = 23)
        val ring = ringCells()
        val lit = ring.count { (x, y) -> g[y][x] == GlyphRing.BRIGHT }
        assertEquals(Math.round(13400.0 / 17647 * ring.size).toInt(), lit)
        assertTrue(ring.all { (x, y) -> g[y][x] == GlyphRing.BRIGHT || g[y][x] == GlyphRing.DIM })
    }

    @Test fun ringStartsAtTopAndGoesClockwise() {
        val g = GlyphRing.grid(leftCents = 900, moneyCents = 17647, daysLeft = 23) // about 5%
        val lit = ringCells().filter { (x, y) -> g[y][x] == GlyphRing.BRIGHT }
        assertTrue(lit.isNotEmpty())
        assertTrue(lit.all { (x, y) -> x >= 12 && y < 12 })
    }

    @Test fun dollarsLeftInTheMiddle() {
        val g = GlyphRing.grid(leftCents = 13400, moneyCents = 17647, daysLeft = 23)
        val bright = (5..13).sumOf { y -> (4..20).count { x -> g[y][x] == GlyphRing.BRIGHT && !GlyphRing.isRing(x, y) } }
        assertTrue("number drawn", bright > 20)
        val days = (15..21).sumOf { y -> (0 until 25).count { x -> g[y][x] == GlyphRing.MID && !GlyphRing.isRing(x, y) } }
        assertTrue("days drawn", days > 5)
    }

    @Test fun overBudgetShowsMinusAndEmptyRing() {
        val g = GlyphRing.grid(leftCents = -1250, moneyCents = 17647, daysLeft = 10)
        assertTrue(ringCells().none { (x, y) -> g[y][x] == GlyphRing.BRIGHT })
        assertEquals("-12", GlyphRing.label(-1250))
    }

    @Test fun labelsWholeDollars() {
        assertEquals("134", GlyphRing.label(13499))
        assertEquals("999", GlyphRing.label(250000))
    }
}
