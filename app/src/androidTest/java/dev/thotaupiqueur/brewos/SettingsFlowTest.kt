package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.ui.BrewOsApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Real screens and real storage, in a database of their own. */
class SettingsFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var storage: BrewOsStorage

    @Before
    fun start() {
        context.deleteDatabase(DATABASE)
        storage = BrewOsStorage(context, DATABASE)
        val store = ProfileStore(storage.userProfiles, scope)
        composeRule.setContent { BrewOsApp(store) }
        waitForText("Profil et réglages")
    }

    @After
    fun stop() {
        scope.cancel()
        storage.close()
        context.deleteDatabase(DATABASE)
    }

    private fun waitForText(text: String) = composeRule.waitUntil(TIMEOUT_MILLIS) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun storedProfile() = runBlocking { storage.userProfiles.loadOrCreate() }

    private fun back() = composeRule.onNodeWithContentDescription("Retour").performClick()

    @Test
    fun choosingAUnitUpdatesThePreviewAndIsStored() {
        composeRule.onNodeWithText("Unités").performClick()
        composeRule.onNodeWithText("Fahrenheit (°F)").performScrollTo().performClick()

        composeRule.onNodeWithText("Fahrenheit (°F)").assertIsSelected()
        waitForText("151,7 °F")
        assertEquals(TemperatureUnit.FAHRENHEIT, storedProfile().units.temperature)

        composeRule.onNodeWithText("Revenir aux unités métriques").performScrollTo().performClick()
        waitForText("66,5 °C")
        composeRule.onNodeWithText("Revenir aux unités métriques").assertIsNotEnabled()
        assertEquals(TemperatureUnit.CELSIUS, storedProfile().units.temperature)

        back()
        composeRule.onNodeWithText("Profil et réglages").assertIsDisplayed()
    }

    @Test
    fun choosingAnAppearanceIsStored() {
        composeRule.onNodeWithText("Apparence").performClick()
        composeRule.onNodeWithText("Sombre").performClick()

        composeRule.onNodeWithText("Sombre").assertIsSelected()
        composeRule.waitForIdle()
        assertEquals(AppearancePreference.DARK, storedProfile().appearance)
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

        waitForText("Profil et réglages")
        composeRule.onNodeWithText("Thomas").assertIsDisplayed()
        assertEquals("Thomas", storedProfile().displayName)
    }

    private companion object {
        const val DATABASE = "settings-flow-test.db"
        const val TIMEOUT_MILLIS = 5_000L
    }
}
