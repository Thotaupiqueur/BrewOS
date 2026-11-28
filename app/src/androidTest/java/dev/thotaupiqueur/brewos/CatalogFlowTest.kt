package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CatalogFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app by lazy { AppUnderTest(composeRule, "catalog-flow-test") }

    @Before
    fun start() {
        // The catalogue is no longer a tab: it opens from the home screen (and from the recipes).
        app.start(onRecipes = false)
        composeRule.onNodeWithText("Catalogue").performClick()
        app.waitForText("Catégories")
    }

    @After
    fun stop() = app.stop()

    private fun scrollList(text: String) =
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))

    @Test
    fun theSearchIgnoresAccentsAndOpensTheSheet() {
        composeRule.onNode(hasSetTextAction()).performTextInput("PECHE")
        // Several hops mention peach: the list is scrolled to the one looked for.
        app.waitForText("Houblons")
        scrollList("Mosaic")

        composeRule.onNodeWithText("Mosaic").performClick()

        app.waitForText("11,5 à 13,5 %")
        // The notice is folded: a line says the essential, the full text is one tap away.
        composeRule.onNodeWithText("Valeurs indicatives à recouper", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Fiabilité des valeurs").performClick()
        composeRule.onNodeWithText("Valeurs indicatives à recouper", substring = true).assertExists()
    }

    @Test
    fun aCategoryShowsTheProvenanceAndTheWaterWithoutAlkalinity() {
        composeRule.onNodeWithText("Profils d'eau").performClick()
        composeRule.onNodeWithText("Votre saisie").assertIsDisplayed()
        composeRule.onNodeWithText("Eau d'Anglet (robinet)").performClick()

        app.waitForText("42,2 mg/L")
        composeRule.onNodeWithText("alcalinité (TAC)", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun anOpenDataHopShowsItsRangesItsLicenceAndThatItWasNotChecked() {
        composeRule.onNodeWithText("Houblons").performClick()
        app.waitForText("Rechercher dans la catégorie")
        composeRule.onNode(hasSetTextAction()).performTextInput("strisselspalt")
        // The typed text matches too: the row is the node that is not the search field.
        composeRule.onNode(hasText("Strisselspalt") and !hasSetTextAction()).performClick()

        app.waitForText("1,8 à 5,7 %")
        composeRule.onNodeWithText("licence CC BY 4.0 (https", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Collecté le", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Date de vérification : aucune").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aStyleShowsItsRanges() {
        scrollList("21C · Hazy IPA")
        composeRule.onNodeWithText("21C · Hazy IPA").performClick()

        app.waitForText("1.060 à 1.085")
        composeRule.onNodeWithText("25 à 60 IBU").assertIsDisplayed()
    }

    @Test
    fun theSynchronisationHasNoAddressAndAFailureKeepsTheBundledCatalogue() {
        scrollList("Mise à jour du catalogue")
        composeRule.onNodeWithText("Mise à jour du catalogue").performClick()
        composeRule.onNodeWithText("Synchroniser maintenant").assertIsNotEnabled()
        assertTrue("Nothing is requested before the user asks.", app.requests.isEmpty())

        composeRule.onNode(hasSetTextAction()).performTextInput("https://example.org/catalog.json")
        composeRule.onNodeWithText("Synchroniser maintenant").performScrollTo().performClick()

        app.waitForText("réseau coupé pour le test", substring = true)
        assertEquals(1, app.requests.size)
        composeRule.onNodeWithText("Catalogue de l'application, version 2026-11-20.1").assertExists()
        composeRule.onNodeWithContentDescription("Retour").performClick()
        app.waitForText("Données") // The list keeps its position, at the bottom.
    }
}
