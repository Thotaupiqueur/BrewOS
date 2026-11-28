package dev.thotaupiqueur.brewos.domain.recipe

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Expected values are those of the recipe supplied by the user (docs/CONTEXTE_PROJET.md, 2.3). */
class BuiltInRecipesTest {
    private val now = Instant.ofEpochSecond(1_800_000_000)
    private val recipe = BuiltInRecipes.yuzuHaze(now)

    @Test
    fun identityAndVolumes() {
        assertEquals(BuiltInRecipes.YUZU_HAZE_ID, recipe.id)
        assertEquals("Yuzu Haze", recipe.name)
        assertEquals("Hazy Pale Ale", recipe.styleLabel)
        assertTrue(recipe.isBuiltIn)
        assertEquals(18.0, recipe.packagedVolumeLiters!!, 0.0)
        assertEquals(20.0, recipe.fermenterVolumeLiters!!, 0.0)
        assertNull(recipe.referenceStyleId)
        assertNull(recipe.difficulty)
        assertNull(recipe.plannedDurationHours)
        assertEquals(now, recipe.createdAt)
        assertEquals(now, recipe.updatedAt)
    }

    @Test
    fun grainBillMatchesTheReferenceRecipe() {
        val grams = recipe.ingredientsOf(IngredientKind.MALT).map { checkNotNull(it.mass).grams }

        assertEquals(5, grams.size)
        listOf(3690.0, 432.0, 768.0, 600.0, 180.0).zip(grams).forEach { (expected, actual) ->
            assertEquals(expected, actual, 1e-9)
        }
    }

    @Test
    fun hopSchedule() {
        val hops = recipe.ingredientsOf(IngredientKind.HOP)
        assertEquals(5, hops.size)

        val magnum = hops.first()
        assertEquals("Magnum", magnum.name)
        assertEquals(10.8, magnum.amount!!, 0.0)
        assertEquals(IngredientStage.BOIL, magnum.stage)
        assertEquals(60, magnum.timingMinutes)

        val whirlpool = hops.filter { it.stage == IngredientStage.WHIRLPOOL }
        assertEquals(listOf("Citra" to 21.0, "Mosaic" to 15.0), whirlpool.map { it.name to it.amount })
        assertTrue(whirlpool.all { it.temperatureC == 78.0 && it.timingMinutes == 20 })

        val dryHop = hops.filter { it.stage == IngredientStage.DRY_HOP }
        assertEquals(listOf("Citra" to 21.0, "Mosaic" to 15.0), dryHop.map { it.name to it.amount })
        assertTrue(dryHop.all { it.durationDays == null })
    }

    @Test
    fun processAndTargets() {
        assertEquals(
            ProcessParameters(
                mashTemperatureC = 66.5,
                mashOutTemperatureC = 78.0,
                boilDurationMinutes = 60,
                fermentationTemperatureMinC = 18.0,
                fermentationTemperatureMaxC = 19.0,
            ),
            recipe.process,
        )
        assertEquals(RecipeTargets(1.055, 1.011, 1.013), recipe.targets)
    }

    @Test
    fun nothingIsInventedForUndefinedValues() {
        assertNull(recipe.ingredientsOf(IngredientKind.YEAST).single().amount)
        assertNull(recipe.ingredientsOf(IngredientKind.ADDITIVE).single().amount)
        assertTrue(recipe.ingredientsOf(IngredientKind.HOP).all { it.alphaAcidPercent == null })
        assertNull(recipe.process.mashDurationMinutes)
    }

    @Test
    fun lineIdentifiersAreStableAndUnique() {
        val ids = recipe.ingredients.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(ids, BuiltInRecipes.yuzuHaze(now).ingredients.map { it.id })
    }

    @Test
    fun aDuplicateIsAnIndependentOrdinaryRecipe() {
        var counter = 0
        val later = now.plusSeconds(60)
        val copy = recipe.copy(isFavorite = true).duplicated(later) { "new-${counter++}" }

        assertNotEquals(recipe.id, copy.id)
        assertEquals("Yuzu Haze (copie)", copy.name)
        assertFalse(copy.isBuiltIn)
        assertFalse(copy.isFavorite)
        assertEquals(later, copy.createdAt)
        assertEquals(later, copy.updatedAt)
        val originalIds = recipe.ingredients.map { it.id }.toSet()
        assertTrue(copy.ingredients.none { it.id in originalIds })
        assertEquals(copy.ingredients.size, copy.ingredients.map { it.id }.toSet().size)
        assertEquals(recipe.ingredients, copy.ingredients.zip(recipe.ingredients) { c, o -> c.copy(id = o.id) })
    }

    @Test
    fun massAndVolumeFollowTheUnitAndStayNullWithoutAmount() {
        val line = RecipeIngredient("l", IngredientKind.ADDITIVE, "Jus", IngredientStage.PACKAGING)

        assertNull(line.mass)
        assertNull(line.volume)
        assertEquals(250.0, line.copy(amount = 250.0, unit = AmountUnit.MILLILITERS).volume!!.milliliters, 1e-9)
        assertNull(line.copy(amount = 250.0, unit = AmountUnit.MILLILITERS).mass)
        assertEquals(2.0, line.copy(amount = 2.0, unit = AmountUnit.KILOGRAMS).mass!!.kilograms, 1e-9)
        assertNull(line.copy(amount = 2.0, unit = AmountUnit.KILOGRAMS).volume)
    }
}
