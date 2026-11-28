package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.MeasurementKind
import java.time.Instant

/** One stored value at its date. Every point of a chart is a reading of the brewer. */
data class ChartPoint(val at: Instant, val value: Double)

/**
 * What the fermentation chart may draw, read from the brew only: nothing is interpolated,
 * smoothed or extrapolated, and no end of fermentation is deduced (A-031).
 */
data class FermentationSeries(
    /** Fermentation readings that carry a gravity, oldest first. */
    val gravity: List<ChartPoint>,
    /** Fermentation readings that carry a temperature, oldest first. */
    val temperature: List<ChartPoint>,
    /** The measured original gravity, drawn apart from the readings; never the planned value. */
    val originalGravity: ChartPoint?,
    /** The final gravity planned when the brew started: an estimate, drawn as a band and named as such. */
    val plannedFinal: ValueRange?,
) {
    /** The points of the gravity curve: the measured original gravity, then the readings. */
    val gravityCurve: List<ChartPoint>
        get() = (listOfNotNull(originalGravity) + gravity).sortedBy { it.at }

    /** A curve needs two points; with fewer, the screen lists the readings only. */
    val canDrawGravity: Boolean get() = gravityCurve.size >= 2

    val canDrawTemperature: Boolean get() = temperature.size >= 2
}

fun fermentationSeries(session: BrewSession): FermentationSeries {
    val readings = session.fermentation.sortedBy { it.recordedAt }
    return FermentationSeries(
        gravity = readings.mapNotNull { entry -> entry.gravity?.takeIf { it.isFinite() }?.let { ChartPoint(entry.recordedAt, it) } },
        temperature = readings.mapNotNull { entry ->
            entry.temperatureC?.takeIf { it.isFinite() }?.let { ChartPoint(entry.recordedAt, it) }
        },
        originalGravity = session.latest(MeasurementKind.ORIGINAL_GRAVITY)?.let { ChartPoint(it.recordedAt, it.value) },
        plannedFinal = session.planned[MeasurementKind.FINAL_GRAVITY]?.takeIf { it.isValid },
    )
}

/**
 * Maps dates and values to the drawing box, as fractions: x from 0 (first date) to 1 (last date),
 * y from 0 (top, [max]) to 1 (bottom, [min]).
 */
data class ChartScale(val start: Instant, val end: Instant, val min: Double, val max: Double) {
    fun x(at: Instant): Float {
        val span = end.toEpochMilli() - start.toEpochMilli()
        if (span <= 0L) return 0.5f
        return ((at.toEpochMilli() - start.toEpochMilli()).toDouble() / span).toFloat().coerceIn(0f, 1f)
    }

    fun y(value: Double): Float = ((max - value) / (max - min)).toFloat().coerceIn(0f, 1f)

    companion object {
        /**
         * The box around [points] and the extra [values] (such as a planned band), with a margin of
         * a tenth of the span on each side, and at least [minSpan] tall so that small changes are
         * not blown up. Null without any point.
         */
        fun around(points: List<ChartPoint>, values: List<Double>, minSpan: Double): ChartScale? {
            if (points.isEmpty()) return null
            val all = points.map { it.value } + values.filter { it.isFinite() }
            var low = all.min()
            var high = all.max()
            if (high - low < minSpan) {
                val middle = (high + low) / 2
                low = middle - minSpan / 2
                high = middle + minSpan / 2
            }
            val margin = (high - low) * 0.1
            return ChartScale(points.minOf { it.at }, points.maxOf { it.at }, low - margin, high + margin)
        }
    }
}

/** Smallest gravity span drawn: four points of gravity (SG). */
const val MIN_GRAVITY_SPAN = 0.004

/** Smallest temperature span drawn, in °C. */
const val MIN_TEMPERATURE_SPAN = 2.0

fun gravityScale(series: FermentationSeries): ChartScale? =
    ChartScale.around(
        series.gravityCurve,
        listOfNotNull(series.plannedFinal?.min, series.plannedFinal?.max),
        MIN_GRAVITY_SPAN,
    )

fun temperatureScale(series: FermentationSeries): ChartScale? =
    ChartScale.around(series.temperature, emptyList(), MIN_TEMPERATURE_SPAN)
