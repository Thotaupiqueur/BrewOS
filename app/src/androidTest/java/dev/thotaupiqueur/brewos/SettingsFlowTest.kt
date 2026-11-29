package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Real screens and real storage, in a database of their own. */
class SettingsFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app by lazy { AppUnderTest(composeRule, "settings-flow-test") }

    /** The profile is a section of its own; the settings are behind its gear. */
    @Before
    fun start() {
        app.start(onRecipes = false)
        app.openTab("Profil")
        app.waitForText("Ma brasserie")
    }

    @After
    fun stop() = app.stop()

    private fun back() = composeRule.onNodeWithContentDescription("Retour").performClick()

    private fun openSettings() {
        composeRule.onNodeWithContentDescription("Réglages").performClick()
        app.waitForText("Unités")
    }

    private fun openProgress() {
        composeRule.onNodeWithText("Voir tous les badges").performScrollTo().performClick()
        app.waitForText("Progression")
    }

    @Test
    fun theProfileShowsTheBrewerTheirLevelAndTheirBrewery() {
        composeRule.onNodeWithText("Brasseur").assertIsDisplayed()
        composeRule.onNodeWithText("Niveau 1 · Apprenti brasseur").assertIsDisplayed()
        composeRule.onNodeWithText("Aucun badge pour l'instant.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("0 profil(s) de matériel", substring = true).performScrollTo().assertIsDisplayed()
    }

    /** Only the built-in recipe is stored: it is not the brewer's work, so nothing is earned yet. */
    @Test
    fun theProgressStartsAtTheFirstLevelWithEveryBadgeToEarn() {
        openProgress()

        app.waitForText("Niveau 1 · Apprenti brasseur")
        composeRule.onNodeWithText("0 badge(s) sur 9").assertIsDisplayed()
        composeRule.onNodeWithText("Première recette").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Matériel par défaut", substring = true).performScrollTo().assertIsDisplayed()
    }

    /** The rules are one tap away instead of crowding the screen. */
    @Test
    fun theProgressRulesAreFoldedAndABadgeShowsItsRuleOnDemand() {
        openProgress()
        app.waitForText("Niveau 1 · Apprenti brasseur")
        composeRule.onNodeWithText("Les badges sont calculés", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Avoir 1 recette(s) à vous", substring = true).assertDoesNotExist()

        composeRule.onNodeWithText("Règles").performClick()
        composeRule.onNodeWithText("Les badges sont calculés", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Première recette").performScrollTo().performClick()
        composeRule.onNodeWithText("Avoir 1 recette(s) à vous", substring = true).assertExists()
    }

    @Test
    fun theSoundsCanBeTurnedOffInTheSettings() {
        openSettings()
        composeRule.onNodeWithText("Sons").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Jamais en mode silencieux", substring = true).assertExists()
    }

    @Test
    fun choosingAUnitUpdatesThePreviewAndIsStored() {
        openSettings()
        composeRule.onNodeWithText("Unités").performClick()
        composeRule.onNodeWithText("Fahrenheit (°F)").performScrollTo().performClick()

        composeRule.onNodeWithText("Fahrenheit (°F)").assertIsSelected()
        app.waitForText("151,7 °F")
        assertEquals(TemperatureUnit.FAHRENHEIT, app.storedProfile().units.temperature)

        composeRule.onNodeWithText("Revenir aux unités métriques").performScrollTo().performClick()
        app.waitForText("66,5 °C")
        composeRule.onNodeWithText("Revenir aux unités métriques").assertIsNotEnabled()
        assertEquals(TemperatureUnit.CELSIUS, app.storedProfile().units.temperature)

        back()
        composeRule.onNodeWithText("Réglages").assertIsDisplayed()
        back()
        composeRule.onNodeWithText("Ma brasserie").assertIsDisplayed()
    }

    @Test
    fun choosingAnAppearanceIsStored() {
        openSettings()
        composeRule.onNodeWithText("Apparence").performClick()
        composeRule.onNodeWithText("Sombre").performClick()

        composeRule.onNodeWithText("Sombre").assertIsSelected()
        composeRule.waitForIdle()
        assertEquals(AppearancePreference.DARK, app.storedProfile().appearance)
    }

    @Test
    fun theBreweryNameCanBeAddedLater() {
        composeRule.onNodeWithText("Modifier le profil").performClick()
        composeRule.onNodeWithText("Nom de la brasserie (facultatif)").performTextReplacement("Brasserie du Port")
        composeRule.onNodeWithText("Enregistrer").performClick()

        app.waitForText("Ma brasserie")
        composeRule.onNodeWithText("Brasserie du Port").assertIsDisplayed()
        assertEquals("Brasserie du Port", app.storedProfile().breweryName)
    }

    @Test
    fun editingTheNameSavesAndGoesBackToTheProfile() {
        composeRule.onNodeWithText("Modifier le profil").performClick()
        composeRule.onNodeWithText("Enregistrer").assertIsNotEnabled()
        composeRule.onNodeWithText("Nom ou pseudonyme").performTextReplacement("   ")
        composeRule.onNodeWithText("Le nom ne peut pas être vide.").assertIsDisplayed()
        composeRule.onNodeWithText("Enregistrer").assertIsNotEnabled()

        composeRule.onNodeWithText("Nom ou pseudonyme").performTextReplacement("Thomas")
        composeRule.onNodeWithText("Enregistrer").performClick()

        app.waitForText("Ma brasserie")
        composeRule.onNodeWithText("Thomas").assertIsDisplayed()
        assertEquals("Thomas", app.storedProfile().displayName)
    }
}
