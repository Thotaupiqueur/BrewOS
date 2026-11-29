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

    /** The parchment label blocks keep their own inks in both themes. */
    @Test
    fun theInksAreReadableOnParchment() {
        listOf(BrewPalette.Ink, BrewPalette.InkMuted, BrewPalette.CopperInk).forEach { ink ->
            val ratio = contrastRatio(ink, BrewPalette.Parchment)
            assertTrue("$ink: $ratio", ratio >= MIN_TEXT_CONTRAST)
        }
    }

    /** The ticket button and the chosen tab: slate words on copper and on foam. */
    @Test
    fun theTicketButtonAndTheChosenTabAreReadable() {
        listOf(BrewPalette.CopperLight, BrewPalette.Foam).forEach { fill ->
            val ratio = contrastRatio(BrewPalette.Ink, fill)
            assertTrue("$fill: $ratio", ratio >= MIN_TEXT_CONTRAST)
        }
    }

    /** Framing engravings are meant to be seen: at least the contrast of a graphical object. */
    @Test
    fun theFramingEngravingsAreClearlyVisible() {
        listOf(
            BrewPalette.EngravingOnDark to BrewPalette.Cellar,
            BrewPalette.EngravingOnDark to BrewPalette.CellarRaised,
            BrewPalette.EngravingOnLight to BrewPalette.Parchment,
            BrewPalette.EngravingOnLight to brewOsColorScheme(null, dark = false).background,
            BrewPalette.EngravingOnDark to brewOsColorScheme(null, dark = true).background,
        ).forEach { (line, behind) ->
            val ratio = contrastRatio(line, behind)
            assertTrue("$line on $behind: $ratio", ratio >= 3f)
        }
    }
}
