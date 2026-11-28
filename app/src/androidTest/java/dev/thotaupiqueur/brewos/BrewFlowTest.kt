package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import dev.thotaupiqueur.brewos.domain.brew.MeasurementKind
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class BrewFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app by lazy { AppUnderTest(composeRule, "brew-flow-test") }

    @org.junit.Before
    fun start() = app.start()

    @After
    fun stop() = app.stop()

    private fun click(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun scrollAndClick(text: String) = composeRule.onNodeWithText(text).performScrollTo().performClick()

    private fun type(label: String, text: String) =
        composeRule.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextInput(text)

    private fun openCalculations() {
        click("Yuzu Haze")
        app.waitForText("Calculs et brassage")
        scrollAndClick("Calculs et brassage")
        app.waitForText("Estimations")
    }

    @Test
    fun theYuzuHazeEstimatesSayWhatIsMissingAndRefuseThePh() {
        openCalculations()
        composeRule.onNodeWithText("Densité initiale").performScrollTo()
        composeRule.onAllNodesWithText("Non calculable. Il manque", substring = true).onFirst().assertExists()
        composeRule.onNodeWithText("modèle de pH sourcé", substring = true).performScrollTo().assertExists()
    }

    @Test
    fun anEquipmentValueIsStoredWithItsSource() {
        click("Brassage")
        click("Matériel")
        scrollAndClick("Ajouter un matériel")
        type("Nom du matériel", "Cuve de test")
        val field = EquipmentField.EFFICIENCY_PERCENT
        type("${field.label} (%)", "70")
        type("Source : ${field.label}", "Mesure de test")
        scrollAndClick("Enregistrer le matériel")

        composeRule.waitUntil(10_000) { app.storedBrewing().equipment.size == 1 }
        val value = app.storedBrewing().equipment.single().values.getValue(field)
        assertEquals(70.0, value.value, 0.0)
        assertEquals("Mesure de test", value.source?.title)
    }

    @Test
    fun aBrewKeepsOnlyTheMeasurementsThatWereTyped() {
        openCalculations()
        scrollAndClick("Démarrer un brassin")
        app.waitForText("Jour de brassage")
        composeRule.waitUntil(10_000) { app.storedBrewing().sessions.size == 1 }
        assertEquals(0, app.storedBrewing().sessions.single().measurements.size)

        type("Valeur (°C)", "66,2")
        scrollAndClick("Enregistrer la mesure")

        composeRule.waitUntil(10_000) { app.storedBrewing().sessions.single().measurements.size == 1 }
        val measurement = app.storedBrewing().sessions.single().measurements.single()
        assertEquals(MeasurementKind.MASH_TEMPERATURE, measurement.kind)
        assertEquals(66.2, measurement.value, 0.0)

        composeRule.onNodeWithText("Démarrer le minuteur de 60 min").performScrollTo().performClick()
        app.waitForText("Reste", substring = true)
    }

    @Test
    fun theCatalogueWaterKeepsItsMissingAlkalinityAndAnOfflineSearchSaysSo() {
        click("Brassage")
        click("Eaux")
        scrollAndClick("Copier : Eau d'Anglet (robinet)")
        app.waitForText("Analyse d'eau")
        composeRule.waitUntil(10_000) { app.storedBrewing().waterProfiles.size == 1 }
        val water = app.storedBrewing().waterProfiles.single()
        assertNull(water.alkalinityFrenchDegrees)

        composeRule.onNodeWithContentDescription("Retour").performClick()
        scrollAndClick("Rechercher par commune (Hub'Eau)")
        type("Nom de la commune ou code INSEE", "Ville")
        scrollAndClick("Rechercher")
        app.waitForText("réseau coupé pour le test", substring = true)
    }

    @Test
    fun theBackupScreenIsReachableFromTheSettings() {
        app.openTab("Profil")
        composeRule.onNodeWithContentDescription("Réglages").performClick()
        scrollAndClick("Sauvegarde et restauration")
        composeRule.onNodeWithText("Exporter une sauvegarde").assertExists()
        composeRule.onNodeWithText("Restaurer une sauvegarde").assertExists()
        composeRule.onAllNodes(hasScrollAction()).onFirst().assertExists()
    }
}
