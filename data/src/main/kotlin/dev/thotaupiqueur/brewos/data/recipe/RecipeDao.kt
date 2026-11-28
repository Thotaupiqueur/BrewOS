package dev.thotaupiqueur.brewos.data.recipe

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert

@Dao
internal interface RecipeDao {
    @Transaction
    @Query("SELECT * FROM recipe ORDER BY updated_at_epoch_millis DESC, id")
    suspend fun all(): List<RecipeWithIngredients>

    @Query("SELECT EXISTS(SELECT 1 FROM recipe WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    @Upsert
    suspend fun upsertRecipe(recipe: RecipeEntity)

    @Query("DELETE FROM recipe_ingredient WHERE recipe_id = :recipeId")
    suspend fun deleteIngredients(recipeId: String)

    /** A line identifier already used by another recipe aborts the whole transaction. */
    @Insert
    suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>)

    /** The ingredient lines are deleted by the foreign key. */
    @Query("DELETE FROM recipe WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM applied_seed WHERE seed_key = :seedKey)")
    suspend fun isSeedApplied(seedKey: String): Boolean

    @Insert
    suspend fun markSeedApplied(seed: AppliedSeedEntity)

    @Transaction
    suspend fun save(recipe: RecipeEntity, ingredients: List<RecipeIngredientEntity>) {
        upsertRecipe(recipe)
        deleteIngredients(recipe.id)
        insertIngredients(ingredients)
    }

    @Transaction
    suspend fun seedOnce(seedKey: String, recipe: RecipeEntity, ingredients: List<RecipeIngredientEntity>) {
        if (isSeedApplied(seedKey)) return
        if (!exists(recipe.id)) save(recipe, ingredients)
        markSeedApplied(AppliedSeedEntity(seedKey))
    }
}
