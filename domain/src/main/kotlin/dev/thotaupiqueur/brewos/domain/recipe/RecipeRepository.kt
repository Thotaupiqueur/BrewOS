package dev.thotaupiqueur.brewos.domain.recipe

/** Stored recipes. Every function may throw: a read never replaces unreadable data with defaults. */
interface RecipeRepository {
    /** Most recently modified first. */
    suspend fun recipes(): List<Recipe>

    /** Inserts or replaces the recipe and all its ingredient lines. */
    suspend fun save(recipe: Recipe)

    suspend fun delete(id: String)

    /**
     * Inserts [recipe] the first time [seedKey] is seen, without overwriting an existing recipe with
     * the same identifier. Later calls do nothing, so a deleted built-in recipe does not come back.
     * The insertion and the memory of the key succeed or fail together.
     */
    suspend fun seedOnce(seedKey: String, recipe: Recipe)
}
