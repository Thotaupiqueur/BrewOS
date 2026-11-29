package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.thotaupiqueur.brewos.ui.components.EngravedHeading
import dev.thotaupiqueur.brewos.ui.components.HeroSpec
import dev.thotaupiqueur.brewos.ui.components.LabelInk
import dev.thotaupiqueur.brewos.ui.components.LabelSpecGrid
import dev.thotaupiqueur.brewos.ui.recipes.VitalCellModel
import dev.thotaupiqueur.brewos.ui.theme.BrewOsTheme
import org.junit.Rule
import org.junit.Test

/** The values below are arbitrary test values; they describe no real beer. */
class LabelElementsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theSpecGridSaysWhereEachValueComesFromAndWhatIsMissing() {
        composeRule.setContent {
            BrewOsTheme {
                LabelSpecGrid(
                    listOf(
                        VitalCellModel("Alcool", "5 %", "visé"),
                        VitalCellModel("Amertume", "30 IBU", "estimé"),
                        VitalCellModel("Couleur", null, null),
                    ),
                    LabelInk.OnParchment,
                )
            }
        }
        listOf("Alcool : 5 %, visé", "Amertume : 30 IBU, estimé", "Couleur : non calculé").forEach {
            composeRule.onNode(hasContentDescription(it)).assertIsDisplayed()
        }
    }

    /** The engraved frame leaves the title readable, in its own case, even when it is long. */
    @Test
    fun aFramedHeadingShowsItsTitle() {
        composeRule.setContent { BrewOsTheme { EngravedHeading("Récemment modifiées") } }

        composeRule.onNodeWithText("Récemment modifiées").assertIsDisplayed()
    }

    /** In a hero, a spec without a value says it is to be completed rather than disappearing. */
    @Test
    fun aHeroSpecWithoutAValueSaysItIsToBeCompleted() {
        composeRule.setContent { BrewOsTheme { HeroSpec("Houblons", null) } }

        composeRule.onNode(hasContentDescription("Houblons : à compléter")).assertExists()
    }
}
