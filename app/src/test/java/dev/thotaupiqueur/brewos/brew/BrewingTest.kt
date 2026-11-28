package dev.thotaupiqueur.brewos.brew

import dev.thotaupiqueur.brewos.domain.backup.BackupData
import dev.thotaupiqueur.brewos.domain.backup.BackupException
import dev.thotaupiqueur.brewos.domain.backup.BackupRepository
import dev.thotaupiqueur.brewos.domain.brew.BrewRepository
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.water.WaterImport
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.domain.water.WaterQualitySource
import dev.thotaupiqueur.brewos.domain.water.WaterSector
import dev.thotaupiqueur.brewos.domain.water.WaterSourceException
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val now: Instant = Instant.parse("2026-11-28T10:00:00Z")

private class FakeBrewRepository : BrewRepository {
    var data = BrewingData()
    var failOnLoad = false
    var failOnWrite = false
    var writeDelayMillis = 0L

    override suspend fun load(): BrewingData {
        if (failOnLoad) throw IOException("lecture impossible")
        return data
    }

    private suspend fun write(change: BrewingData.() -> BrewingData) {
        delay(writeDelayMillis)
        if (failOnWrite) throw IOException("écriture impossible")
        data = data.change()
    }

    override suspend fun saveEquipment(equipment: EquipmentProfile) =
        write { copy(equipment = this.equipment.filterNot { it.id == equipment.id } + equipment) }

    override suspend fun deleteEquipment(id: String) = write { copy(equipment = equipment.filterNot { it.id == id }) }

    override suspend fun saveWaterProfile(profile: WaterProfile) =
        write { copy(waterProfiles = waterProfiles.filterNot { it.id == profile.id } + profile) }

    override suspend fun deleteWaterProfile(id: String) =
        write { copy(waterProfiles = waterProfiles.filterNot { it.id == id }) }

    override suspend fun saveRecipeSettings(settings: RecipeBrewSettings) =
        write { copy(recipeSettings = recipeSettings.filterNot { it.recipeId == settings.recipeId } + settings) }

    override suspend fun saveSession(session: BrewSession) =
        write { copy(sessions = sessions.filterNot { it.id == session.id } + session) }

    override suspend fun deleteSession(id: String) = write { copy(sessions = sessions.filterNot { it.id == id }) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BrewingStoreTest {
    private val repository = FakeBrewRepository()

    private fun TestScope.store() = BrewingStore(repository, this).also { advanceUntilIdle() }

    private fun BrewingStore.ready() = state.value as BrewingState.Ready

    private val equipment = EquipmentProfile("e", "Cuve", updatedAt = now)

    @Test
    fun aChangeIsStoredBeforeItIsPublished() = runTest {
        val store = store()
        val saved = store.saveEquipment(equipment)
        advanceUntilIdle()
        assertTrue(saved.await())
        assertEquals(listOf(equipment), store.ready().data.equipment)
        assertEquals(listOf(equipment), repository.data.equipment)
    }

    @Test
    fun aFailedWriteKeepsThePreviousDataAndSaysSo() = runTest {
        val store = store()
        repository.failOnWrite = true
        val saved = store.saveEquipment(equipment)
        advanceUntilIdle()
        assertFalse(saved.await())
        assertTrue(store.ready().saveFailed)
        assertTrue(store.ready().data.equipment.isEmpty())
        store.dismissError()
        assertFalse(store.ready().saveFailed)
    }

    @Test
    fun aLoadFailureBlocksWritingAndCanBeRetried() = runTest {
        repository.failOnLoad = true
        val store = store()
        assertEquals(BrewingState.LoadFailed, store.state.value)
        val saved = store.saveEquipment(equipment)
        advanceUntilIdle()
        assertFalse(saved.await())
        repository.failOnLoad = false
        store.load()
        advanceUntilIdle()
        assertNotNull(store.ready())
    }

    @Test
    fun concurrentSessionChangesAreAppliedOneAfterTheOther() = runTest {
        val session = BrewSession("s", dev.thotaupiqueur.brewos.domain.recipe.Recipe("r", "R", now), null, now, now)
        repository.data = BrewingData(sessions = listOf(session))
        repository.writeDelayMillis = 100
        val store = store()
        store.updateSession("s") { it.copy(notes = it.notes + "a") }
        store.updateSession("s") { it.copy(notes = it.notes + "b") }
        advanceUntilIdle()
        assertEquals("ab", store.ready().data.sessions.single().notes)
    }

    @Test
    fun reloadReadsTheStorageAgain() = runTest {
        val store = store()
        repository.data = BrewingData(equipment = listOf(equipment))
        store.reload()
        advanceUntilIdle()
        assertEquals(listOf(equipment), store.ready().data.equipment)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WaterSearchViewModelTest {
    private val sector = WaterSector("00000", "VILLE", null, "1", "RESEAU", 2026)
    private var failure: String? = null
    private var sectors = listOf(sector)

    private val source = object : WaterQualitySource {
        override fun searchSectors(query: String): List<WaterSector> {
            failure?.let { throw WaterSourceException(it) }
            return sectors
        }

        override fun fetchProfile(sector: WaterSector, consultedOn: LocalDate, id: String): WaterImport {
            failure?.let { throw WaterSourceException(it) }
            return WaterImport(WaterProfile(id, sector.communeName), listOf("TAC : aucun résultat"))
        }
    }

    private fun TestScope.model() = WaterSearchViewModel(
        source, StandardTestDispatcher(testScheduler), { LocalDate.of(2026, 11, 28) }, { "id" }, this,
    )

    @Test
    fun searchThenPreviewWithoutSavingAnything() = runTest {
        val model = model()
        model.search("ville")
        advanceUntilIdle()
        assertEquals(listOf(sector), model.state.value.sectors)
        model.select(sector)
        advanceUntilIdle()
        assertEquals("VILLE", model.state.value.preview?.profile?.name)
        assertEquals(1, model.state.value.preview?.notes?.size)
    }

    @Test
    fun anUnavailableSourceShowsItsMessageAndNoResult() = runTest {
        failure = "Hub'Eau est indisponible."
        val model = model()
        model.search("ville")
        advanceUntilIdle()
        assertEquals("Hub'Eau est indisponible.", model.state.value.error)
        assertNull(model.state.value.sectors)
        assertFalse(model.state.value.loading)
    }

    @Test
    fun noNetworkFoundIsSaidSo() = runTest {
        sectors = emptyList()
        val model = model()
        model.search("inconnue")
        advanceUntilIdle()
        assertEquals(emptyList<WaterSector>(), model.state.value.sectors)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {
    private val data = BackupData(now, null, emptyList(), BrewingData(), emptyList())
    private var restored: BackupData? = null
    private var reloads = 0
    private var failRestore = false

    private val repository = object : BackupRepository {
        override suspend fun export(now: Instant) = "contenu"

        override fun read(text: String): BackupData =
            if (text == "contenu") data else throw BackupException("Sauvegarde illisible.")

        override suspend fun restore(data: BackupData) {
            if (failRestore) throw IOException("base pleine")
            restored = data
        }
    }

    private fun TestScope.model() = BackupViewModel(repository, { reloads++ }, { now }, this)

    @Test
    fun nothingIsReplacedBeforeTheConfirmation() = runTest {
        val model = model()
        model.prepare("contenu")
        advanceUntilIdle()
        assertEquals(data, model.state.value.pending)
        assertNull(restored)
        model.confirmRestore()
        advanceUntilIdle()
        assertEquals(data, restored)
        assertEquals(1, reloads)
        assertNull(model.state.value.pending)
    }

    @Test
    fun cancellingChangesNothing() = runTest {
        val model = model()
        model.prepare("contenu")
        model.cancelRestore()
        model.confirmRestore()
        advanceUntilIdle()
        assertNull(restored)
        assertEquals(0, reloads)
    }

    @Test
    fun anUnreadableFileIsExplained() = runTest {
        val model = model()
        model.prepare("autre")
        advanceUntilIdle()
        assertEquals("Sauvegarde illisible.", model.state.value.message)
        assertNull(model.state.value.pending)
    }

    @Test
    fun aFailedRestoreIsReported() = runTest {
        failRestore = true
        val model = model()
        model.prepare("contenu")
        model.confirmRestore()
        advanceUntilIdle()
        assertTrue(checkNotNull(model.state.value.message).contains("rien n'a été modifié"))
        assertEquals(0, reloads)
    }
}
