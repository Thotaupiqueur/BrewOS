package dev.thotaupiqueur.brewos.share

import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeException
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExistingIds
import dev.thotaupiqueur.brewos.domain.exchange.ExportRequest
import dev.thotaupiqueur.brewos.domain.exchange.ImportPlan
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSharedRepository : ExchangeRepository {
    var imported: ImportPlan? = null
    var imports = 0
    var existing = ExistingIds()
    var incoming: ExchangeData? = null
    var failImport = false

    /** When set, an import waits for it. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun export(request: ExportRequest, now: Instant) = error("Not used")

    override fun read(text: String): ExchangeData = incoming ?: throw ExchangeException("Fichier illisible.")

    override suspend fun existingIds() = existing

    override suspend fun import(plan: ImportPlan) {
        gate?.await()
        if (failImport) error("disque plein")
        imports++
        imported = plan
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SharedImportStoreTest {
    private val now = Instant.parse("2026-11-29T12:00:00Z")
    private val yuzu = BuiltInRecipes.yuzuHaze(now)
    private val mine = Recipe("m", "Mienne", now, isFavorite = true)
    private val repository = FakeSharedRepository()
    private var reloaded = 0
    private var displayable = true

    private fun TestScope.store(): SharedImportStore {
        var ids = 0
        return SharedImportStore(
            repository, this, onImported = { reloaded++ }, canDisplay = { displayable },
            work = coroutineContext, now = { now }, newId = { "n${ids++}" },
        )
    }

    private fun recipes(vararg recipes: Recipe) =
        ExchangeData(now, setOf(ExchangeModule.RECIPES), recipes = recipes.toList())

    private fun SharedImportStore.preview() = state.value as SharedImportState.Preview

    private fun SharedImportStore.failure() = (state.value as SharedImportState.Failed).message

    @Test
    fun aReceivedFileIsPreviewedAndNothingIsStored() = runTest {
        repository.incoming = recipes(yuzu, mine)
        repository.existing = ExistingIds(recipes = setOf(yuzu.id))
        val store = store()

        store.open { "fichier" }
        advanceUntilIdle()

        val preview = store.preview()
        assertEquals(listOf("Yuzu Haze (importée)", "Mienne"), preview.recipes.map { it.recipe.name })
        assertEquals(listOf(true, false), preview.recipes.map { it.isCopy })
        assertFalse("The favourite mark of the sender is dropped.", preview.recipes[1].recipe.isFavorite)
        assertEquals(preview.recipes.map { it.recipe }, preview.plan.recipes)
        assertTrue(preview.ignored.isEmpty)
        assertNull(repository.imported)
    }

    @Test
    fun theRecipesAreAddedOnceConfirmed() = runTest {
        repository.incoming = recipes(mine)
        val store = store()
        store.open { "fichier" }
        advanceUntilIdle()

        store.confirm()
        store.confirm()
        advanceUntilIdle()

        assertEquals(1, repository.imports)
        assertEquals(1, reloaded)
        assertEquals(SharedImportState.Done(1, "m"), store.state.value)
    }

    @Test
    fun leavingThePreviewAddsNothing() = runTest {
        repository.incoming = recipes(mine)
        val store = store()
        store.open { "fichier" }
        advanceUntilIdle()

        store.dismiss()
        store.confirm()
        advanceUntilIdle()

        assertEquals(SharedImportState.Idle, store.state.value)
        assertNull(repository.imported)
    }

    /** Only recipes come from another application: the rest is counted and left out of the plan. */
    @Test
    fun theOtherDataOfTheFileAreNeverImported() = runTest {
        repository.incoming = ExchangeData(
            now,
            ExchangeModule.entries.toSet(),
            profile = UserProfile.default(now),
            recipes = listOf(mine),
            equipment = listOf(EquipmentProfile("e", "Cuve", updatedAt = now)),
        )
        val store = store()

        store.open { "sauvegarde" }
        advanceUntilIdle()

        val preview = store.preview()
        assertEquals(IgnoredContent(equipment = 1, profile = true), preview.ignored)
        assertNull(preview.plan.profile)
        assertTrue(preview.plan.equipment.isEmpty())
        assertTrue(preview.plan.sessions.isEmpty())
        assertTrue(preview.plan.waterProfiles.isEmpty())
    }

    @Test
    fun aFileWithoutARecipeOrUnreadableSaysSo() = runTest {
        val store = store()

        store.open { "n'importe quoi" }
        advanceUntilIdle()
        assertEquals("Fichier illisible.", store.failure())

        store.open { throw SecurityException("accès retiré") }
        advanceUntilIdle()
        assertEquals("Le fichier n'a pas pu être lu : rien n'a été importé.", store.failure())

        store.open { throw IOException("fichier absent") }
        advanceUntilIdle()
        assertEquals("Le fichier n'a pas pu être lu : rien n'a été importé.", store.failure())

        repository.incoming = ExchangeData(now, setOf(ExchangeModule.RECIPES))
        store.open { "vide" }
        advanceUntilIdle()
        assertEquals("Ce fichier ne contient aucune recette.", store.failure())

        assertNull(repository.imported)
    }

    @Test
    fun aRecipeThatCouldNotBeShownIsRefused() = runTest {
        repository.incoming = recipes(mine)
        displayable = false
        val store = store()

        store.open { "fichier" }
        advanceUntilIdle()

        assertTrue(store.failure().contains("ne peut pas afficher"))
        store.confirm()
        advanceUntilIdle()
        assertNull(repository.imported)
    }

    @Test
    fun somethingThatIsNotAFileIsRejected() = runTest {
        val store = store()

        store.reject()

        assertTrue(store.failure().startsWith("BrewOS ne peut pas ouvrir"))
    }

    @Test
    fun aNewerFileReplacesTheOneBeingRead() = runTest {
        repository.incoming = recipes(mine)
        val store = store()
        val slow = CompletableDeferred<String>()
        store.open { slow.await() }
        advanceUntilIdle()
        assertEquals(SharedImportState.Reading, store.state.value)

        store.open { "second" }
        advanceUntilIdle()
        slow.complete("premier")
        advanceUntilIdle()

        assertEquals("Mienne", store.preview().recipes.single().recipe.name)
    }

    @Test
    fun anAdditionInProgressCannotBeInterrupted() = runTest {
        repository.incoming = recipes(mine)
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val store = store()
        store.open { "fichier" }
        advanceUntilIdle()
        store.confirm()
        advanceUntilIdle()

        store.dismiss()
        store.reject()
        store.open { "autre" }
        assertTrue(store.preview().isAdding)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(SharedImportState.Done(1, "m"), store.state.value)
    }

    @Test
    fun aFailedAdditionSaysNothingWasAdded() = runTest {
        repository.incoming = recipes(yuzu, mine)
        repository.failImport = true
        val store = store()
        store.open { "fichier" }
        advanceUntilIdle()

        store.confirm()
        advanceUntilIdle()

        assertEquals("L'import a échoué : rien n'a été ajouté.", store.failure())
        assertEquals(0, reloaded)
    }
}
