package dev.ali.stash.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DotMatrixTest {
    @Test fun everyCharacterWeShowHasAGlyph() {
        "0123456789$.,-% ".forEach { assertNotNull("missing '$it'", DotMatrix.glyph(it)) }
    }

    @Test fun glyphsAreSevenRowsOfEqualWidth() {
        "0123456789$.,-% ".forEach { c ->
            val g = DotMatrix.glyph(c)!!
            assertEquals("rows of '$c'", 7, g.size)
            assertTrue("ragged '$c'", g.all { it.length == g[0].length })
        }
    }

    @Test fun columnsIncludeOneGapBetweenGlyphs() {
        // "$" 5 + gap + "1" 5 + gap + "." 1 = 13
        assertEquals(13, DotMatrix.columns("$1."))
    }

    @Test fun zeroIsHollow() {
        val zero = DotMatrix.glyph('0')!!
        assertEquals('.', zero[3][1])
        assertEquals('#', zero[3][0])
    }
}
