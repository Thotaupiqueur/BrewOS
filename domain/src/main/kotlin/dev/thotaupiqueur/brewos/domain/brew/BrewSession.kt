package dev.thotaupiqueur.brewos.domain.brew

import dev.thotaupiqueur.brewos.core.calculation.AbvCalculator
import dev.thotaupiqueur.brewos.core.calculation.AbvInput
import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimates
import java.time.Duration
import java.time.Instant

/*
 * The names of these enumeration values are stored: renaming one needs a migration.
 */

enum class BrewStatus(val label: String) {
    BREWING("Brassage"),
    FERMENTING("Fermentation"),
    CONDITIONING("Conditionnement"),
    DONE("Terminé"),
}

enum class MeasurementKind(val label: String, val unit: String) {
    MASH_TEMPERATURE("Température d'empâtage", "°C"),
    PH("pH", "pH"),
    PRE_BOIL_VOLUME("Volume avant ébullition (à chaud)", "L"),
    PRE_BOIL_GRAVITY("Densité avant ébullition", "SG"),
    BOIL_MINUTES("Durée réelle d'ébullition", "min"),
    POST_BOIL_VOLUME("Volume après ébullition (à chaud)", "L"),
    FERMENTER_VOLUME("Volume en fermenteur", "L"),
    ORIGINAL_GRAVITY("Densité initiale", "SG"),
    FINAL_GRAVITY("Densité finale", "SG"),
    PACKAGED_VOLUME("Volume conditionné", "L"),
}

enum class PackagingMethod(val label: String) {
    KEG_FORCED("Fût, carbonatation forcée"),
    BOTTLE_PRIMING("Bouteilles, resucrage"),
}

/** A value read during the brew. It is never filled in by BrewOS. */
data class Measurement(
    val id: String,
    val kind: MeasurementKind,
    val value: Double,
    val recordedAt: Instant,
    val note: String = "",
)

data class FermentationEntry(
    val id: String,
    val recordedAt: Instant,
    val gravity: Double? = null,
    val temperatureC: Double? = null,
    val note: String = "",
)

data class Conditioning(
    val method: PackagingMethod,
    val startedAt: Instant,
    val targetCo2Volumes: Double? = null,
    val temperatureC: Double? = null,
    val note: String = "",
)

/**
 * One step of the brew day. A timer is only an instant of start: the remaining time is computed
 * from the clock, so it stays right after the app was in the background or closed.
 */
data class BrewStep(
    val id: String,
    val title: String,
    val detail: String,
    /** Null when the recipe does not define a duration: the step then has no timer. */
    val plannedMinutes: Int? = null,
    val startedAt: Instant? = null,
    val completedAt: Instant? = null,
) {
    /** Negative when the planned time is over; null without a running timer. */
    fun remainingSeconds(now: Instant): Long? {
        val minutes = plannedMinutes ?: return null
        val start = startedAt ?: return null
        if (completedAt != null) return null
        return minutes * 60L - Duration.between(start, now).seconds
    }

    fun start(now: Instant): BrewStep = if (startedAt == null) copy(startedAt = now) else this

    fun complete(now: Instant): BrewStep = if (completedAt == null) copy(completedAt = now) else this

    fun reset(): BrewStep = copy(startedAt = null, completedAt = null)
}

/** One real brew. It keeps copies of the recipe and equipment as they were when it started. */
data class BrewSession(
    val id: String,
    val recipe: Recipe,
    val equipment: EquipmentProfile?,
    val startedAt: Instant,
    val updatedAt: Instant,
    val status: BrewStatus = BrewStatus.BREWING,
    val steps: List<BrewStep> = emptyList(),
    /** Planned values at the start: targets and estimates, never measurements. */
    val planned: Map<MeasurementKind, ValueRange> = emptyMap(),
    val measurements: List<Measurement> = emptyList(),
    val fermentation: List<FermentationEntry> = emptyList(),
    val conditioning: Conditioning? = null,
    val notes: String = "",
) {
    fun latest(kind: MeasurementKind): Measurement? =
        measurements.filter { it.kind == kind }.maxByOrNull { it.recordedAt }

    /** @throws InvalidInputException when the value cannot be a reading of this kind. */
    fun record(measurement: Measurement): BrewSession {
        MeasurementRules.check(measurement.kind, measurement.value)
        return copy(measurements = measurements + measurement, updatedAt = measurement.recordedAt)
    }

    fun removeMeasurement(measurementId: String, now: Instant): BrewSession =
        copy(measurements = measurements.filterNot { it.id == measurementId }, updatedAt = now)

    /** @throws InvalidInputException on an empty or impossible entry. */
    fun log(entry: FermentationEntry): BrewSession {
        if (entry.gravity == null && entry.temperatureC == null && entry.note.isBlank()) {
            throw invalid("fermentation", "Saisissez une densité, une température ou une note.")
        }
        entry.gravity?.let { MeasurementRules.check(MeasurementKind.ORIGINAL_GRAVITY, it) }
        entry.temperatureC?.let { MeasurementRules.check(MeasurementKind.MASH_TEMPERATURE, it) }
        return copy(
            fermentation = (fermentation + entry).sortedBy { it.recordedAt },
            updatedAt = entry.recordedAt,
        )
    }

    fun updateStep(step: BrewStep, now: Instant): BrewSession =
        copy(steps = steps.map { if (it.id == step.id) step else it }, updatedAt = now)

    /** Moves to the next stage, only when the user asks for it. */
    fun advance(now: Instant): BrewSession {
        val next = BrewStatus.entries.getOrNull(status.ordinal + 1) ?: return this
        return copy(status = next, updatedAt = now)
    }

    /** Alcohol from the two measured gravities. */
    fun measuredAlcohol(formatter: QuantityFormatter = QuantityFormatter()): CalculationResult<ValueRange> {
        val final = latest(MeasurementKind.FINAL_GRAVITY)?.let { Gravity.specificGravity(it.value) }
        return AbvCalculator(formatter).calculate(
            AbvInput(
                latest(MeasurementKind.ORIGINAL_GRAVITY)?.let { Gravity.specificGravity(it.value) },
                final,
                final,
            ),
        )
    }

    companion object {
        fun start(
            id: String,
            recipe: Recipe,
            equipment: EquipmentProfile?,
            estimates: RecipeEstimates,
            now: Instant,
            newId: () -> String,
        ): BrewSession = BrewSession(
            id = id,
            recipe = recipe,
            equipment = equipment,
            startedAt = now,
            updatedAt = now,
            steps = BrewPlanBuilder.steps(recipe, estimates.volumes.valueOrNull, newId),
            planned = planned(recipe, estimates),
        )

        private fun planned(recipe: Recipe, estimates: RecipeEstimates): Map<MeasurementKind, ValueRange> {
            val planned = mutableMapOf<MeasurementKind, ValueRange>()
            fun put(kind: MeasurementKind, value: Double?) {
                if (value != null) planned[kind] = ValueRange.exactly(value)
            }
            put(MeasurementKind.MASH_TEMPERATURE, recipe.process.mashTemperatureC)
            put(MeasurementKind.BOIL_MINUTES, recipe.process.boilDurationMinutes?.toDouble())
            put(MeasurementKind.FERMENTER_VOLUME, recipe.fermenterVolumeLiters)
            put(MeasurementKind.PACKAGED_VOLUME, recipe.packagedVolumeLiters)
            val volumes = estimates.volumes.valueOrNull
            put(MeasurementKind.PRE_BOIL_VOLUME, volumes?.preBoil?.liters)
            put(MeasurementKind.POST_BOIL_VOLUME, volumes?.hotPostBoil?.liters)
            put(
                MeasurementKind.ORIGINAL_GRAVITY,
                estimates.originalGravity.valueOrNull?.originalGravity?.specificGravity,
            )
            estimates.finalGravity.valueOrNull?.let {
                planned[MeasurementKind.FINAL_GRAVITY] =
                    ValueRange(it.low.specificGravity, it.high.specificGravity)
            }
            return planned
        }
    }
}

/** Typing guards only: they reject values that cannot be a reading, without judging the beer. */
object MeasurementRules {
    fun check(kind: MeasurementKind, value: Double) {
        val accepted = value.isFinite() && when (kind.unit) {
            "SG" -> value > 0.9 && value < 1.2
            "pH" -> value in 0.0..14.0
            "°C" -> value in -20.0..110.0
            else -> value >= 0
        }
        if (!accepted) throw invalid("measurement.${kind.name}", "${kind.label} : valeur impossible.")
    }
}

private fun invalid(field: String, message: String) = InvalidInputException(
    listOf(ValidationIssue("$field.invalid", ValidationSeverity.ERROR, message, relatedFields = listOf(field))),
)
