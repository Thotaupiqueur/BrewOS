package dev.thotaupiqueur.brewos.recipes

import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeStoreTest {
    private val repository = FakeRecipeRepository()
    private val errors = mutableListOf<Exception>()
    private var now = Instant.ofEpochMilli(1_800_000_000_000)
    private var ids = 0
    private val yuzu = BuiltInRecipes.YUZU_HAZE_ID

    private fun TestScope.store() = RecipeStore(
        repository, this, now = { now }, newId = { "id-${ids++}" }, onError = errors::add,
    ).also { advanceUntilIdle() }

    private fun RecipeStore.ready() = state.value as RecipesState.Ready

    private fun RecipeStore.recipe(id: String) = ready().recipes.find { it.id == id }

    @Test
    fun theFirstLoadAddsYuzuHazeOnceAndNotAgainAfterItsDeletion() = runTest {
        val first = store()
        assertEquals(listOf(yuzu), first.ready().recipes.map { it.id })
        assertTrue(first.ready().recipes.single().isBuiltIn)

        first.delete(yuzu)
        advanceUntilIdle()

        assertTrue(store().ready().recipes.isEmpty())
    }

    @Test
    fun aLoadFailureShowsNoRecipeAndCanBeRetried() = runTest {
        repository.failOnLoad = true
        val store = store()
        assertEquals(RecipesState.LoadFailed, store.state.value)
        val save = store.save(Recipe("a", "A", now))
        advanceUntilIdle()
        assertFalse(save.await())
        assertFalse(repository.stored.containsKey("a"))

        repository.failOnLoad = false
        store.load()
        advanceUntilIdle()
        assertEquals(1, store.ready().recipes.size)
    }

    @Test
    fun aSeedFailureIsReportedButStoredRecipesStayAvailable() = runTest {
        repository.stored["a"] = Recipe("a", "A", now)
        repository.failOnSeed = true

        val store = store()

        assertEquals(listOf("a"), store.ready().recipes.map { it.id })
        assertEquals(RecipeError.SEED, store.ready().error)
        assertEquals(1, errors.size)
    }

    @Test
    fun savingStampsTheModificationDateAndKeepsTheFavouriteOfTheStoredRecipe() = runTest {
        val store = store()
        val stale = store.recipe(yuzu)!!
        store.toggleFavorite(yuzu)
        advanceUntilIdle()
        now = now.plusSeconds(60)

        val save = store.save(stale.copy(name = "Renommée"))
        advanceUntilIdle()

        assertTrue(save.await())
        val saved = store.recipe(yuzu)!!
        assertEquals("Renommée", saved.name)
        assertEquals(now, saved.updatedAt)
        assertTrue(saved.isFavorite)
    }

    @Test
    fun aFavouriteIsNotAModification() = runTest {
        val store = store()
        val before = store.recipe(yuzu)!!.updatedAt
        now = now.plusSeconds(60)

        store.toggleFavorite(yuzu)
        advanceUntilIdle()

        assertTrue(store.recipe(yuzu)!!.isFavorite)
        assertEquals(before, store.recipe(yuzu)!!.updatedAt)
    }

    @Test
    fun twoQuickFavouriteTapsDoNotLoseOne() = runTest {
        val store = store()
        repository.saveDelayMillis = 100

        store.toggleFavorite(yuzu)
        store.toggleFavorite(yuzu)
        advanceUntilIdle()

        assertFalse(store.recipe(yuzu)!!.isFavorite)
    }

    @Test
    fun aDuplicateIsStoredAndItsIdentifierReturned() = runTest {
        val store = store()

        val copy = store.duplicate(yuzu)
        advanceUntilIdle()

        val id = checkNotNull(copy.await())
        assertEquals("Yuzu Haze (copie)", store.recipe(id)!!.name)
        assertEquals(2, store.ready().recipes.size)
    }

    @Test
    fun aFailedWriteIsReportedAndPublishesNothing() = runTest {
        val store = store()
        repository.failOnSave = true

        val save = store.save(Recipe("a", "A", now))
        val copy = store.duplicate(yuzu)
        advanceUntilIdle()

        assertFalse(save.await())
        assertNull(copy.await())
        assertEquals(1, store.ready().recipes.size)
        assertNotNull(store.ready().error)
        store.dismissError()
        assertNull(store.ready().error)

        store.delete(yuzu)
        advanceUntilIdle()
        assertEquals(RecipeError.DELETE, store.ready().error)
        assertEquals(1, store.ready().recipes.size)
    }
}
