package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.measurement.ReadingKind
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Volume

/** Both volumes are read at boiling temperature, so that cooling does not count as evaporation. */
data class EvaporationMeasurement(val preBoil: Volume?, val postBoil: Volume?, val minutes: Int?)

/** Evaporation in litres per hour, from one measured boil. */
class EvaporationCalibration(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<EvaporationMeasurement, Double> {

    override val methodName: String = "Évaporation mesurée"

    override fun calculate(input: EvaporationMeasurement): CalculationResult<Double> {
        val check = InputCheck()
        val before = check.number(
            input.preBoil?.liters, "calibration.preBoil", "volume mesuré avant ébullition", Rule.POSITIVE,
        )
        val after = check.number(
            input.postBoil?.liters, "calibration.postBoil", "volume mesuré après ébullition", Rule.POSITIVE,
        )
        val minutes = check.number(
            input.minutes?.toDouble(), "calibration.minutes", "durée d'ébullition mesurée", Rule.POSITIVE,
        )
        if (before != null && after != null && after > before) {
            check.invalid("calibration.postBoil", "Le volume après ébullition dépasse le volume avant ébullition.")
        }
        return check.result {
            val rate = (checkNotNull(before) - checkNotNull(after)) / (checkNotNull(minutes) / 60)
            CalculationResult.Computed(
                rate,
                Explanation(
                    title = "Évaporation",
                    formula = "évaporation (L/h) = (volume avant − volume après) ÷ durée en heures",
                    inputs = listOf(
                        ExplainedInput("Avant", formatter.volume(Volume.liters(before), 2), kind = ReadingKind.MEASURED),
                        ExplainedInput("Après", formatter.volume(Volume.liters(after), 2), kind = ReadingKind.MEASURED),
                    ),
                    steps = listOf("Évaporation : ${formatter.measure(rate, "L/h")}"),
                    assumptions = listOf("Les deux volumes sont lus à la température d'ébullition."),
                    limitations = listOf(
                        "Une seule mesure : l'évaporation change avec la puissance, le couvercle et la météo.",
                    ),
                ),
            )
        }
    }
}

data class EfficiencyMeasurement(
    /** Original gravity measured in the fermenter. */
    val originalGravity: Gravity?,
    /** Volume measured in the fermenter. */
    val volume: Volume?,
    /** From [GravityEstimate.potentialPointLiters]. */
    val potentialPointLiters: Double?,
)

/** Efficiency into the fermenter, on the same basis as [GravityCalculator]. */
class EfficiencyCalibration(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<EfficiencyMeasurement, Double> {

    override val methodName: String = "Rendement mesuré"

    override fun calculate(input: EfficiencyMeasurement): CalculationResult<Double> {
        val check = InputCheck()
        val og = check.number(
            input.originalGravity?.specificGravity, "calibration.originalGravity",
            "densité initiale mesurée", Rule.POSITIVE,
        )
        val volume = check.number(
            input.volume?.liters, "calibration.volume", "volume mesuré en fermenteur", Rule.POSITIVE,
        )
        val potential = check.number(
            input.potentialPointLiters, "calibration.potential",
            "extrait potentiel de la recette (extrait et humidité de chaque céréale)", Rule.POSITIVE,
        )
        var percent = 0.0
        if (og != null && volume != null && potential != null) {
            percent = (og - 1) * 1000 * volume / potential * 100
            if (percent <= 0 || percent > 100) {
                check.invalid(
                    "calibration.originalGravity",
                    "Ces mesures donnent un rendement impossible : vérifiez densité, volume et masses.",
                )
            }
        }
        return check.result {
            CalculationResult.Computed(
                percent,
                Explanation(
                    title = "Rendement jusqu'au fermenteur",
                    formula = "rendement = points mesurés × volume mesuré ÷ extrait potentiel",
                    steps = listOf("Rendement : ${formatter.percent(percent)}"),
                    assumptions = listOf(
                        "La densité est corrigée de la température et les masses sont celles réellement pesées.",
                    ),
                    limitations = listOf("Une seule mesure ne suffit pas à caractériser le matériel."),
                    references = listOf(BrewingReferences.PALMER_EXTRACT),
                ),
            )
        }
    }
}
