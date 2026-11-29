package dev.thotaupiqueur.brewos.share

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.recipes.RecipeFilter
import dev.thotaupiqueur.brewos.ui.recipes.RecipeSort
import dev.thotaupiqueur.brewos.ui.recipes.recipeAnalysis
import dev.thotaupiqueur.brewos.ui.recipes.recipeDetail
import dev.thotaupiqueur.brewos.ui.recipes.recipeRows
import dev.thotaupiqueur.brewos.ui.recipes.recipeVitals

/**
 * True when the screens that show a recipe (list, sheet, key values, analysis) can format its
 * values. A file from outside can hold values, such as a huge mass, that would make them crash
 * every time once stored.
 */
fun canDisplay(
    recipes: List<Recipe>,
    catalog: Catalog?,
    brewing: BrewingData?,
    formatter: QuantityFormatter,
): Boolean = try {
    recipeRows(recipes, RecipeFilter.ALL, RecipeSort.NAME, formatter)
    recipes.forEach { recipe ->
        recipeDetail(recipe, catalog, formatter)
        recipeVitals(recipe, catalog, brewing, formatter)
        if (catalog != null) recipeAnalysis(recipe, catalog, formatter)
    }
    true
} catch (error: RuntimeException) {
    false
}
