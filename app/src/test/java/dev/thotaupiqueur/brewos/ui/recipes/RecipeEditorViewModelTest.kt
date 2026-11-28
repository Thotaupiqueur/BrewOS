package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.recipes.FakeRecipeRepository
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.recipes.RecipesState
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeEditorViewModelTest {
    private val repository = FakeRecipeRepository()
    private val dispatcher = StandardTestDispatcher()
    private val now = Instant.ofEpochMilli(1_800_000_000_000)
    private var ids = 0

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun editorTest(body: suspend TestScope.(RecipeStore) -> Unit) = runTest(dispatcher) {
        val store = RecipeStore(repository, this, now = { now }, newId = { "id-${ids++}" })
        advanceUntilIdle()
        body(store)
    }

    private fun editor(store: RecipeStore, recipeId: String? = null): RecipeEditorViewModel {
        val original = (store.state.value as RecipesState.Ready).recipes.find { it.id == recipeId }
        return RecipeEditorViewModel(store, original, now = { now }, newId = { "id-${ids++}" })
    }

    @Test
    fun anIngredientAddedFromTheHopSectionStartsAsAHop() = editorTest { store ->
        val editor = editor(store)

        editor.startIngredient(null, IngredientKind.HOP)

        assertEquals(IngredientKind.HOP, editor.state.value.ingredient!!.kind)
    }

    @Test
    fun aNewRecipeCannotBeSavedWithoutAName() = editorTest { store ->
        val editor = editor(store)

        assertTrue(editor.state.value.isNew)
        assertFalse(editor.state.value.canSave)
        assertFalse(editor.state.value.hasChanges)

        editor.edit { it.copy(name = "Nouvelle") }

        assertTrue(editor.state.value.canSave)
        assertTrue(editor.state.value.hasChanges)
    }

    @Test
    fun savingCreatesTheRecipeAndSignalsTheEnd() = editorTest { store ->
        val editor = editor(store)
        editor.edit { it.copy(name = "Nouvelle", styleLabel = "IPA", referenceStyleId = "bjcp2021.21A") }

        editor.save()
        advanceUntilIdle()

        val savedId = checkNotNull(editor.state.value.savedId)
        assertEquals("IPA", repository.stored[savedId]?.styleLabel)
        assertEquals("bjcp2021.21A", repository.stored[savedId]?.referenceStyleId)
    }

    @Test
    fun anUnchangedRecipeHasNothingToSave() = editorTest { store ->
        val editor = editor(store, BuiltInRecipes.YUZU_HAZE_ID)

        assertFalse(editor.state.value.isNew)
        assertFalse(editor.state.value.hasChanges)
        assertFalse(editor.state.value.canSave)

        editor.edit { it.copy(name = "Yuzu Haze v2") }

        assertTrue(editor.state.value.hasChanges && editor.state.value.canSave)
    }

    @Test
    fun anInvalidFieldIsAChangeThatCannotBeSaved() = editorTest { store ->
        val editor = editor(store, BuiltInRecipes.YUZU_HAZE_ID)

        editor.edit { it.copy(packagedVolume = "abc") }

        assertTrue(editor.state.value.hasChanges)
        assertFalse(editor.state.value.canSave)
    }

    @Test
    fun aFailedSaveKeepsTheDraftAndSaysSo() = editorTest { store ->
        val editor = editor(store)
        editor.edit { it.copy(name = "Nouvelle") }
        repository.failOnSave = true

        editor.save()
        advanceUntilIdle()

        assertNull(editor.state.value.savedId)
        assertTrue(editor.state.value.saveFailed)
        assertEquals("Nouvelle", editor.state.value.draft.name)
        assertTrue(editor.state.value.canSave)

        editor.dismissSaveError()
        assertFalse(editor.state.value.saveFailed)
    }

    @Test
    fun aSecondTapDuringASaveDoesNothing() = editorTest { store ->
        val editor = editor(store)
        editor.edit { it.copy(name = "Nouvelle") }
        repository.saveDelayMillis = 100

        editor.save()
        assertFalse(editor.state.value.canSave)
        editor.save()
        advanceUntilIdle()

        assertEquals(2, repository.stored.size) // Yuzu Haze and the new one
    }

    @Test
    fun ingredientLinesCanBeAddedChangedAndRemoved() = editorTest { store ->
        val editor = editor(store)
        editor.edit { it.copy(name = "Test") }

        editor.startIngredient(null)
        editor.editIngredient { it.withKind(IngredientKind.MALT).copy(name = "Malt", amount = "1") }
        editor.confirmIngredient()
        val line = editor.state.value.draft.ingredients.single()
        assertNull(editor.state.value.ingredient)

        editor.startIngredient(line.id)
        editor.editIngredient { it.copy(amount = "2") }
        editor.confirmIngredient()
        assertEquals(2.0, editor.state.value.draft.ingredients.single().amount!!, 0.0)

        editor.removeIngredient(line.id)
        assertTrue(editor.state.value.draft.ingredients.isEmpty())
    }

    @Test
    fun anInvalidOrCancelledIngredientChangesNothing() = editorTest { store ->
        val editor = editor(store)

        editor.startIngredient(null)
        editor.confirmIngredient()
        assertTrue("The invalid line stays open.", editor.state.value.ingredient != null)

        editor.cancelIngredient()
        assertNull(editor.state.value.ingredient)
        assertTrue(editor.state.value.draft.ingredients.isEmpty())
    }
}
