package dev.thotaupiqueur.brewos.brew

import dev.thotaupiqueur.brewos.domain.progress.Badge
import dev.thotaupiqueur.brewos.domain.progress.BadgeRecord
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.recipes.FakeRecipeRepository
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressRecorderTest {
    private val now = Instant.parse("2026-11-28T12:00:00Z")
    private val day = LocalDate.of(2026, 11, 28)

    @Test
    fun aBadgeIsRecordedTheDayTheDataEarnsItAndOnlyOnce() = runTest {
        val brewRepository = FakeBrewRepository()
        val recipeRepository = FakeRecipeRepository()
        val brewing = BrewingStore(brewRepository, this)
        val recipes = RecipeStore(recipeRepository, this, now = { now }, newId = { "id" })
        var today = day
        var levelUps = 0
        val recorder = ProgressRecorder(recipes, brewing, this, { today }) { levelUps++ }
        advanceUntilIdle()
        assertEquals(emptyList<BadgeRecord>(), brewRepository.data.progress.badges)
        assertEquals(0, levelUps)

        recipes.save(Recipe("mine", "Ma blonde", now))
        advanceUntilIdle()
        assertEquals(listOf(BadgeRecord(Badge.FIRST_RECIPE, day)), brewRepository.data.progress.badges)
        assertEquals(1, levelUps)

        today = day.plusDays(3)
        recipes.save(Recipe("mine", "Ma blonde renommée", now))
        advanceUntilIdle()
        assertEquals(listOf(BadgeRecord(Badge.FIRST_RECIPE, day)), brewRepository.data.progress.badges)
        assertEquals("Nothing new, no sound.", 1, levelUps)
        recorder.stop()
    }
}
