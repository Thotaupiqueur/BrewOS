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

    @Before
    fun start() {
        app.start()
        composeRule.onNodeWithText("Réglages").performClick()
        app.waitForText("Profil et réglages")
    }

    @After
    fun stop() = app.stop()

    private fun back() = composeRule.onNodeWithContentDescription("Retour").performClick()

    @Test
    fun choosingAUnitUpdatesThePreviewAndIsStored() {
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
        composeRule.onNodeWithText("Profil et réglages").assertIsDisplayed()
    }

    @Test
    fun choosingAnAppearanceIsStored() {
        composeRule.onNodeWithText("Apparence").performClick()
        composeRule.onNodeWithText("Sombre").performClick()

        composeRule.onNodeWithText("Sombre").assertIsSelected()
        composeRule.waitForIdle()
        assertEquals(AppearancePreference.DARK, app.storedProfile().appearance)
    }

    @Test
    fun theBreweryNameCanBeAddedLater() {
        composeRule.onNodeWithText("Brasseur").performClick()
        composeRule.onNodeWithText("Nom de la brasserie (facultatif)").performTextReplacement("Brasserie du Port")
        composeRule.onNodeWithText("Enregistrer").performClick()

        app.waitForText("Profil et réglages")
        composeRule.onNodeWithText("Brasserie du Port").assertIsDisplayed()
        assertEquals("Brasserie du Port", app.storedProfile().breweryName)
    }

    @Test
    fun editingTheNameSavesAndGoesBackToTheSettings() {
        composeRule.onNodeWithText("Brasseur").performClick()
        composeRule.onNodeWithText("Enregistrer").assertIsNotEnabled()
        composeRule.onNodeWithText("Nom ou pseudonyme").performTextReplacement("   ")
        composeRule.onNodeWithText("Le nom ne peut pas être vide.").assertIsDisplayed()
        composeRule.onNodeWithText("Enregistrer").assertIsNotEnabled()

        composeRule.onNodeWithText("Nom ou pseudonyme").performTextReplacement("Thomas")
        composeRule.onNodeWithText("Enregistrer").performClick()

        app.waitForText("Profil et réglages")
        composeRule.onNodeWithText("Thomas").assertIsDisplayed()
        assertEquals("Thomas", app.storedProfile().displayName)
    }
}
