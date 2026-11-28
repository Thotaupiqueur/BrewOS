package dev.thotaupiqueur.brewos.data.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import dev.thotaupiqueur.brewos.data.profile.UserProfileDao
import dev.thotaupiqueur.brewos.data.profile.UserProfileEntity

/**
 * Version 1 of the Android schema. A released schema is never edited: a change means a new version,
 * a migration and its test. Destructive migration must never be enabled.
 */
@Database(entities = [UserProfileEntity::class], version = 1, exportSchema = true)
internal abstract class BrewOsDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        const val NAME = "brewos.db"
    }
}
