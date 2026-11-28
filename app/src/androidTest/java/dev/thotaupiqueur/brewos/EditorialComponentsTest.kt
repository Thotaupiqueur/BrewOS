package dev.thotaupiqueur.brewos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.FermentationEntry
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.brew.BrewStageRail
import dev.thotaupiqueur.brewos.ui.brew.FermentationChart
import dev.thotaupiqueur.brewos.ui.brew.fermentationSeries
import dev.thotaupiqueur.brewos.ui.components.PillFilterRow
import dev.thotaupiqueur.brewos.ui.theme.BrewOsTheme
import java.time.Instant
import org.junit.Rule
import org.junit.Test

/** Readings below are arbitrary test values; they describe no real beer. */
class EditorialComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val t0 = Instant.ofEpochSecond(1_800_000_000)
    private val recipe = Recipe("r", "Blonde", t0)

    private fun session(vararg gravities: Double) = BrewSession(
        "s", recipe, null, t0, t0, BrewStatus.FERMENTING,
        fermentation = gravities.mapIndexed { i, g ->
            FermentationEntry("e$i", t0.plusSeconds(86_400L * (i + 1)), gravity = g)
        },
    )

    @Test
    fun theChosenPillIsAnnouncedAsSelected() {
        composeRule.setContent {
            BrewOsTheme {
                var chosen by remember { mutableStateOf("a") }
                PillFilterRow(listOf("a" to "Toutes", "b" to "Favoris"), chosen, onSelect = { chosen = it })
            }
        }
        composeRule.onNodeWithText("TOUTES").assertIsSelected()
        composeRule.onNodeWithText("FAVORIS").assertIsNotSelected().performClick()
        composeRule.onNodeWithText("FAVORIS").assertIsSelected()
        composeRule.onNodeWithText("TOUTES").assertIsNotSelected()
    }

    @Test
    fun theFermentationCurveIsReadInOneSentence() {
        composeRule.setContent { BrewOsTheme { FermentationChart(fermentationSeries(session(1.040, 1.020)), QuantityFormatter()) } }
        composeRule.mainClock.advanceTimeBy(2_000)

        composeRule.onNode(hasContentDescription("Courbe de densité, 2 points", substring = true)).assertIsDisplayed()
        composeRule.onNodeWithText("Relevés de fermentation").assertIsDisplayed()
    }

    @Test
    fun aSingleReadingDrawsNoCurve() {
        composeRule.setContent { BrewOsTheme { FermentationChart(fermentationSeries(session(1.040)), QuantityFormatter()) } }

        composeRule.onNodeWithText("Une courbe s'affiche à partir de deux densités relevées.").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Courbe de densité", substring = true)).assertDoesNotExist()
    }

    @Test
    fun theStageRailSaysTheCurrentStage() {
        composeRule.setContent { BrewOsTheme { BrewStageRail(session()) } }

        composeRule.onNode(hasContentDescription("Étape 2 sur 4 : Fermentation")).assertIsDisplayed()
    }
}
