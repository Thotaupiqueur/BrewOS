package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.SourcedRange
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.units.Volume

data class YeastDoseInput(
    val volume: Volume?,
    /** Manufacturer's rate in grams per hectolitre: both bounds are needed. */
    val doseGramsPerHectoliter: SourcedRange?,
    val originalGravity: Gravity?,
    /** Multiplier applied above 1.060. BrewOS supplies none: it must come with a source. */
    val surchargeFactor: SourcedValue?,
)

data class YeastDose(val grams: ValueRange, val surcharged: Boolean)

/** Dry yeast amount. */
class YeastDoseCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<YeastDoseInput, YeastDose> {

    override val methodName: String = "Dosage en g/hL"

    /** The manufacturer's amount for a volume, without any adjustment for gravity. */
    fun manufacturerDose(volume: Volume?, dose: SourcedRange?): CalculationResult<ValueRange> {
        val check = InputCheck()
        val liters = check.number(volume?.liters, "yeast.volume", "volume en fermenteur", Rule.POSITIVE)
        val bounds = check.bounds(dose, "yeast.dose", "dosage de la levure", Rule.POSITIVE)
        return check.result {
            val grams = grams(checkNotNull(liters), checkNotNull(bounds), 1.0)
            CalculationResult.Computed(grams, explain(grams, 1.0, check))
        }
    }

    override fun calculate(input: YeastDoseInput): CalculationResult<YeastDose> {
        val check = InputCheck()
        val liters = check.number(input.volume?.liters, "yeast.volume", "volume en fermenteur", Rule.POSITIVE)
        val bounds = check.bounds(input.doseGramsPerHectoliter, "yeast.dose", "dosage de la levure", Rule.POSITIVE)
        val gravity = check.number(
            input.originalGravity?.specificGravity, "yeast.originalGravity", "densité initiale", Rule.POSITIVE,
        )
        val surcharged = gravity != null && gravity > THRESHOLD_SG + TOLERANCE
        var factor = 1.0
        if (surcharged) {
            val supplied = check.sourced(
                input.surchargeFactor, "yeast.surchargeFactor",
                "majoration du dosage au-delà de 1.060 (aucun taux n'est fourni par BrewOS)", Rule.POSITIVE,
            )
            if (supplied != null && supplied < 1) {
                check.invalid("yeast.surchargeFactor", "Une majoration ne peut pas être inférieure à 1.")
            } else if (supplied != null) {
                factor = supplied
            }
        }
        return check.result {
            val grams = grams(checkNotNull(liters), checkNotNull(bounds), factor)
            CalculationResult.Computed(YeastDose(grams, surcharged), explain(grams, factor, check))
        }
    }

    private fun grams(liters: Double, bounds: Pair<Double, Double>, factor: Double) =
        ValueRange(bounds.first * liters / 100 * factor, bounds.second * liters / 100 * factor)

    private fun explain(grams: ValueRange, factor: Double, check: InputCheck) = Explanation(
        title = "Levure sèche",
        formula = "masse (g) = dosage (g/hL) × volume (L) ÷ 100 × majoration éventuelle",
        steps = listOfNotNull(
            if (factor == 1.0) null else "Majoration appliquée : × ${formatter.number(factor, maxDecimals = 2)}",
            "Quantité : ${formatter.numberRange(grams, "g", maxDecimals = 1)}",
        ),
        assumptions = listOf("Levure sèche en bon état, conservée selon le fabricant."),
        limitations = listOf("Ne compte pas les cellules viables du sachet."),
        references = check.sources,
    )

    private companion object {
        const val THRESHOLD_SG = 1.060
        const val TOLERANCE = 1e-9
    }
}
