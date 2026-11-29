package dev.thotaupiqueur.brewos.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlateBarsTest {

    /** From one slate screen to another, the first leaves after the second has appeared. */
    @Test
    fun theIconsStayLightWhileAnySlateSurfaceRemains() {
        val bars = SlateBars()
        val leaveHome = bars.coverStatusBar()
        val leaveRecipe = bars.coverStatusBar()

        leaveHome()
        assertTrue(bars.statusBar)

        leaveRecipe()
        assertFalse(bars.statusBar)
    }

    @Test
    fun eachBarIsCountedApart() {
        val bars = SlateBars()
        bars.coverNavigationBar()

        assertTrue(bars.navigationBar)
        assertFalse(bars.statusBar)
    }
}
