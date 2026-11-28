package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The home screen and the recipe cards, on real screens and storage. */
class HomeFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app by lazy { AppUnderTest(composeRule, "home-flow-test") }

    @Before
    fun start() = app.start(onRecipes = false)

    @After
    fun stop() = app.stop()

    /** No brew yet: the recipe being worked on leads, with the way to prepare its brew. */
    @Test
    fun theHomeGreetsTheBrewerAndLeadsToTheBrewOfTheRecipeOnTheBench() {
        composeRule.onNodeWithText("Bonjour, Brasseur").assertIsDisplayed()
        composeRule.onNodeWithText("Yuzu Haze").assertIsDisplayed()
        composeRule.onNodeWithText("Vos recettes, brassins et badges apparaîtront ici.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Préparer le brassin").performScrollTo().performClick()
        app.waitForText("Estimations")
    }

    @Test
    fun theAvatarOpensTheProfile() {
        composeRule.onNodeWithContentDescription("Ouvrir mon profil").performClick()
        app.waitForText("Ma brasserie")
    }

    /** The Yuzu Haze has target gravities but no sourced colour: the card says so. */
    @Test
    fun aRecipeCardShowsItsTargetedAlcoholAndNoMadeUpColour() {
        app.openTab("Recettes")
        app.waitForText("Hazy Pale Ale", substring = true)

        composeRule.onNode(hasContentDescription("Alcool : 5,5 à 5,8", substring = true)).assertExists()
        composeRule.onNode(hasContentDescription("visé", substring = true)).assertExists()
        composeRule.onNode(hasContentDescription("Couleur non calculée")).assertExists()
        composeRule.onNode(hasContentDescription("Amertume : non calculé")).assertExists()
    }
}
