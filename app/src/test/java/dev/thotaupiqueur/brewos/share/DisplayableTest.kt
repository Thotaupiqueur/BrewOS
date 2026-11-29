package dev.thotaupiqueur.brewos.share

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.ui.TestCatalog
import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayableTest {
    private val now = Instant.ofEpochSecond(1_800_000_000)

    private fun check(recipe: Recipe) =
        canDisplay(listOf(recipe), TestCatalog.catalog, brewing = null, QuantityFormatter())

    @Test
    fun anOrdinaryRecipeCanBeShown() {
        assertTrue(check(BuiltInRecipes.yuzuHaze(now)))
        assertTrue(check(Recipe("r", "Vide", now)))
    }

    /** A finite value in a file can overflow once converted: the formatter then refuses it. */
    @Test
    fun aValueThatOverflowsCannotBeShown() {
        val huge = RecipeIngredient(
            "l", IngredientKind.MALT, "Malt", IngredientStage.MASH,
            amount = Double.MAX_VALUE, unit = AmountUnit.KILOGRAMS,
        )

        assertFalse(check(Recipe("r", "Démesurée", now, ingredients = listOf(huge))))
    }
}
