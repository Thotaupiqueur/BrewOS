package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimator
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.RecipeTargets
import dev.thotaupiqueur.brewos.ui.TestCatalog
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeVitalsTest {
    private val catalog = TestCatalog.catalog
    private val formatter = QuantityFormatter()
    private val nb = " "
    private val now = Instant.ofEpochSecond(1_800_000_000)
    private val yuzu = BuiltInRecipes.yuzuHaze(now)

    private fun malt(source: String?) = RecipeIngredient(
        id = "m",
        kind = IngredientKind.MALT,
        name = "Malt pâle",
        stage = IngredientStage.MASH,
        amount = 4.0,
        unit = AmountUnit.KILOGRAMS,
        colorEbc = 10.0,
        propertiesSource = source,
    )

    private fun pale(source: String?) =
        Recipe("p", "Pale", now, fermenterVolumeLiters = 20.0, ingredients = listOf(malt(source)))

    /** The Yuzu Haze has no sourced lot values: only its target gravities give an alcohol, marked as targeted. */
    @Test
    fun withoutSourcedValuesTheAlcoholComesFromTheTargetsAndNothingElseIsShown() {
        val vitals = recipeVitals(yuzu, catalog, BrewingData(), formatter)

        assertEquals(Vital("5,5 à 5,8$nb%", VitalBasis.TARGET), vitals.alcohol)
        assertNull(vitals.bitterness)
        assertNull("No colour is made up for the glass.", vitals.color)
        assertNull(vitals.colorText)
        assertEquals("18${nb}L", vitals.volume)
    }

    @Test
    fun theColourIsTheEstimateOfTheCalculationsScreen() {
        val recipe = pale("Certificat du lot")
        val vitals = recipeVitals(recipe, catalog, BrewingData(), formatter)

        val expected = RecipeEstimator(formatter)
            .estimate(recipe, catalog, null, RecipeBrewSettings(recipe.id))
            .color.valueOrNull?.color
        assertNotNull(expected)
        assertEquals(expected, vitals.color)
        assertEquals(formatter.color(checkNotNull(expected)), vitals.colorText)
    }

    /** A colour typed without its source counts as missing (A-028): the glass stays empty. */
    @Test
    fun anUnsourcedColourIsNotUsed() {
        assertNull(recipeVitals(pale(null), catalog, BrewingData(), formatter).color)
    }

    @Test
    fun withoutTheCatalogueOnlyTheTargetsAndTheVolumeRemain() {
        val vitals = recipeVitals(yuzu, catalog = null, brewing = null, formatter = formatter)

        assertEquals(VitalBasis.TARGET, vitals.alcohol?.basis)
        assertNull(vitals.color)
        assertNull(vitals.bitterness)
        assertEquals("18${nb}L", vitals.volume)
    }

    @Test
    fun incompleteOrImpossibleTargetsGiveNoAlcohol() {
        assertNull(targetAlcohol(RecipeTargets(originalGravity = 1.050), formatter))
        assertNull(targetAlcohol(RecipeTargets(finalGravityMin = 1.010), formatter))
        // A final gravity above the original one is refused by the calculator, not shown.
        assertNull(targetAlcohol(RecipeTargets(1.040, 1.050, 1.050), formatter))
    }

    @Test
    fun aSingleTargetBoundGivesASingleValue() {
        val range = checkNotNull(targetAlcohol(RecipeTargets(1.050, finalGravityMax = 1.010), formatter))
        assertEquals(range.min, range.max)
        assertEquals(5.25, checkNotNull(range.min), 1e-9)
    }
}
