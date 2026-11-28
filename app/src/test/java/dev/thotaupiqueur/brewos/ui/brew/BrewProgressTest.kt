package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.BrewStep
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.beer.GlassGeometry
import dev.thotaupiqueur.brewos.ui.home.sessionFill
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun theRailProgressIsTheShareOfTheGlassNeverATime() {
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

    /** Each stage after brew day begins exactly at a graduation of the glass and at a node of the rail. */
    @Test
    fun theGraduationsAreTheStageBoundaries() {
        assertEquals(listOf(1f / 3f, 2f / 3f), STAGE_MARKS)
        assertEquals(STAGE_MARKS[0], sessionFill(session(BrewStatus.FERMENTING)), 1e-6f)
        assertEquals(STAGE_MARKS[1], sessionFill(session(BrewStatus.CONDITIONING)), 1e-6f)
    }

    @Test
    fun aGraduationSitsWhereTheLiquidStandsAtThatFill() {
        STAGE_MARKS.forEach { mark ->
            assertEquals(GlassGeometry.levels(mark, head = true).liquidTop, GlassGeometry.markLevel(mark, head = true), 0f)
        }
        val heights = STAGE_MARKS.map { GlassGeometry.markLevel(it, head = false) }
        assertTrue("A later stage is higher in the glass.", heights[1] < heights[0])
        assertEquals(GlassGeometry.markLevel(1f, true), GlassGeometry.markLevel(4f, true), 0f)
    }
}
