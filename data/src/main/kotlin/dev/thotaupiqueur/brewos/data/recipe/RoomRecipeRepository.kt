package dev.thotaupiqueur.brewos.data.recipe

import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeRepository

internal class RoomRecipeRepository(private val dao: RecipeDao) : RecipeRepository {

    override suspend fun recipes(): List<Recipe> = dao.all().map { it.toDomain() }

    override suspend fun save(recipe: Recipe) = dao.save(recipe.toEntity(), recipe.toIngredientEntities())

    override suspend fun delete(id: String) = dao.delete(id)

    override suspend fun seedOnce(seedKey: String, recipe: Recipe) =
        dao.seedOnce(seedKey, recipe.toEntity(), recipe.toIngredientEntities())
}
