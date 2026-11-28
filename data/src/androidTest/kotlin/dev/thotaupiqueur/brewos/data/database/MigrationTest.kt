package dev.thotaupiqueur.brewos.data.database

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A database written by version 1 (profile only) must keep its profile and accept recipes. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val file = instrumentation.targetContext.getDatabasePath(DATABASE)
        .also { instrumentation.targetContext.deleteDatabase(DATABASE) }

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        file = file,
        driver = AndroidSQLiteDriver(),
        databaseClass = BrewOsDatabase::class,
    )

    @Test
    fun fromVersion1TheProfileIsKeptAndRecipesWork(): Unit = runBlocking {
        file.parentFile?.mkdirs()
        helper.createDatabase(1).use { connection ->
            connection.execSQL(
                "INSERT INTO user_profile (id, display_name, created_at_epoch_millis, avatar_jpeg, " +
                    "volume_unit, mass_unit, temperature_unit, gravity_unit, color_unit, pressure_unit, " +
                    "appearance) VALUES " +
                    "(1, 'Ancien profil', 1000, NULL, 'LITERS', 'METRIC', 'FAHRENHEIT', " +
                    "'SPECIFIC_GRAVITY', 'EBC', 'BAR', 'DARK')",
            )
        }

        helper.runMigrationsAndValidate(2).close()

        BrewOsStorage(instrumentation.targetContext, DATABASE).use { storage ->
            val profile = storage.userProfiles.loadOrCreate()
            assertEquals("Ancien profil", profile.displayName)
            assertEquals(TemperatureUnit.FAHRENHEIT, profile.units.temperature)
            assertEquals(emptyList<Any>(), storage.recipes.recipes())
            val yuzu = BuiltInRecipes.yuzuHaze(Instant.ofEpochMilli(5_000))
            storage.recipes.seedOnce(BuiltInRecipes.YUZU_HAZE_SEED_KEY, yuzu)
            assertEquals(listOf(yuzu), storage.recipes.recipes())
        }
    }

    @Test
    fun fromVersion2ARecipeIsKeptWithoutInventedLotValues(): Unit = runBlocking {
        file.parentFile?.mkdirs()
        helper.createDatabase(2).use { connection ->
            connection.execSQL(
                "INSERT INTO recipe (id, name, summary, style_label, notes, is_favorite, is_built_in, " +
                    "created_at_epoch_millis, updated_at_epoch_millis) VALUES " +
                    "('r', 'Ancienne recette', '', '', '', 0, 0, 1000, 1000)",
            )
            connection.execSQL(
                "INSERT INTO recipe_ingredient (id, recipe_id, position, kind, name, amount, unit, stage) " +
                    "VALUES ('line', 'r', 0, 'MALT', 'Pale', 5.0, 'KILOGRAMS', 'MASH')",
            )
        }

        helper.runMigrationsAndValidate(3).close()

        BrewOsStorage(instrumentation.targetContext, DATABASE).use { storage ->
            val line = storage.recipes.recipes().single().ingredients.single()
            assertEquals(5.0, line.amount)
            assertEquals(null, line.extractDryBasisPercent)
            assertEquals(null, line.moisturePercent)
            assertEquals(null, line.propertiesSource)
            assertEquals(BrewingData(), storage.brewing.load())
        }
    }

    @Test
    fun fromVersion3AnExistingProfileIsNotAskedToSetUpAgain(): Unit = runBlocking {
        file.parentFile?.mkdirs()
        helper.createDatabase(3).use { connection ->
            connection.execSQL(
                "INSERT INTO user_profile (id, display_name, created_at_epoch_millis, avatar_jpeg, " +
                    "volume_unit, mass_unit, temperature_unit, gravity_unit, color_unit, pressure_unit, " +
                    "appearance) VALUES " +
                    "(1, 'Ancien profil', 1000, NULL, 'LITERS', 'METRIC', 'CELSIUS', " +
                    "'SPECIFIC_GRAVITY', 'EBC', 'BAR', 'SYSTEM')",
            )
        }

        helper.runMigrationsAndValidate(4).close()

        BrewOsStorage(instrumentation.targetContext, DATABASE).use { storage ->
            val profile = storage.userProfiles.loadOrCreate()
            assertEquals("Ancien profil", profile.displayName)
            assertEquals("", profile.breweryName)
            assertEquals(false, profile.setupPending)
        }
    }

    @Test
    fun fromVersion4AYeastLineIsKeptWithoutInventedPitchingDetails(): Unit = runBlocking {
        file.parentFile?.mkdirs()
        helper.createDatabase(4).use { connection ->
            connection.execSQL(
                "INSERT INTO recipe (id, name, summary, style_label, notes, is_favorite, is_built_in, " +
                    "created_at_epoch_millis, updated_at_epoch_millis) VALUES " +
                    "('r', 'Ancienne recette', '', '', '', 0, 0, 1000, 1000)",
            )
            connection.execSQL(
                "INSERT INTO recipe_ingredient (id, recipe_id, position, kind, name, amount, unit, stage, " +
                    "attenuation_percent, properties_source) " +
                    "VALUES ('line', 'r', 0, 'YEAST', 'Levure', 11.5, 'GRAMS', 'FERMENTATION', 80.0, 'Fiche')",
            )
        }

        helper.runMigrationsAndValidate(5).close()

        BrewOsStorage(instrumentation.targetContext, DATABASE).use { storage ->
            val line = storage.recipes.recipes().single().ingredients.single()
            assertEquals(80.0, line.attenuationPercent)
            assertEquals("Fiche", line.propertiesSource)
            assertEquals(null, line.yeastForm)
            assertEquals(null, line.packageCount)
            assertEquals(null, line.cellsPerPackageBillions)
            assertEquals(null, line.manufacturedOn)
            assertEquals(null, line.starterVolumeLiters)
            assertEquals(null, line.starterGravity)
        }
    }

    private companion object {
        const val DATABASE = "migration-test.db"
    }
}
