package dev.ali.stash.ui.components

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    @Test fun reducedMotionSnaps() {
        assertTrue(barSpec(true) is SnapSpec<*>)
    }

    @Test fun normalMotionSprings() {
        val spec = barSpec(false)
        assertTrue(spec is SpringSpec<*>)
        assertEquals(0.6f, (spec as SpringSpec<*>).dampingRatio)
    }
}
