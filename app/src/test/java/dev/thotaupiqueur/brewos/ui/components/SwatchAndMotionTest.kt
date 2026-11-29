package dev.thotaupiqueur.brewos.ui.components

import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.ui.theme.BeerColorRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SwatchAndMotionTest {

    /** The only source of a swatch colour is a computed beer colour. */
    @Test
    fun aSwatchTakesTheRenderedColourOfTheComputedOne() {
        val color = BeerColor.ebc(20.0)
        assertEquals(BeerColorRenderer.color(color), swatchColor(color))
    }

    @Test
    fun withoutAComputedColourTheSwatchHasNoFill() {
        assertNull(swatchColor(null))
        assertNull(swatchColor(BeerColor.ebc(Double.NaN)))
    }

    @Test
    fun animationsFollowTheSystemScale() {
        assertFalse(animationsEnabled(0f))
        assertTrue(animationsEnabled(1f))
        assertTrue(animationsEnabled(0.5f))
    }
}
