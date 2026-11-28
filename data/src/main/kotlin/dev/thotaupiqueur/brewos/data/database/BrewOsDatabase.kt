package dev.thotaupiqueur.brewos.data.database

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase
import dev.thotaupiqueur.brewos.data.profile.UserProfileDao
import dev.thotaupiqueur.brewos.data.profile.UserProfileEntity
import dev.thotaupiqueur.brewos.data.recipe.AppliedSeedEntity
import dev.thotaupiqueur.brewos.data.recipe.RecipeDao
import dev.thotaupiqueur.brewos.data.recipe.RecipeEntity
import dev.thotaupiqueur.brewos.data.recipe.RecipeIngredientEntity

/**
 * Version 2 of the Android schema: version 1 (profile) plus the recipes. A released schema is never
 * edited: a change means a new version, a migration and its test. Destructive migration must never
 * be enabled.
 */
@Database(
    entities = [
        UserProfileEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        AppliedSeedEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
internal abstract class BrewOsDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao

    abstract fun recipeDao(): RecipeDao

    companion object {
        const val NAME = "brewos.db"
    }
}
