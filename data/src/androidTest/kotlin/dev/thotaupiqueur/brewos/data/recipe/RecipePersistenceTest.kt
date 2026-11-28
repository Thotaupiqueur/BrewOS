package dev.thotaupiqueur.brewos.data.recipe

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.ProcessParameters
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeDifficulty
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Real database on the device; each reload goes through a new connection. */
@RunWith(AndroidJUnit4::class)
class RecipePersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var storage: BrewOsStorage

    private val now = Instant.ofEpochMilli(1_800_000_000_000)
    private val yuzu = BuiltInRecipes.yuzuHaze(now)
    private val seed = BuiltInRecipes.YUZU_HAZE_SEED_KEY

    @Before
    fun open() {
        context.deleteDatabase(DATABASE)
        storage = BrewOsStorage(context, DATABASE)
    }

    @After
    fun close() {
        storage.close()
        context.deleteDatabase(DATABASE)
    }

    private fun reopen() {
        storage.close()
        storage = BrewOsStorage(context, DATABASE)
    }

    private fun line(id: String, name: String) =
        RecipeIngredient(id, IngredientKind.ADDITIVE, name, IngredientStage.BOIL, amount = 1.0)

    @Test
    fun aRecipeSurvivesClosingTheDatabaseWithEveryField(): Unit = runBlocking {
        val recipe = yuzu.copy(
            isFavorite = true,
            difficulty = RecipeDifficulty.ADVANCED,
            referenceStyleId = "bjcp2021.21C",
            process = ProcessParameters(mashTemperatureC = 65.0, mashDurationMinutes = 45),
        )
        storage.recipes.save(recipe)
        reopen()

        assertEquals(listOf(recipe), storage.recipes.recipes())
    }

    @Test
    fun savingAgainReplacesTheLinesInOrder(): Unit = runBlocking {
        storage.recipes.save(yuzu)
        val changed = yuzu.copy(name = "Renommée", ingredients = listOf(line("b", "B"), line("a", "A")))

        storage.recipes.save(changed)
        reopen()

        assertEquals(listOf(changed), storage.recipes.recipes())
    }

    @Test
    fun deletingARecipeFreesItsLineIdentifiers(): Unit = runBlocking {
        val first = Recipe("1", "Une", now, ingredients = listOf(line("shared", "A")))
        storage.recipes.save(first)
        storage.recipes.delete("1")
        // Would fail on the primary key if the lines had not been deleted with their recipe.
        val second = first.copy(id = "2")
        storage.recipes.save(second)

        assertEquals(listOf(second), storage.recipes.recipes())
    }

    @Test
    fun aFailedSaveChangesNothing(): Unit = runBlocking {
        val first = Recipe("1", "Une", now, ingredients = listOf(line("taken", "A")))
        val second = Recipe("2", "Deux", now, ingredients = listOf(line("own", "B")))
        storage.recipes.save(first)
        storage.recipes.save(second)

        val failed = runCatching {
            storage.recipes.save(second.copy(name = "Abîmée", ingredients = listOf(line("taken", "C"))))
        }

        assertTrue(failed.isFailure)
        assertEquals(setOf(first, second), storage.recipes.recipes().toSet())
    }

    @Test
    fun theMostRecentlyModifiedRecipeComesFirst(): Unit = runBlocking {
        storage.recipes.save(Recipe("old", "Ancienne", now))
        storage.recipes.save(Recipe("new", "Récente", now, updatedAt = now.plusSeconds(10)))

        assertEquals(listOf("new", "old"), storage.recipes.recipes().map { it.id })
    }

    @Test
    fun theBuiltInRecipeIsSeededOnlyOnceAndStaysDeleted(): Unit = runBlocking {
        storage.recipes.seedOnce(seed, yuzu)
        storage.recipes.seedOnce(seed, yuzu)
        assertEquals(listOf(yuzu), storage.recipes.recipes())

        storage.recipes.delete(yuzu.id)
        reopen()
        storage.recipes.seedOnce(seed, yuzu)

        assertEquals(emptyList<Recipe>(), storage.recipes.recipes())
    }

    @Test
    fun seedingDoesNotOverwriteAnExistingRecipe(): Unit = runBlocking {
        val edited = yuzu.copy(name = "Ma version")
        storage.recipes.save(edited)

        storage.recipes.seedOnce(seed, yuzu)

        assertEquals(listOf(edited), storage.recipes.recipes())
    }

    private companion object {
        const val DATABASE = "recipe-persistence-test.db"
    }
}
