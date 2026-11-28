package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    /** No beer colour, then the whole rendered range and beyond, in SRM. */
    private val beers: List<BeerColor?> =
        listOf<BeerColor?>(null) + (0..90).map { BeerColor.srm(it / 2.0) }

    private fun ColorScheme.textPairs(): List<Pair<Color, Color>> {
        val surfaces = listOf(
            surface, background, surfaceVariant, surfaceContainerLowest, surfaceContainerLow,
            surfaceContainer, surfaceContainerHigh, surfaceContainerHighest,
        )
        return surfaces.flatMap { listOf(primary to it, onSurface to it, onSurfaceVariant to it) } + listOf(
            onPrimary to primary,
            onPrimaryContainer to primaryContainer,
            onSecondaryContainer to secondaryContainer,
            inversePrimary to inverseSurface,
            inverseOnSurface to inverseSurface,
        )
    }

    @Test
    fun textStaysReadableForEveryBeerColourInBothThemes() {
        for (dark in listOf(false, true)) {
            for (beer in beers) {
                brewOsColorScheme(beer, dark).textPairs().forEach { (text, behind) ->
                    val ratio = contrastRatio(text, behind)
                    assertTrue(
                        "EBC ${beer?.ebc}, dark=$dark: $text on $behind is $ratio",
                        ratio >= MIN_TEXT_CONTRAST,
                    )
                }
            }
        }
    }

    @Test
    fun withoutABeerTheAccentIsTheReferenceAmber() {
        assertEquals(Color(0xFF9A5B14), brewOsColorScheme(null, dark = false).primary)
        assertEquals(Color(0xFFE0A04A), brewOsColorScheme(null, dark = true).primary)
    }

    @Test
    fun theAccentFollowsTheBeerColour() {
        assertNotEquals(
            brewOsColorScheme(BeerColor.srm(6.0), dark = false).primary,
            brewOsColorScheme(BeerColor.srm(17.0), dark = false).primary,
        )
    }

    @Test
    fun aReadableBeerColourIsKeptUnchanged() {
        // SRM 24 is dark enough to be used as it is on light surfaces.
        assertEquals(BeerColorRenderer.color(BeerColor.srm(24.0)), accentColor(BeerColor.srm(24.0), dark = false))
    }

    @Test
    fun theRendererFollowsTheReferenceTable() {
        assertEquals(Color(248, 247, 83), BeerColorRenderer.color(BeerColor.srm(2.0)))
        assertEquals(Color(191, 129, 58), BeerColorRenderer.color(BeerColor.srm(10.0)))
        assertEquals(Color(8, 7, 7), BeerColorRenderer.color(BeerColor.srm(40.0)))
        // Halfway between SRM 4 (236, 230, 26) and SRM 6 (213, 188, 38).
        assertEquals(Color(225, 209, 32), BeerColorRenderer.color(BeerColor.srm(5.0)))
    }

    @Test
    fun theRendererClampsToItsTableAndRejectsNonFiniteValues() {
        assertEquals(BeerColorRenderer.color(BeerColor.srm(2.0)), BeerColorRenderer.color(BeerColor.srm(0.0)))
        assertEquals(BeerColorRenderer.color(BeerColor.srm(40.0)), BeerColorRenderer.color(BeerColor.srm(80.0)))
        assertThrows(IllegalArgumentException::class.java) { BeerColorRenderer.color(BeerColor.ebc(Double.NaN)) }
    }

    @Test
    fun appearanceDecidesBetweenLightAndDark() {
        assertTrue(AppearancePreference.SYSTEM.isDark(systemInDarkTheme = true))
        assertTrue(!AppearancePreference.SYSTEM.isDark(systemInDarkTheme = false))
        assertTrue(!AppearancePreference.LIGHT.isDark(systemInDarkTheme = true))
        assertTrue(AppearancePreference.DARK.isDark(systemInDarkTheme = false))
    }

    @Test
    fun measurementsUseTabularFigures() {
        assertEquals("tnum", Typography().measurement.fontFeatureSettings)
    }
}
