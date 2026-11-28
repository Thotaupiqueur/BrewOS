package dev.thotaupiqueur.brewos.data.database

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase
import dev.thotaupiqueur.brewos.data.backup.BackupDao
import dev.thotaupiqueur.brewos.data.brew.BrewDocumentDao
import dev.thotaupiqueur.brewos.data.brew.BrewDocumentEntity
import dev.thotaupiqueur.brewos.data.profile.UserProfileDao
import dev.thotaupiqueur.brewos.data.profile.UserProfileEntity
import dev.thotaupiqueur.brewos.data.recipe.AppliedSeedEntity
import dev.thotaupiqueur.brewos.data.recipe.RecipeDao
import dev.thotaupiqueur.brewos.data.recipe.RecipeEntity
import dev.thotaupiqueur.brewos.data.recipe.RecipeIngredientEntity

/**
 * Version 4 of the Android schema: version 1 (profile), version 2 (recipes), version 3 (lot values of
 * ingredient lines and brewing documents), then the brewery name and the first launch setup state of
 * the profile. A released schema is never edited: a change means a new version, a migration and its test. Destructive migration must never
 * be enabled.
 */
@Database(
    entities = [
        UserProfileEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        AppliedSeedEntity::class,
        BrewDocumentEntity::class,
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
internal abstract class BrewOsDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao

    abstract fun recipeDao(): RecipeDao

    abstract fun brewDocumentDao(): BrewDocumentDao

    abstract fun backupDao(): BackupDao

    companion object {
        const val NAME = "brewos.db"
    }
}
