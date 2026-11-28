package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.domain.equipment.BrewTechnique
import org.junit.Assert.assertFalse
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimator
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.ui.recipes.IngredientDraft
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val now: Instant = Instant.parse("2026-11-28T10:00:00Z")

class EquipmentDraftTest {
    @Test
    fun anUntouchedEquipmentDraftIsBlank() {
        val draft = EquipmentDraft.new("e")
        assertTrue(draft.isBlank)
        assertFalse(draft.copy(name = "Cuve").isBlank)
        assertFalse(draft.copy(technique = BrewTechnique.BIAB).isBlank)
        assertFalse(draft.withValue(EquipmentField.MASH_LOSS_LITERS) { it.copy(value = "1") }.isBlank)
    }

    private val imported = SourcedValue(
        3.25,
        DataSource("Mesuré au brassin", Reliability.USER_ENTERED, "détail", null, LocalDate.of(2026, 1, 2)),
    )
    private val profile = EquipmentProfile(
        "id", "Cuve", values = mapOf(EquipmentField.EVAPORATION_LITERS_PER_HOUR to imported), updatedAt = now,
    )

    @Test
    fun editingWithoutTouchingAValueKeepsItsWholeOrigin() {
        val saved = EquipmentDraft.of(profile).copy(name = "Autre").toProfile(now)
        assertEquals(imported, checkNotNull(saved).values.getValue(EquipmentField.EVAPORATION_LITERS_PER_HOUR))
    }

    @Test
    fun aChangedValueDoesNotKeepTheOldDetails() {
        val draft = EquipmentDraft.of(profile)
        val field = EquipmentField.EVAPORATION_LITERS_PER_HOUR
        val changed = draft.withValue(field) { it.copy(value = "4,5") }
        // The previous citation described the previous number: it is cleared.
        assertEquals("", changed.entry(field).citation)
        val saved = checkNotNull(changed.toProfile(now)).values.getValue(field)
        assertEquals(4.5, saved.value, 0.0)
        assertNull(saved.source)
    }

    @Test
    fun aTypedValueCarriesTheTypedOrigin() {
        val field = EquipmentField.EFFICIENCY_PERCENT
        val saved = EquipmentDraft.new("id").copy(name = "Cuve").withValue(field) {
            it.copy(value = "70", citation = "Mesure du 3 mai", reliability = Reliability.USER_ENTERED)
        }.toProfile(now)
        assertEquals("Mesure du 3 mai", checkNotNull(saved).values.getValue(field).source?.title)
        assertNull(saved.values.getValue(field).source?.verifiedOn)
        assertEquals(1, saved.values.size)
    }

    @Test
    fun errorsBlockSaving() {
        val draft = EquipmentDraft.new("id").withValue(EquipmentField.KETTLE_LOSS_LITERS) { it.copy(value = "abc") }
        assertEquals(2, draft.errors().size)
        assertNull(draft.toProfile(now))
    }
}

class WaterDraftTest {
    @Test
    fun blankFieldsStayUnknown() {
        val draft = WaterDraft.new("id").copy(name = "Eau", citation = "Analyse du labo")
        val saved = checkNotNull(draft.withIon(WaterIon.CALCIUM, "42,2").toProfile())
        assertEquals(setOf(WaterIon.CALCIUM), saved.ions.keys)
        assertNull(saved.alkalinityFrenchDegrees)
        assertEquals("Analyse du labo", saved.ions.getValue(WaterIon.CALCIUM).source?.title)
    }

    @Test
    fun anUnchangedImportedValueKeepsItsSource() {
        val source = DataSource("Hub'Eau", Reliability.BIBLIOGRAPHIC, "prélèvement 1")
        val profile = WaterProfile("id", "Eau", ions = mapOf(WaterIon.CALCIUM to SourcedValue(52.5, source)))
        val saved = checkNotNull(WaterDraft.of(profile).copy(district = "Nord").toProfile())
        assertEquals(source, saved.ions.getValue(WaterIon.CALCIUM).source)
        assertEquals("Nord", saved.district)
    }
}

class IngredientLotValuesTest {
    private val line = RecipeIngredient(
        id = "l", kind = IngredientKind.MALT, name = "Pale", stage = IngredientStage.MASH, amount = 5.0,
        extractDryBasisPercent = 80.5, moisturePercent = 4.2, colorEbc = 6.0, propertiesSource = "Certificat 12",
    )

    @Test
    fun editingALineNeverLosesItsLotValues() {
        assertEquals(line, IngredientDraft.of(line).toIngredient())
        val yeast = RecipeIngredient(
            id = "y", kind = IngredientKind.YEAST, name = "Levure", stage = IngredientStage.FERMENTATION,
            attenuationPercent = 79.0, propertiesSource = "Fiche",
        )
        assertEquals(yeast, IngredientDraft.of(yeast).toIngredient())
    }

    @Test
    fun lotValuesAreClearedWithAnotherCatalogueEntry() {
        val cleared = IngredientDraft.of(line).withCatalogSelection("autre", emptyList())
        assertEquals("", cleared.extract)
        assertEquals("", cleared.moisture)
        assertEquals("", cleared.color)
        assertEquals("", cleared.source)
    }

    @Test
    fun impossibleLotValuesAreRefused() {
        val draft = IngredientDraft.of(line).copy(extract = "120", moisture = "-1")
        assertEquals(2, draft.errors().size)
    }
}

class EstimateCardsTest {
    @Test
    fun theYuzuHazeSaysWhatIsMissingInsteadOfShowingNumbers() {
        val yuzu = BuiltInRecipes.yuzuHaze(now)
        val estimates = RecipeEstimator().estimate(yuzu, Catalog.EMPTY, null, RecipeBrewSettings(yuzu.id))
        val cards = estimateCards(estimates, QuantityFormatter())
        val gravity = cards.single { it.title == "Densité initiale" }
        assertNull(gravity.value)
        assertTrue(gravity.missing.any { "extrait" in it })
        assertTrue(gravity.missing.any { "rendement" in it })
        val ph = cards.single { it.title == "pH d'empâtage" }
        assertNull(ph.value)
        assertTrue(ph.missing.single().contains("modèle de pH sourcé"))
        assertTrue(cards.all { it.value != null || it.missing.isNotEmpty() || it.invalid.isNotEmpty() })
    }

    @Test
    fun aComputedEstimateCarriesItsExplanation() {
        val yuzu = BuiltInRecipes.yuzuHaze(now)
        val settings = RecipeBrewSettings(yuzu.id, targetCo2Volumes = 2.4, carbonationTemperatureC = 4.0)
        val cards = estimateCards(
            RecipeEstimator().estimate(yuzu, Catalog.EMPTY, null, settings), QuantityFormatter(),
        )
        val pressure = cards.single { it.title == "Pression de carbonatation forcée" }
        assertTrue(checkNotNull(pressure.value).contains("bar"))
        assertNotNull(pressure.explanation)
    }
}
