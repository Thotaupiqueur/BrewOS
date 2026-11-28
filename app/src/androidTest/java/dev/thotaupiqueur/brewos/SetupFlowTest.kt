package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.water.WaterImport
import dev.thotaupiqueur.brewos.domain.water.WaterImportBuilder
import dev.thotaupiqueur.brewos.domain.water.WaterQualitySource
import dev.thotaupiqueur.brewos.domain.water.WaterSample
import dev.thotaupiqueur.brewos.domain.water.WaterSector
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The first launch setup, with the real storage. The water database is simulated. */
class SetupFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val water = object : WaterQualitySource {
        override fun searchSectors(query: String) =
            listOf(WaterSector("00000", "VILLE D'ESSAI", null, "1", "RESEAU D'ESSAI", 2026))

        /** One result below its threshold, as the real service publishes it. */
        override fun fetchProfile(sector: WaterSector, consultedOn: LocalDate, id: String): WaterImport {
            val sodium = WaterSample("1375", "162", "<5", "2026-06-11T12:31:00Z", "S1", "L")
            val import = WaterImportBuilder.build(sector, listOf(sodium), consultedOn, id)
            return import.copy(profile = import.profile.copy(name = "Eau d'essai"))
        }
    }

    private val app by lazy { AppUnderTest(composeRule, "setup-flow-test", firstLaunch = true, water = water) }

    @Before
    fun start() = app.start()

    @After
    fun stop() = app.stop()

    private fun click(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun scrollAndClick(text: String) = composeRule.onNodeWithText(text).performScrollTo().performClick()

    private fun type(label: String, text: String) =
        composeRule.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextInput(text)

    @Test
    fun theWholeSetupCanBeSkippedAndIsNotShownAgain() {
        scrollAndClick("Passer la configuration")
        app.waitForText("Yuzu Haze")

        val profile = app.storedProfile()
        assertEquals(false, profile.setupPending)
        assertEquals(UserProfile.DEFAULT_NAME, profile.displayName)
        assertEquals(0, app.storedBrewing().equipment.size)
        assertEquals(0, app.storedBrewing().waterProfiles.size)
    }

    @Test
    fun theCompletedSetupIsStoredAndCanBeEditedInTheSettings() {
        scrollAndClick("Configurer mon profil")
        type("Nom ou pseudonyme", "Camille")
        type("Nom de la brasserie (facultatif)", "Brasserie du Port")
        scrollAndClick("Continuer")

        app.waitForText("Vos unités")
        scrollAndClick("Fahrenheit (°F)")
        scrollAndClick("Continuer")

        app.waitForText("Votre eau")
        scrollAndClick("Rechercher mon eau (Hub'Eau)")
        type("Nom de la commune ou code INSEE", "ville")
        scrollAndClick("Rechercher")
        app.waitForText("VILLE D'ESSAI")
        scrollAndClick("VILLE D'ESSAI")
        app.waitForText("Retenir cette eau")
        composeRule.onNodeWithText("sous le seuil (<5)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sodium : « <5 » · 11/06/2026 · prélèvement S1 · laboratoire")
            .performScrollTo().assertIsDisplayed()
        scrollAndClick("Retenir cette eau")
        app.waitForText("Eau d'essai")
        // Nothing is written before the end of the setup.
        assertEquals(0, app.storedBrewing().waterProfiles.size)
        scrollAndClick("Continuer")

        app.waitForText("Votre matériel")
        type("Nom du matériel", "Ma cuve")
        scrollAndClick("Continuer")

        app.waitForText("Récapitulatif")
        composeRule.onNodeWithText("Brasserie du Port").assertIsDisplayed()
        scrollAndClick("Terminer")
        app.waitForText("Yuzu Haze")

        val profile = app.storedProfile()
        assertEquals("Camille", profile.displayName)
        assertEquals("Brasserie du Port", profile.breweryName)
        assertEquals(TemperatureUnit.FAHRENHEIT, profile.units.temperature)
        assertEquals(false, profile.setupPending)
        assertEquals(listOf("Eau d'essai"), app.storedBrewing().waterProfiles.map { it.name })
        // Read back from the database: the threshold is kept, and no concentration is made of it.
        val stored = app.storedBrewing().waterProfiles.single()
        assertEquals(emptyMap<Any, Any>(), stored.ions)
        assertEquals(listOf("<5"), stored.importRecord?.observations?.map { it.publishedText })
        assertEquals(listOf("Ma cuve"), app.storedBrewing().equipment.map { it.name })

        // The home screen greets the brewer by name, and the profile shows their brewery.
        composeRule.onNodeWithText("Bonjour, Camille").assertIsDisplayed()
        app.openTab("Profil")
        app.waitForText("Ma brasserie")
        composeRule.onNodeWithText("Brasserie du Port").assertIsDisplayed()
        scrollAndClick("Matériel")
        app.waitForText("Ma cuve")
        composeRule.onNodeWithContentDescription("Retour").performClick()
        app.waitForText("Ma brasserie")
        scrollAndClick("Eaux")
        app.waitForText("Eau d'essai")
    }

    @Test
    fun theBackButtonReturnsToThePreviousStepAndAnUnnamedEquipmentBlocks() {
        scrollAndClick("Configurer mon profil")
        composeRule.onNodeWithContentDescription("Retour").performClick()
        app.waitForText("Préparez votre profil de brassage")

        scrollAndClick("Configurer mon profil")
        repeat(3) { scrollAndClick("Passer cette étape") }
        app.waitForText("Votre matériel")
        type("Volume utilisable de la cuve (L)", "30")
        composeRule.onNodeWithText("Continuer").performScrollTo().assertIsNotEnabled()
        scrollAndClick("Passer cette étape")

        app.waitForText("Récapitulatif")
        scrollAndClick("Terminer")
        app.waitForText("Yuzu Haze")
        assertEquals(0, app.storedBrewing().equipment.size)
    }
}
