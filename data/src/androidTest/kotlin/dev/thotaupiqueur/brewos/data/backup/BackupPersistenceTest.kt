package dev.thotaupiqueur.brewos.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeMerger
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.exchange.ExistingIds
import dev.thotaupiqueur.brewos.domain.exchange.ExportRequest
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Backup of one database restored into an empty one, on the device's SQLite. */
@RunWith(AndroidJUnit4::class)
class BackupPersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val now = Instant.ofEpochMilli(5_000)

    @Before
    @After
    fun deleteDatabases() {
        context.deleteDatabase(FIRST)
        context.deleteDatabase(SECOND)
    }

    private suspend fun BrewOsStorage.fill(): BrewOsStorage {
        userProfiles.save(userProfiles.loadOrCreate().copy(displayName = "Sauvegarde"))
        recipes.seedOnce(BuiltInRecipes.YUZU_HAZE_SEED_KEY, BuiltInRecipes.yuzuHaze(now))
        brewing.saveEquipment(EquipmentProfile("equipment", "Cuve", updatedAt = now))
        return this
    }

    @Test
    fun exportThenRestoreIntoAnEmptyInstallationGivesTheSameData(): Unit = runBlocking {
        val text = BrewOsStorage(context, FIRST).use { it.fill().backups.export(now) }

        BrewOsStorage(context, SECOND).use { storage ->
            storage.userProfiles.loadOrCreate()
            storage.backups.restore(storage.backups.read(text))
            assertEquals(text, storage.backups.export(now))
        }
        // Closed and reopened: the data is on disk.
        BrewOsStorage(context, SECOND).use { storage ->
            assertEquals("Sauvegarde", storage.userProfiles.loadOrCreate().displayName)
            assertEquals("Cuve", storage.brewing.load().equipment.single().name)
            // The built-in recipe stays marked as inserted.
            storage.recipes.delete(BuiltInRecipes.YUZU_HAZE_ID)
            storage.recipes.seedOnce(BuiltInRecipes.YUZU_HAZE_SEED_KEY, BuiltInRecipes.yuzuHaze(now))
            assertEquals(emptyList<Any>(), storage.recipes.recipes())
        }
    }

    @Test
    fun aRestoreThatFailsChangesNothing(): Unit = runBlocking {
        BrewOsStorage(context, FIRST).use { storage ->
            storage.fill()
            val before = storage.backups.export(now)
            val data = storage.backups.read(before)
            // The same recipe twice breaks the primary key in the middle of the transaction.
            val broken = data.copy(recipes = data.recipes + data.recipes)

            assertThrows(Exception::class.java) { runBlocking { storage.backups.restore(broken) } }

            assertEquals(before, storage.backups.export(now))
        }
    }

    @Test
    fun importingTheSameRecipesTwiceAddsCopiesAndKeepsTheOriginals(): Unit = runBlocking {
        BrewOsStorage(context, FIRST).use { storage ->
            storage.fill()
            val text = storage.exchanges.export(
                ExportRequest(setOf(ExchangeModule.RECIPES, ExchangeModule.EQUIPMENT)), now,
            )
            val incoming = storage.exchanges.read(text)
            var ids = 0

            storage.exchanges.import(
                ExchangeMerger.plan(incoming, storage.exchanges.existingIds(), { "copy-${ids++}" }, now),
            )

            val names = storage.recipes.recipes().map { it.name }.sorted()
            assertEquals(listOf("Yuzu Haze", "Yuzu Haze (importée)"), names)
            assertEquals(listOf("Cuve", "Cuve (importé)"), storage.brewing.load().equipment.map { it.name }.sorted())
            assertEquals("Sauvegarde", storage.userProfiles.loadOrCreate().displayName)
        }
    }

    @Test
    fun anImportThatFailsAddsNothing(): Unit = runBlocking {
        BrewOsStorage(context, FIRST).use { storage ->
            storage.fill()
            val before = storage.backups.export(now)
            val incoming = storage.exchanges.read(storage.exchanges.export(ExportRequest(setOf(ExchangeModule.RECIPES)), now))
            // Planned as if the database were empty: the identifiers collide in the middle of the transaction.
            val broken = ExchangeMerger.plan(incoming, ExistingIds(), { "unused" }, now)

            assertThrows(Exception::class.java) { runBlocking { storage.exchanges.import(broken) } }

            assertEquals(before, storage.backups.export(now))
        }
    }

    private companion object {
        const val FIRST = "backup-first.db"
        const val SECOND = "backup-second.db"
    }
}
