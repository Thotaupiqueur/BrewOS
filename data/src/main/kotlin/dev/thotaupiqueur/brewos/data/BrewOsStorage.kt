package dev.thotaupiqueur.brewos.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import dev.thotaupiqueur.brewos.data.backup.RoomBackupRepository
import dev.thotaupiqueur.brewos.data.backup.RoomExchangeRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.data.brew.RoomBrewRepository
import dev.thotaupiqueur.brewos.data.database.BrewOsDatabase
import dev.thotaupiqueur.brewos.data.profile.RoomUserProfileRepository
import dev.thotaupiqueur.brewos.data.recipe.RoomRecipeRepository
import dev.thotaupiqueur.brewos.domain.backup.BackupRepository
import dev.thotaupiqueur.brewos.domain.brew.BrewRepository
import dev.thotaupiqueur.brewos.domain.profile.UserProfileRepository
import dev.thotaupiqueur.brewos.domain.recipe.RecipeRepository
import java.io.Closeable

/**
 * Entry point to the on-device storage; Room stays an internal detail of this module.
 * Keep a single instance per database file. Opening is lazy: it happens on the first query.
 */
class BrewOsStorage(context: Context, databaseName: String = BrewOsDatabase.NAME) : Closeable {
    private val database = Room
        .databaseBuilder(context.applicationContext, BrewOsDatabase::class.java, databaseName)
        .setDriver(AndroidSQLiteDriver())
        .build()

    val userProfiles: UserProfileRepository = RoomUserProfileRepository(database.userProfileDao())

    val recipes: RecipeRepository = RoomRecipeRepository(database.recipeDao())

    val brewing: BrewRepository = RoomBrewRepository(database.brewDocumentDao())

    val backups: BackupRepository = RoomBackupRepository(database.backupDao())

    val exchanges: ExchangeRepository = RoomExchangeRepository(database.backupDao())

    override fun close() = database.close()
}
