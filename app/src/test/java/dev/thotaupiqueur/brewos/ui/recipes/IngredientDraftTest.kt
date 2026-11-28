package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import dev.thotaupiqueur.brewos.ui.TestCatalog
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientDraftTest {
    private val catalog = TestCatalog.catalog
    private fun draft(kind: IngredientKind = IngredientKind.HOP) = IngredientDraft.new("line", kind)

    private fun IngredientDraft.selecting(id: String) = withCatalogSelection(id, catalogChoices(catalog, kind))

    @Test
    fun selectingACatalogueEntryFillsTheNameButNeverATechnicalValue() {
        val draft = draft().selecting("hop.citra")

        assertEquals("Citra", draft.name)
        assertEquals("", draft.alpha)
        assertNull(draft.toIngredient()!!.alphaAcidPercent)
        assertEquals("Plage du fabricant : 11 à 13 %", draft.alphaHint(catalog, QuantityFormatter()))
    }

    /** A range taken from a directory of hops must not be presented as the manufacturer's. */
    @Test
    fun anAggregatedRangeIsNotPresentedAsTheManufacturersOne() {
        val indicative = catalog.copy(
            sources = catalog.sources.mapValues { it.value.copy(reliability = Reliability.INDICATIVE) },
        )
        val draft = draft().selecting("hop.citra")

        assertEquals("Plage indicative du catalogue : 11 à 13 %", draft.alphaHint(indicative, QuantityFormatter()))
        assertEquals("", draft.alpha)
    }

    private val today = LocalDate.of(2026, 11, 28)

    private fun yeast() = draft(IngredientKind.YEAST).selecting("yeast.fermentis.safale-us-05").copy(
        yeastForm = YeastPitchForm.PACK, packages = "2", cells = "100", manufactured = "28/10/2026",
        source = "Étiquette du paquet",
    )

    @Test
    fun theYeastDetailsAreStoredOnTheLine() {
        val line = yeast().toIngredient(today)!!

        assertEquals(YeastPitchForm.PACK, line.yeastForm)
        assertEquals(2, line.packageCount)
        assertEquals(100.0, line.cellsPerPackageBillions!!, 0.0)
        assertEquals(LocalDate.of(2026, 10, 28), line.manufacturedOn)
        assertNull("Starter values exist only for a starter.", line.starterVolumeLiters)
        assertEquals(yeast().copy(isNew = false), IngredientDraft.of(line).copy(name = yeast().name))
    }

    @Test
    fun starterValuesAreKeptOnlyForAStarter() {
        val starter = yeast().copy(yeastForm = YeastPitchForm.STARTER, starterVolume = "1,5", starterGravity = "1.036")
        assertTrue(starter.showsStarter)
        assertEquals(1.5, starter.toIngredient(today)!!.starterVolumeLiters!!, 0.0)
        assertEquals(1.036, starter.toIngredient(today)!!.starterGravity!!, 0.0)

        val dry = starter.withYeastForm(YeastPitchForm.DRY)
        assertEquals("", dry.starterVolume)
        assertNull(dry.toIngredient(today)!!.starterGravity)
    }

    @Test
    fun wrongYeastValuesAreRefused() {
        val errors = yeast().copy(packages = "1,5", cells = "0", manufactured = "31/02/2026").errors(today)

        assertEquals(3, errors.size)
        assertTrue(yeast().copy(manufactured = "01/12/2026").errors(today).single().contains("futur"))
        assertTrue(yeast().copy(manufactured = "2026-10-28").errors(today).isEmpty())
    }

    @Test
    fun changingTheCatalogueEntryClearsTheValuesOfTheLot() {
        val other = yeast().withCatalogSelection(null, emptyList())

        assertEquals("", other.cells)
        assertEquals("", other.manufactured)
        assertEquals("2", other.packages)
        assertEquals(YeastPitchForm.PACK, other.yeastForm)
    }

    @Test
    fun theYeastFeedbackComputesOnlyWhatItCanAndSaysWhatIsNotEstimated() {
        val feedback = yeast().yeastFeedback(catalog, QuantityFormatter(), today)

        assertEquals(
            listOf(
                "Cellules annoncées : 200 milliards (étiquette, à la fabrication)",
                "Âge : 31 jours depuis la fabrication",
                "Viabilité : non estimée, aucun modèle sourcé n'est intégré",
                "Plage de température du fabricant : 18 à 26 °C",
            ),
            feedback,
        )
    }

    @Test
    fun withoutSourceTheCellsAreNotCounted() {
        val feedback = yeast().copy(source = "").yeastFeedback(catalog, QuantityFormatter(), today)

        assertEquals("Cellules annoncées : non calculable, il manque : source de la valeur « cellules par paquet (étiquette) »", feedback.first())
    }

    @Test
    fun aStarterSaysItsGrowthIsNotEstimated() {
        val feedback = yeast().copy(yeastForm = YeastPitchForm.STARTER).yeastFeedback(catalog, QuantityFormatter(), today)

        assertTrue(feedback.contains("Croissance du starter : non estimée, aucun modèle sourcé n'est intégré"))
    }

    @Test
    fun theCatalogueChoicesAreInFrenchAlphabeticalOrder() {
        val names = catalog.hops.map { it.copy(id = it.id) }
        val extra = names.first().copy(id = "hop.extra", name = "Élan")
        val choices = catalogChoices(catalog.copy(hops = names + extra), IngredientKind.HOP)

        assertEquals(listOf("Citra", "Élan", "Hallertauer Magnum", "Mosaic"), choices.map { it.name })
    }

    @Test
    fun anAlphaTypedForAnotherHopIsNotCarriedOver() {
        val draft = draft().selecting("hop.citra").copy(alpha = "12").selecting("hop.mosaic")

        assertEquals("", draft.alpha)
    }

    @Test
    fun changingTheKindResetsTheSelectionUnitAndStage() {
        val malt = draft(IngredientKind.MALT)
        assertEquals(AmountUnit.KILOGRAMS, malt.unit)
        assertEquals(IngredientStage.MASH, malt.stage)

        val hop = malt.selecting("malt.generic.munich-light").withKind(IngredientKind.HOP)

        assertNull(hop.catalogId)
        assertEquals("", hop.name)
        assertEquals(AmountUnit.GRAMS, hop.unit)
        assertEquals(IngredientStage.BOIL, hop.stage)
        assertEquals(
            listOf(IngredientStage.FIRST_WORT, IngredientStage.BOIL, IngredientStage.WHIRLPOOL, IngredientStage.DRY_HOP),
            hop.stageChoices,
        )
    }

    @Test
    fun theStageDecidesWhichFieldsAreShownAndClearsTheOthers() {
        val boil = draft().withStage(IngredientStage.BOIL)
        assertTrue(boil.showsTiming && boil.showsAlpha)
        assertFalse(boil.showsTemperature || boil.showsDuration)

        val whirlpool = boil.withStage(IngredientStage.WHIRLPOOL).copy(timing = "20", temperature = "78")
        assertTrue(whirlpool.showsTemperature)

        val dryHop = whirlpool.withStage(IngredientStage.DRY_HOP)
        assertTrue(dryHop.showsDuration)
        assertFalse(dryHop.showsAlpha || dryHop.showsTiming)
        assertEquals("", dryHop.temperature)
        assertEquals("", dryHop.timing)
    }

    @Test
    fun validation() {
        assertTrue("Le nom est obligatoire." in draft().errors())
        val named = draft().copy(name = "Mon houblon")

        assertTrue(named.copy(amount = "abc").errors().any { it.contains("n'est pas un nombre") })
        assertNull("An amount, when entered, is strictly positive.", named.copy(amount = "0").toIngredient())
        assertNull(named.copy(amount = "10,8", alpha = "80").toIngredient())
        assertNull(named.copy(timing = "20,5").toIngredient())
        assertEquals(10.8, named.copy(amount = "10,8", alpha = "12").toIngredient()!!.amount!!, 0.0)
        assertNull(named.toIngredient()!!.amount)
    }

    @Test
    fun theLineHoldsWhatWasTyped() {
        val line = draft().selecting("hop.mosaic").withStage(IngredientStage.WHIRLPOOL)
            .copy(amount = "15", timing = "20", temperature = "78", note = "  essai  ")
            .toIngredient()!!

        assertEquals("hop.mosaic", line.catalogId)
        assertEquals("Mosaic", line.name)
        assertEquals(AmountUnit.GRAMS, line.unit)
        assertEquals(20, line.timingMinutes)
        assertEquals(78.0, line.temperatureC!!, 0.0)
        assertEquals("essai", line.note)
    }

    @Test
    fun aCustomIngredientHasNoCatalogueIdentifier() {
        assertNull(draft(IngredientKind.ADDITIVE).copy(name = "Coriandre").toIngredient()!!.catalogId)
    }

    @Test
    fun editingEveryYuzuHazeLineWithoutAChangeAltersNothing() {
        BuiltInRecipes.yuzuHaze(Instant.EPOCH).ingredients.forEach { line ->
            assertEquals(line, IngredientDraft.of(line).toIngredient())
        }
    }
}
