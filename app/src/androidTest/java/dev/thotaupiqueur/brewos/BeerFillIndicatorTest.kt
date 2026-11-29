package dev.thotaupiqueur.brewos

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.ui.components.BeerSwatch
import dev.thotaupiqueur.brewos.ui.components.LoadingIndicator
import dev.thotaupiqueur.brewos.ui.theme.BrewOsTheme
import org.junit.Rule
import org.junit.Test

/** The two elements that replace the filling glass: the wait indicator and the colour swatch. */
class LoadingIndicatorTest {
    @get:Rule
    val composeRule = createComposeRule()

    /** Screen readers hear a busy state with words, not a percentage. */
    @Test
    fun theIndicatorIsAnnouncedAsAnIndeterminateWait() {
        composeRule.setContent { BrewOsTheme { LoadingIndicator("Chargement") } }
        composeRule.mainClock.advanceTimeBy(1_000)

        composeRule.onNodeWithContentDescription("Chargement")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate))
    }

    @Test
    fun aSwatchSaysWhatItShows() {
        composeRule.setContent { BrewOsTheme { BeerSwatch(BeerColor.ebc(12.0), "Pastille de couleur estimée 12 EBC") } }

        composeRule.onNodeWithContentDescription("Pastille de couleur estimée 12 EBC").assertIsDisplayed()
    }
}
