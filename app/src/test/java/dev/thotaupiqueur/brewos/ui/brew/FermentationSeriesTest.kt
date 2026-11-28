package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.FermentationEntry
import dev.thotaupiqueur.brewos.domain.brew.Measurement
import dev.thotaupiqueur.brewos.domain.brew.MeasurementKind
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test values are arbitrary readings, chosen to check the drawing rules; they describe no real beer. */
class FermentationSeriesTest {
    private val t0 = Instant.ofEpochSecond(1_800_000_000)
    private fun day(n: Long) = t0.plusSeconds(n * 86_400)
    private val recipe = Recipe("r", "Blonde", t0)

    private fun session(
        readings: List<FermentationEntry> = emptyList(),
        measurements: List<Measurement> = emptyList(),
        planned: Map<MeasurementKind, ValueRange> = emptyMap(),
    ) = BrewSession(
        "s", recipe, null, t0, t0, BrewStatus.FERMENTING,
        planned = planned, measurements = measurements, fermentation = readings,
    )

    private fun reading(id: String, at: Instant, gravity: Double? = null, temperature: Double? = null) =
        FermentationEntry(id, at, gravity, temperature)

    @Test
    fun onlyReadingsThatCarryAValueBecomePointsOldestFirst() {
        val series = fermentationSeries(
            session(
                listOf(
                    reading("c", day(3), gravity = 1.020),
                    reading("a", day(1), gravity = 1.040, temperature = 19.0),
                    reading("b", day(2), temperature = 20.0),
                ),
            ),
        )
        assertEquals(listOf(day(1), day(3)), series.gravity.map { it.at })
        assertEquals(listOf(19.0, 20.0), series.temperature.map { it.value })
        assertNull(series.originalGravity)
        assertNull(series.plannedFinal)
    }

    @Test
    fun theMeasuredOriginalGravityOpensTheCurveButThePlannedOneNeverDoes() {
        val measured = Measurement("m", MeasurementKind.ORIGINAL_GRAVITY, 1.050, day(0))
        val series = fermentationSeries(
            session(
                listOf(reading("a", day(2), gravity = 1.030)),
                measurements = listOf(measured),
                planned = mapOf(
                    MeasurementKind.ORIGINAL_GRAVITY to ValueRange(1.060, 1.060),
                    MeasurementKind.FINAL_GRAVITY to ValueRange(1.010, 1.012),
                ),
            ),
        )
        assertEquals(listOf(1.050, 1.030), series.gravityCurve.map { it.value })
        assertEquals(ValueRange(1.010, 1.012), series.plannedFinal)
        assertTrue(series.canDrawGravity)
    }

    @Test
    fun aSinglePointIsNotACurve() {
        assertFalse(fermentationSeries(session(listOf(reading("a", day(1), gravity = 1.040)))).canDrawGravity)
        assertFalse(fermentationSeries(session()).canDrawGravity)
        assertFalse(fermentationSeries(session(listOf(reading("a", day(1), temperature = 18.0)))).canDrawTemperature)
    }

    @Test
    fun anInvalidPlannedRangeIsLeftOut() {
        val series = fermentationSeries(session(planned = mapOf(MeasurementKind.FINAL_GRAVITY to ValueRange(1.020, 1.010))))
        assertNull(series.plannedFinal)
    }

    @Test
    fun theScaleHoldsEveryPointAndThePlannedBandWithAMargin() {
        val series = fermentationSeries(
            session(
                listOf(reading("a", day(1), gravity = 1.040), reading("b", day(5), gravity = 1.020)),
                planned = mapOf(MeasurementKind.FINAL_GRAVITY to ValueRange(1.008, 1.012)),
            ),
        )
        val scale = checkNotNull(gravityScale(series))
        // Values from 1.008 to 1.040: a span of 0.032 and a margin of 0.0032 on each side.
        assertEquals(1.008 - 0.0032, scale.min, 1e-9)
        assertEquals(1.040 + 0.0032, scale.max, 1e-9)
        assertEquals(0f, scale.x(day(1)), 0f)
        assertEquals(1f, scale.x(day(5)), 0f)
        assertEquals(0.5f, scale.x(day(3)), 1e-6f)
        assertTrue("A higher gravity is drawn higher.", scale.y(1.040) < scale.y(1.020))
    }

    @Test
    fun aFlatSeriesIsNotBlownUp() {
        val series = fermentationSeries(
            session(listOf(reading("a", day(1), gravity = 1.012), reading("b", day(2), gravity = 1.012))),
        )
        val scale = checkNotNull(gravityScale(series))
        assertEquals(MIN_GRAVITY_SPAN * 1.2, scale.max - scale.min, 1e-9)
        assertEquals(0.5f, scale.y(1.012), 1e-4f)
    }

    @Test
    fun readingsAtTheSameInstantSitInTheMiddle() {
        val scale = ChartScale(day(1), day(1), 0.0, 1.0)
        assertEquals(0.5f, scale.x(day(1)), 0f)
    }

    @Test
    fun theTemperatureScaleHasItsOwnMinimumSpan() {
        val series = fermentationSeries(
            session(listOf(reading("a", day(1), temperature = 18.0), reading("b", day(2), temperature = 18.5))),
        )
        val scale = checkNotNull(temperatureScale(series))
        assertEquals(MIN_TEMPERATURE_SPAN * 1.2, scale.max - scale.min, 1e-9)
        assertNull(temperatureScale(fermentationSeries(session())))
    }
}
