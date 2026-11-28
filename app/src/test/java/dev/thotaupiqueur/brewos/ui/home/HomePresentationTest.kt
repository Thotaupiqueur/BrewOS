package dev.thotaupiqueur.brewos.ui.home

import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.BrewStep
import dev.thotaupiqueur.brewos.domain.brew.Conditioning
import dev.thotaupiqueur.brewos.domain.brew.FermentationEntry
import dev.thotaupiqueur.brewos.domain.brew.PackagingMethod
import dev.thotaupiqueur.brewos.domain.progress.Badge
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomePresentationTest {
    private val t0 = Instant.ofEpochSecond(1_800_000_000)
    private fun at(hours: Long) = t0.plusSeconds(hours * 3600)

    private val recipe = Recipe("r", "Blonde", t0)

    private fun step(id: String, minutes: Int? = null, started: Instant? = null, done: Instant? = null) =
        BrewStep(id, "Étape $id", "", plannedMinutes = minutes, startedAt = started, completedAt = done)

    private fun session(
        id: String = "s",
        status: BrewStatus = BrewStatus.BREWING,
        steps: List<BrewStep> = emptyList(),
        updated: Instant = t0,
    ) = BrewSession(id, recipe, null, t0, updated, status, steps)

    @Test
    fun finishedBrewsAreNotActiveAndTheLatestTouchedComesFirst() {
        val old = session("old", updated = at(1))
        val recent = session("recent", BrewStatus.FERMENTING, updated = at(5))
        val done = session("done", BrewStatus.DONE, updated = at(9))

        assertEquals(listOf("recent", "old"), activeSessions(listOf(old, done, recent)).map { it.id })
    }

    @Test
    fun theGlassFillsStageAfterStageAndOnlyAFinishedBrewIsFull() {
        val steps = listOf(step("a", done = at(1)), step("b"), step("c"))
        assertEquals(1f / 9f, sessionFill(session(steps = steps)), 1e-6f)
        assertEquals(0f, sessionFill(session()), 0f)
        assertEquals(1f / 3f, sessionFill(session(status = BrewStatus.FERMENTING)), 1e-6f)
        assertEquals(2f / 3f, sessionFill(session(status = BrewStatus.CONDITIONING)), 1e-6f)
        assertEquals(1f, sessionFill(session(status = BrewStatus.DONE)), 0f)
    }

    @Test
    fun onTheBrewDayTheNextActionIsTheRunningTimerOrTheFirstStepLeft() {
        assertEquals(NextAction.NoSteps, nextAction(session()))
        assertEquals(
            NextAction.Step("Étape b"),
            nextAction(session(steps = listOf(step("a", done = at(1)), step("b"), step("c")))),
        )
        assertEquals(
            NextAction.Timer("Étape c"),
            nextAction(session(steps = listOf(step("a", done = at(1)), step("b"), step("c", 60, started = at(2))))),
        )
        assertEquals(NextAction.StepsDone, nextAction(session(steps = listOf(step("a", done = at(1))))))
    }

    @Test
    fun laterStagesPointToTheLastStoredEntry() {
        val fermenting = session(status = BrewStatus.FERMENTING)
        assertEquals(NextAction.FirstReading, nextAction(fermenting))
        val logged = fermenting.copy(
            fermentation = listOf(FermentationEntry("1", at(3), gravity = 1.02), FermentationEntry("2", at(7), gravity = 1.012)),
        )
        assertEquals(NextAction.LastReading(at(7)), nextAction(logged))

        val conditioning = session(status = BrewStatus.CONDITIONING)
        assertEquals(NextAction.ConditioningMissing, nextAction(conditioning))
        assertEquals(
            NextAction.ConditioningSince(at(9)),
            nextAction(conditioning.copy(conditioning = Conditioning(PackagingMethod.BOTTLE_PRIMING, at(9)))),
        )
    }

    @Test
    fun theRecipeOnTheBenchIsTheLastModifiedOneOtherThanTheBrewedOne() {
        val a = Recipe("a", "A", t0, updatedAt = at(1))
        val b = Recipe("b", "B", t0, updatedAt = at(4))
        assertEquals("b", recipeOnTheBench(listOf(a, b))?.id)
        assertEquals("a", recipeOnTheBench(listOf(a, b), excluding = "b")?.id)
        assertNull(recipeOnTheBench(emptyList()))
    }

    @Test
    fun theActivityComesFromStoredDatesOnlyAndSkipsUntouchedBuiltInRecipes() {
        val builtIn = Recipe("y", "Yuzu", t0, isBuiltIn = true)
        val mine = Recipe("m", "Mienne", at(1))
        val edited = Recipe("e", "Retouchée", t0, updatedAt = at(2))
        val brewed = session(updated = at(6)).copy(
            startedAt = at(3),
            fermentation = listOf(FermentationEntry("f", at(5), gravity = 1.03)),
        )
        val badgeDay = LocalDate.of(2027, 1, 20)

        val items = recentActivity(
            listOf(builtIn, mine, edited),
            listOf(brewed),
            listOf(Badge.FIRST_BREW to badgeDay),
            ZoneOffset.UTC,
        )

        assertEquals(
            listOf(ActivityKind.BADGE, ActivityKind.FERMENTATION_READING, ActivityKind.BREW_STARTED, ActivityKind.RECIPE_UPDATED, ActivityKind.RECIPE_CREATED),
            items.map { it.kind },
        )
        assertEquals(badgeDay.atStartOfDay(ZoneOffset.UTC).toInstant(), items.first().at)
        assertEquals(3, recentActivity(listOf(builtIn, mine, edited), listOf(brewed), emptyList(), ZoneOffset.UTC, limit = 3).size)
    }
}
