package dev.thotaupiqueur.brewos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.thotaupiqueur.brewos.ui.components.BrewTab
import dev.thotaupiqueur.brewos.ui.components.BrewTabBar
import dev.thotaupiqueur.brewos.ui.components.EngravedHeading
import dev.thotaupiqueur.brewos.ui.components.HeroSpec
import dev.thotaupiqueur.brewos.ui.components.LabelInk
import dev.thotaupiqueur.brewos.ui.components.LabelSpecGrid
import dev.thotaupiqueur.brewos.ui.components.TicketButton
import dev.thotaupiqueur.brewos.ui.recipes.VitalCellModel
import dev.thotaupiqueur.brewos.ui.theme.BrewOsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The values below are arbitrary test values; they describe no real beer. */
class LabelElementsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theChosenTabIsAnnouncedAsSelected() {
        composeRule.setContent {
            BrewOsTheme {
                var chosen by remember { mutableStateOf("a") }
                val tabs = listOf(
                    BrewTab("a", "Accueil", R.drawable.ic_home),
                    BrewTab("b", "Profil", R.drawable.ic_profile),
                )
                BrewTabBar(tabs, chosen, onSelect = { chosen = it })
            }
        }
        composeRule.onNode(hasText("Accueil") and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText("Profil") and isSelectable()).assertIsNotSelected().performClick()
        composeRule.onNode(hasText("Profil") and isSelectable()).assertIsSelected()
    }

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

    @Test
    fun theTicketButtonKeepsItsWordsAsWritten() {
        var clicks = 0
        composeRule.setContent { BrewOsTheme { TicketButton("Préparer le brassin", { clicks++ }) } }

        composeRule.onNodeWithText("Préparer le brassin").performClick()
        composeRule.runOnIdle { assertEquals(1, clicks) }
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
