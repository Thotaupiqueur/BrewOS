package dev.thotaupiqueur.brewos.domain.brew

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.recipe.EstimateFixtures
import dev.thotaupiqueur.brewos.domain.recipe.ProcessParameters
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrewSessionTest {
    private val now = EstimateFixtures.now
    private val recipe = EstimateFixtures.recipe
    private val equipment = EstimateFixtures.equipment

    private fun session(): BrewSession {
        val estimates = RecipeEstimator().estimate(recipe, EstimateFixtures.catalog, equipment, RecipeBrewSettings(recipe.id))
        var next = 0
        return BrewSession.start("session-1", recipe, equipment, estimates, now) { "step-${next++}" }
    }

    private fun BrewSession.measured(kind: MeasurementKind, value: Double) =
        record(Measurement("m-$kind-${measurements.size}", kind, value, now))

    @Test
    fun theSessionKeepsSnapshotsAndPlannedValuesButNoMeasurement() {
        val session = session()
        assertEquals(recipe, session.recipe)
        assertEquals(equipment, session.equipment)
        assertTrue(session.measurements.isEmpty())
        assertEquals(BrewStatus.BREWING, session.status)
        assertTrue(MeasurementKind.ORIGINAL_GRAVITY in session.planned)
        assertTrue(MeasurementKind.PRE_BOIL_VOLUME in session.planned)
        // A planned value is never turned into a measurement.
        assertNull(session.latest(MeasurementKind.ORIGINAL_GRAVITY))
    }

    @Test
    fun stepsFollowTheRecipeAndOnlyDefinedDurationsGetATimer() {
        val steps = session().steps
        assertEquals(60, steps.single { it.title == "Empâtage" }.plannedMinutes)
        assertEquals(60, steps.single { it.title == "Ébullition" }.plannedMinutes)
        assertTrue(steps.single { it.title == "Ébullition" }.detail.contains("Amérisant"))

        val undefined = BrewPlanBuilder.steps(recipe.copy(process = ProcessParameters()), null) { "x" }
        val mash = undefined.single { it.title == "Empâtage" }
        assertNull(mash.plannedMinutes)
        assertTrue(mash.detail.contains("non définie"))
    }

    @Test
    fun aTimerIsComputedFromTheClockSoItSurvivesTheBackground() {
        val step = session().steps.single { it.title == "Empâtage" }
        assertNull(step.remainingSeconds(now))
        val started = step.start(now)
        assertEquals(3600L, started.remainingSeconds(now))
        assertEquals(3000L, started.remainingSeconds(now.plusSeconds(600)))
        assertEquals(-60L, started.remainingSeconds(now.plusSeconds(3660)))
        assertEquals(started, started.start(now.plusSeconds(10)))
        assertNull(started.complete(now.plusSeconds(10)).remainingSeconds(now.plusSeconds(20)))
    }

    @Test
    fun statusOnlyMovesForwardOneStepAtATime() {
        val fermenting = session().advance(now)
        assertEquals(BrewStatus.FERMENTING, fermenting.status)
        val done = fermenting.advance(now).advance(now)
        assertEquals(BrewStatus.DONE, done.status)
        assertEquals(done, done.advance(now))
    }

    @Test
    fun alcoholNeedsBothMeasuredGravities() {
        val missing = session().measuredAlcohol() as CalculationResult.NonCalculable
        assertEquals(listOf("abv.originalGravity", "abv.finalGravity"), missing.missing.map { it.key })
        val measured = session()
            .measured(MeasurementKind.ORIGINAL_GRAVITY, 1.050)
            .measured(MeasurementKind.FINAL_GRAVITY, 1.010)
        val abv = (measured.measuredAlcohol() as CalculationResult.Computed).value
        assertEquals(5.25, checkNotNull(abv.min), 1e-9)
    }

    @Test
    fun theLatestMeasurementWins() {
        val session = session()
            .record(Measurement("a", MeasurementKind.PH, 5.6, now))
            .record(Measurement("b", MeasurementKind.PH, 5.4, now.plusSeconds(60)))
        assertEquals(5.4, checkNotNull(session.latest(MeasurementKind.PH)).value, 0.0)
    }

    @Test
    fun recalibrationIsProposedFromMeasurementsAndNeverAppliedByItself() {
        val session = session()
            .measured(MeasurementKind.PRE_BOIL_VOLUME, 27.0)
            .measured(MeasurementKind.POST_BOIL_VOLUME, 23.0)
            .measured(MeasurementKind.BOIL_MINUTES, 60.0)
        val proposals = Recalibration.proposals(session, EstimateFixtures.catalog, equipment)
        val evaporation = proposals.single { it.field == EquipmentField.EVAPORATION_LITERS_PER_HOUR }
        assertEquals(4.0, checkNotNull(evaporation.proposedValue), 1e-9)
        assertEquals(3.0, checkNotNull(evaporation.current).value, 0.0)
        assertEquals(3.0, equipment.values.getValue(EquipmentField.EVAPORATION_LITERS_PER_HOUR).value, 0.0)

        val efficiency = proposals.single { it.field == EquipmentField.EFFICIENCY_PERCENT }
        assertNull(efficiency.proposedValue)
        assertTrue(efficiency.result is CalculationResult.NonCalculable)
    }

    @Test
    fun applyingAProposalRecordsItsOrigin() {
        val session = session()
            .measured(MeasurementKind.ORIGINAL_GRAVITY, 1.050)
            .measured(MeasurementKind.FERMENTER_VOLUME, 19.0)
        val proposal = Recalibration.proposals(session, EstimateFixtures.catalog, equipment)
            .single { it.field == EquipmentField.EFFICIENCY_PERCENT }
        val updated = Recalibration.apply(equipment, proposal, session, now)
        val value = updated.values.getValue(EquipmentField.EFFICIENCY_PERCENT)
        assertEquals(checkNotNull(proposal.proposedValue), value.value, 0.0)
        assertTrue(checkNotNull(value.citedSource).title.contains("Recette de test"))
        assertFalse(updated.values == equipment.values)
    }
}
