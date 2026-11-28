package dev.thotaupiqueur.brewos.domain.recipe

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.YeastEntry
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Illustrative values only: they describe no real lot, equipment or yeast. */
internal object EstimateFixtures {
    val now: Instant = Instant.parse("2026-11-28T10:00:00Z")
    private val source = DataSource("Valeur de test", Reliability.USER_ENTERED)

    val catalog = Catalog.EMPTY.copy(
        sources = mapOf("src.test" to source),
        yeasts = listOf(
            YeastEntry(
                id = "yeast.test", name = "Levure de test", type = "ale", form = YeastForm.DRY,
                sourceIds = listOf("src.test"),
                apparentAttenuationPercent = ValueRange(75.0, 80.0),
                dosageGramsPerHectoliter = ValueRange(50.0, 80.0),
            ),
        ),
    )

    val equipment = EquipmentProfile(
        id = "equipment-1",
        name = "Cuve de test",
        values = mapOf(
            EquipmentField.EFFICIENCY_PERCENT to 70.0,
            EquipmentField.EVAPORATION_LITERS_PER_HOUR to 3.0,
            EquipmentField.COOLING_SHRINKAGE_PERCENT to 4.0,
            EquipmentField.KETTLE_LOSS_LITERS to 1.0,
            EquipmentField.GRAIN_ABSORPTION_LITERS_PER_KG to 1.0,
            EquipmentField.MASH_LOSS_LITERS to 0.0,
            EquipmentField.HOP_ABSORPTION_LITERS_PER_KG to 5.0,
        ).mapValues { SourcedValue(it.value, source) },
        updatedAt = now,
    )

    val recipe = Recipe(
        id = "recipe-1",
        name = "Recette de test",
        createdAt = now,
        packagedVolumeLiters = 18.0,
        fermenterVolumeLiters = 20.0,
        process = ProcessParameters(mashTemperatureC = 66.0, mashDurationMinutes = 60, boilDurationMinutes = 60),
        ingredients = listOf(
            RecipeIngredient(
                id = "malt", kind = IngredientKind.MALT, name = "Pale", stage = IngredientStage.MASH,
                amount = 5.0, unit = AmountUnit.KILOGRAMS,
                extractDryBasisPercent = 80.0, moisturePercent = 4.0, colorEbc = 6.0,
                propertiesSource = "Certificat de lot de test",
            ),
            RecipeIngredient(
                id = "bittering", kind = IngredientKind.HOP, name = "Amérisant", stage = IngredientStage.BOIL,
                amount = 20.0, timingMinutes = 60, alphaAcidPercent = 12.0,
                propertiesSource = "Étiquette de test",
            ),
            RecipeIngredient(
                id = "dry", kind = IngredientKind.HOP, name = "Aromatique", stage = IngredientStage.DRY_HOP,
                amount = 30.0,
            ),
            RecipeIngredient(
                id = "yeast", kind = IngredientKind.YEAST, name = "Levure de test",
                stage = IngredientStage.FERMENTATION, catalogId = "yeast.test",
            ),
        ),
    )
}

class RecipeEstimatorTest {
    private val catalog = EstimateFixtures.catalog
    private val recipe = EstimateFixtures.recipe
    private val equipment = EstimateFixtures.equipment

    private fun estimate(
        recipe: Recipe = this.recipe,
        equipment: EquipmentProfile? = this.equipment,
        settings: RecipeBrewSettings = RecipeBrewSettings(recipe.id),
    ) = RecipeEstimator().estimate(recipe, catalog, equipment, settings)

    private fun <T> Estimate<T>.value(): T {
        val result = (this as? Estimate.Result<T>)?.result
        assertTrue("expected a computed estimate, got $this", result is CalculationResult.Computed)
        return (result as CalculationResult.Computed<T>).value
    }

    private fun Estimate<*>.missingKeys(): List<String> {
        val result = (this as? Estimate.Result<*>)?.result
        assertTrue("expected a non-calculable estimate, got $this", result is CalculationResult.NonCalculable)
        return (result as CalculationResult.NonCalculable).missing.map { it.key }
    }

    @Test
    fun aCompleteRecipeGivesEveryEstimate() {
        val estimates = estimate()
        // 5 kg x 0.80 x 0.96 x 383.9 x 0.70 / 20 L = 51.6 points.
        assertEquals(51.6, estimates.originalGravity.value().originalGravity.points, 0.1)
        // 21 L of cooled wort, 0.1 L of it soaked up by the 20 g of boil hops.
        assertEquals(21.1, estimates.volumes.value().cooledPostBoil.liters, 1e-9)
        assertEquals(1.0103, estimates.finalGravity.value().low.specificGravity, 0.0001)
        assertTrue(checkNotNull(estimates.alcohol.value().min) > 4.5)
        assertEquals(listOf("Aromatique"), estimates.bitterness.value().notCounted)
        assertTrue(estimates.bitterness.value().total > 0)
        assertTrue(estimates.color.value().color.srm > 0)
        assertEquals(10.0, checkNotNull(estimates.yeast.value().grams.min), 1e-9)
    }

    @Test
    fun thePitchRateUsesTheLabelledCellsAndTheEstimatedGravity() {
        val labelled = recipe.copy(
            ingredients = recipe.ingredients.map {
                if (it.id == "yeast") {
                    it.copy(packageCount = 2, cellsPerPackageBillions = 100.0, propertiesSource = "Étiquette du paquet")
                } else {
                    it
                }
            },
        )
        val estimates = estimate(labelled)
        val plato = estimates.originalGravity.value().originalGravity.plato

        // 200 billion cells = 200 000 million, in 20 000 mL.
        assertEquals(200_000 / (20_000 * plato), estimates.yeastPitchRate.value(), 1e-9)
    }

    @Test
    fun thePitchRateNamesTheMissingYeastValues() {
        assertEquals(
            listOf("yeast.packageCount", "yeast.cellsPerPackage"),
            estimate().yeastPitchRate.missingKeys(),
        )
        assertEquals(listOf("yeast.single"), estimate(recipe.copy(ingredients = emptyList())).yeastPitchRate.missingKeys())
    }

    @Test
    fun theBoilGravityAveragesStartAndEndOfTheBoil() {
        val estimates = estimate()
        val volumes = estimates.volumes.value()
        val og = estimates.originalGravity.value().originalGravity.points
        val expected = (og * volumes.hotPostBoil.liters / volumes.preBoil.liters + og) / 2
        assertEquals(expected, checkNotNull(estimates.boilGravity).points, 1e-9)
    }

    @Test
    fun withoutEquipmentDependentEstimatesNameTheUpstreamInputs() {
        val estimates = estimate(equipment = null)
        assertEquals(listOf("gravity.efficiency"), estimates.originalGravity.missingKeys())
        assertEquals(listOf("gravity.efficiency"), estimates.finalGravity.missingKeys())
        assertTrue("volumes.evaporation" in estimates.volumes.missingKeys())
        assertTrue("volumes.evaporation" in estimates.bitterness.missingKeys())
        assertTrue("gravity.efficiency" in estimates.bitterness.missingKeys())
        // Colour needs no equipment.
        assertTrue(estimates.color.value().color.srm > 0)
    }

    @Test
    fun valuesWithoutASourceAreNotUsed() {
        val unsourced = recipe.copy(
            ingredients = recipe.ingredients.map { it.copy(propertiesSource = null) },
        )
        val estimates = estimate(unsourced)
        assertEquals(
            listOf("gravity.extract.malt.source", "gravity.moisture.malt.source"),
            estimates.originalGravity.missingKeys(),
        )
        assertEquals(listOf("color.colour.malt.source"), estimates.color.missingKeys())
        assertTrue("ibu.alpha.bittering.source" in estimates.bitterness.missingKeys())
    }

    @Test
    fun hullsSoakUpWaterButGiveNoExtract() {
        val hulls = catalog.copy(
            malts = listOf(
                dev.thotaupiqueur.brewos.domain.catalog.MaltEntry(
                    "malt.hulls", "Balles", dev.thotaupiqueur.brewos.domain.catalog.MaltCategory.HULLS,
                    listOf("src.test"),
                ),
            ),
        )
        val withHulls = recipe.copy(
            ingredients = recipe.ingredients + RecipeIngredient(
                id = "hulls", kind = IngredientKind.MALT, name = "Balles", stage = IngredientStage.MASH,
                catalogId = "malt.hulls", amount = 1.0, unit = AmountUnit.KILOGRAMS,
            ),
        )
        val base = estimate()
        val estimates = RecipeEstimator().estimate(withHulls, hulls, equipment, RecipeBrewSettings(recipe.id))
        assertEquals(
            base.originalGravity.value().originalGravity,
            estimates.originalGravity.value().originalGravity,
        )
        assertEquals(base.volumes.value().totalWater.liters + 1.0, estimates.volumes.value().totalWater.liters, 1e-9)
    }

    @Test
    fun anInvalidValueIsReportedWithoutHidingTheOtherEstimates() {
        val broken = recipe.copy(
            ingredients = recipe.ingredients.map { if (it.id == "bittering") it.copy(amount = -1.0) else it },
        )
        val estimates = estimate(broken)
        assertTrue(estimates.bitterness is Estimate.Invalid)
        assertTrue(estimates.color.value().color.srm > 0)
    }

    @Test
    fun twoYeastsAreNotGuessedBetween() {
        val two = recipe.copy(
            ingredients = recipe.ingredients + recipe.ingredients.last().copy(id = "yeast-2"),
        )
        assertEquals(listOf("yeast.single"), estimate(two).finalGravity.missingKeys())
    }

    @Test
    fun anAttenuationTypedOnTheLineReplacesTheCatalogueRange() {
        val typed = recipe.copy(
            ingredients = recipe.ingredients.map {
                if (it.id == "yeast") it.copy(attenuationPercent = 80.0, propertiesSource = "Essai") else it
            },
        )
        val range = estimate(typed).finalGravity.value()
        assertEquals(range.low, range.high)
    }

    @Test
    fun capacityIsCheckedOnlyWhenKnown() {
        assertTrue(estimate().warnings.isEmpty())
        val small = equipment.copy(
            values = equipment.values +
                (EquipmentField.KETTLE_USABLE_VOLUME_LITERS to
                    SourcedValue(20.0, DataSource("Test", Reliability.USER_ENTERED))),
        )
        assertTrue(estimate(equipment = small).warnings.any { it.code == "equipment.kettle.capacity" })
    }

    @Test
    fun carbonationUsesTheRecipeSettings() {
        assertEquals(
            listOf("carbonation.temperature", "carbonation.targetVolumes"),
            estimate().forcedCarbonation.missingKeys(),
        )
        val settings = RecipeBrewSettings(recipe.id, targetCo2Volumes = 2.4, carbonationTemperatureC = 4.0)
        assertEquals(0.75, estimate(settings = settings).forcedCarbonation.value().bars, 0.01)
    }

    @Test
    fun builtInRecipeStaysNonCalculableAndNamesWhatIsMissing() {
        val yuzu = BuiltInRecipes.yuzuHaze(EstimateFixtures.now)
        val keys = RecipeEstimator()
            .estimate(yuzu, Catalog.EMPTY, equipment, RecipeBrewSettings(yuzu.id))
            .originalGravity.missingKeys()
        assertTrue(keys.any { it.startsWith("gravity.extract.") })
        assertTrue(keys.any { it.startsWith("gravity.moisture.") })
    }

    // Scaling

    @Test
    fun scalingMakesAnIndependentCopy() {
        var next = 0
        val result = RecipeScaling.compute(recipe, catalog, newFermenterLiters = 30.0)
        val computed = (result as CalculationResult.Computed).value
        val scaled = RecipeScaling.apply(recipe, computed, 30.0, EstimateFixtures.now) { "new-${next++}" }
        assertEquals("Recette de test (30 L)", scaled.name)
        assertEquals(30.0, checkNotNull(scaled.fermenterVolumeLiters), 1e-9)
        assertEquals(27.0, checkNotNull(scaled.packagedVolumeLiters), 1e-9)
        assertEquals(7.5, checkNotNull(scaled.ingredients.first().amount), 1e-9)
        assertNull(scaled.ingredients.last().amount)
        assertTrue(scaled.id != recipe.id)
        assertTrue(scaled.ingredients.map { it.id }.intersect(recipe.ingredients.map { it.id }.toSet()).isEmpty())
    }

    @Test
    fun scalingNeedsTheCurrentVolume() {
        val result = RecipeScaling.compute(recipe.copy(fermenterVolumeLiters = null), catalog, 30.0)
        assertEquals(
            listOf("scaling.fromVolume"),
            (result as CalculationResult.NonCalculable).missing.map { it.key },
        )
    }
}
