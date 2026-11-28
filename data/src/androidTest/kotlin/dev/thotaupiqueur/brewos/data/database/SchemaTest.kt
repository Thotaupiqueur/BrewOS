package dev.thotaupiqueur.brewos.data.database

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Checks that the exported schema 1 is the one the current code opens. Base of future migration tests. */
@RunWith(AndroidJUnit4::class)
class SchemaTest {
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
    fun aDatabaseCreatedFromTheExportedSchemaOpensWithTheCurrentCode(): Unit = runBlocking {
        file.parentFile?.mkdirs()
        helper.createDatabase(1).close()

        BrewOsStorage(instrumentation.targetContext, DATABASE).use { storage ->
            val migrated = storage.userProfiles.loadOrCreate()
            assertEquals(UserProfile.DEFAULT_NAME, migrated.displayName)
        }
    }

    private companion object {
        const val DATABASE = "schema-test.db"
    }
}
