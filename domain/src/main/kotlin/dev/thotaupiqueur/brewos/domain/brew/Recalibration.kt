package dev.thotaupiqueur.brewos.domain.brew

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.calculation.EfficiencyCalibration
import dev.thotaupiqueur.brewos.core.calculation.EfficiencyMeasurement
import dev.thotaupiqueur.brewos.core.calculation.EvaporationCalibration
import dev.thotaupiqueur.brewos.core.calculation.EvaporationMeasurement
import dev.thotaupiqueur.brewos.core.calculation.GravityCalculator
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.recipe.fermentables
import java.time.Instant
import java.time.ZoneOffset

/** A new value for the equipment, deduced from the measurements of one brew. */
data class RecalibrationProposal(
    val field: EquipmentField,
    val current: SourcedValue?,
    /** Null when the measurements are invalid; [issues] then says why. */
    val result: CalculationResult<Double>?,
    val issues: List<ValidationIssue> = emptyList(),
) {
    val proposedValue: Double? get() = (result as? CalculationResult.Computed<Double>)?.value
}

/**
 * Proposals only: the equipment changes when the caller calls [apply], after the user confirmed.
 */
object Recalibration {
    fun proposals(session: BrewSession, catalog: Catalog, equipment: EquipmentProfile): List<RecalibrationProposal> {
        fun volume(kind: MeasurementKind) = session.latest(kind)?.let { Volume.liters(it.value) }

        val evaporation = proposal(EquipmentField.EVAPORATION_LITERS_PER_HOUR, equipment) {
            EvaporationCalibration().calculate(
                EvaporationMeasurement(
                    volume(MeasurementKind.PRE_BOIL_VOLUME),
                    volume(MeasurementKind.POST_BOIL_VOLUME),
                    session.latest(MeasurementKind.BOIL_MINUTES)?.value?.toInt(),
                ),
            )
        }
        val efficiency = proposal(EquipmentField.EFFICIENCY_PERCENT, equipment) {
            val potential = GravityCalculator().potentialPointLiters(fermentables(session.recipe, catalog))
            val measurement = EfficiencyMeasurement(
                session.latest(MeasurementKind.ORIGINAL_GRAVITY)?.let { Gravity.specificGravity(it.value) },
                volume(MeasurementKind.FERMENTER_VOLUME),
                (potential as? CalculationResult.Computed<Double>)?.value,
            )
            val result = EfficiencyCalibration().calculate(measurement)
            if (result is CalculationResult.NonCalculable && potential is CalculationResult.NonCalculable) {
                // Name the missing lot values rather than the intermediate result.
                CalculationResult.NonCalculable(
                    result.missing.filterNot { it.key == "calibration.potential" } + potential.missing,
                )
            } else {
                result
            }
        }
        return listOf(evaporation, efficiency)
    }

    private fun proposal(
        field: EquipmentField,
        equipment: EquipmentProfile,
        calculation: () -> CalculationResult<Double>,
    ): RecalibrationProposal {
        val current = equipment.values[field]
        return try {
            RecalibrationProposal(field, current, calculation())
        } catch (error: InvalidInputException) {
            RecalibrationProposal(field, current, null, error.issues)
        }
    }

    /** The equipment with the proposed value, whose source names the brew it was measured on. */
    fun apply(
        equipment: EquipmentProfile,
        proposal: RecalibrationProposal,
        session: BrewSession,
        now: Instant,
    ): EquipmentProfile {
        val value = requireNotNull(proposal.proposedValue) { "There is no value to apply." }
        val day = now.atOffset(ZoneOffset.UTC).toLocalDate()
        val source = DataSource(
            title = "Mesuré au brassin « ${session.recipe.name} » du " +
                "${session.startedAt.atOffset(ZoneOffset.UTC).toLocalDate()}",
            reliability = Reliability.USER_ENTERED,
            reference = "Recalibrage confirmé le $day",
            verifiedOn = day,
        )
        return equipment.copy(
            values = equipment.values + (proposal.field to SourcedValue(value, source)),
            updatedAt = now,
        )
    }
}
