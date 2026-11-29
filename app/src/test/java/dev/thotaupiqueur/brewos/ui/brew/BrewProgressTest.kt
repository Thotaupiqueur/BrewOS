package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.BrewStep
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.home.sessionFill
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class BrewProgressTest {
    private val t0 = Instant.ofEpochSecond(1_800_000_000)
    private val recipe = Recipe("r", "Blonde", t0)

    private fun session(status: BrewStatus, steps: List<BrewStep> = emptyList()) =
        BrewSession("s", recipe, null, t0, t0, status, steps)

    private fun states(status: BrewStatus) = stageRail(session(status)).nodes.map { it.state }

    @Test
    fun theRailMarksTheStagesPassedTheCurrentOneAndThoseToCome() {
        assertEquals(
            listOf(StageState.CURRENT, StageState.UPCOMING, StageState.UPCOMING, StageState.UPCOMING),
            states(BrewStatus.BREWING),
        )
        assertEquals(
            listOf(StageState.DONE, StageState.DONE, StageState.CURRENT, StageState.UPCOMING),
            states(BrewStatus.CONDITIONING),
        )
    }

    @Test
    fun aFinishedBrewHasEveryStageDone() {
        assertEquals(List(4) { StageState.DONE }, states(BrewStatus.DONE))
    }

    @Test
    fun theRailProgressIsTheShareOfTheStagesNeverATime() {
        val steps = listOf(
            BrewStep("a", "Empâtage", "", completedAt = t0),
            BrewStep("b", "Ébullition", ""),
        )
        BrewStatus.entries.forEach { status ->
            val brew = session(status, steps)
            assertEquals(sessionFill(brew), stageRail(brew).progress, 0f)
        }
        assertEquals(1f / 6f, stageRail(session(BrewStatus.BREWING, steps)).progress, 1e-6f)
    }

    /** Each stage after brew day begins at a node of the rail, a third further than the last. */
    @Test
    fun theStagesAfterBrewDayStartAtTheNodesOfTheRail() {
        assertEquals(1f / 3f, stageRail(session(BrewStatus.FERMENTING)).progress, 1e-6f)
        assertEquals(2f / 3f, stageRail(session(BrewStatus.CONDITIONING)).progress, 1e-6f)
    }
}
