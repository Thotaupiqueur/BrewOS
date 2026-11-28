package dev.thotaupiqueur.brewos.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class BrewPaletteTest {

    /** Text on the slate feature surfaces stays readable at either end of their gradient. */
    @Test
    fun textOnTheCellarSurfacesMeetsTheContrastOfNormalText() {
        val surfaces = listOf(BrewPalette.Cellar, BrewPalette.CellarRaised)
        val texts = listOf(BrewPalette.Foam, BrewPalette.FoamMuted, BrewPalette.CopperLight)
        surfaces.forEach { surface ->
            texts.forEach { text ->
                val ratio = contrastRatio(text, surface)
                assertTrue("$text on $surface: $ratio", ratio >= MIN_TEXT_CONTRAST)
            }
        }
    }

    /** The engraved lines stay in the background: well below the contrast of text. */
    @Test
    fun theEngravedLinesStayDiscreet() {
        assertTrue(contrastRatio(BrewPalette.CellarLine, BrewPalette.Cellar) < 3f)
    }

    /** The chosen pill filter: light text on slate in the light theme, slate on foam in the dark one. */
    @Test
    fun theChosenPillIsReadableInBothThemes() {
        assertTrue(contrastRatio(BrewPalette.Foam, BrewPalette.Cellar) >= MIN_TEXT_CONTRAST)
    }
}
