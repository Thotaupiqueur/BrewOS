package dev.thotaupiqueur.brewos.recipes

import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeRepository
import java.io.IOException
import kotlinx.coroutines.delay

class FakeRecipeRepository : RecipeRepository {
    val stored = mutableMapOf<String, Recipe>()
    val seeds = mutableSetOf<String>()
    var failOnLoad = false
    var failOnSave = false
    var failOnSeed = false
    var saveDelayMillis = 0L

    override suspend fun recipes(): List<Recipe> {
        if (failOnLoad) throw IOException("lecture impossible")
        return stored.values.sortedByDescending { it.updatedAt }
    }

    override suspend fun save(recipe: Recipe) {
        delay(saveDelayMillis)
        if (failOnSave) throw IOException("écriture impossible")
        stored[recipe.id] = recipe
    }

    override suspend fun delete(id: String) {
        if (failOnSave) throw IOException("écriture impossible")
        stored.remove(id)
    }

    override suspend fun seedOnce(seedKey: String, recipe: Recipe) {
        if (failOnSeed) throw IOException("écriture impossible")
        if (seeds.add(seedKey)) stored.putIfAbsent(recipe.id, recipe)
    }
}
