package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Pressure
import dev.thotaupiqueur.brewos.core.units.PressureReference
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.Volume

data class ForcedCarbonationInput(val beerTemperature: Temperature?, val targetVolumes: Double?)

/** Regulator pressure (gauge) for forced carbonation. */
class ForcedCarbonationCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<ForcedCarbonationInput, Pressure> {

    override val methodName: String = "Pression d'équilibre"

    override fun calculate(input: ForcedCarbonationInput): CalculationResult<Pressure> {
        val check = InputCheck()
        val celsius = check.number(
            input.beerTemperature?.celsius, "carbonation.temperature", "température de la bière", Rule.ANY,
        )
        val volumes = check.number(
            input.targetVolumes, "carbonation.targetVolumes", "volumes de CO₂ visés", Rule.POSITIVE,
        )
        var psi = 0.0
        if (celsius != null && volumes != null) {
            val t = Temperature.celsius(celsius).fahrenheit
            psi = -16.6999 - 0.0101059 * t + 0.00116512 * t * t + 0.173354 * t * volumes +
                4.24267 * volumes - 0.0684226 * volumes * volumes
            if (psi < 0) {
                check.invalid(
                    "carbonation.targetVolumes",
                    "À cette température, la bière atteint ce niveau de CO₂ sans pression : visez plus haut.",
                )
            }
        }
        return check.result {
            val pressure = Pressure.psi(psi, PressureReference.GAUGE)
            CalculationResult.Computed(
                pressure,
                Explanation(
                    title = "Carbonatation forcée",
                    formula = "P = −16,6999 − 0,0101059 T + 0,00116512 T² + 0,173354 T V + 4,24267 V " +
                        "− 0,0684226 V² (PSI au détendeur, T en °F, V en volumes de CO₂)",
                    steps = listOf("Pression : ${formatter.pressure(pressure, showsReference = true)}"),
                    assumptions = listOf("Équilibre atteint, bière à température stable."),
                    limitations = listOf(
                        "Ajustement polynomial d'abaques, sans correction d'altitude.",
                        "Respectez la pression maximale du récipient et du détendeur.",
                    ),
                    references = listOf(BrewingReferences.FORCED_CARBONATION),
                ),
            )
        }
    }
}

data class PrimingInput(
    /** Highest temperature reached by the beer since fermentation ended. */
    val beerTemperature: Temperature?,
    val targetVolumes: Double?,
    val beerVolume: Volume?,
)

data class Priming(val residualVolumes: Double, val sucroseGrams: Double, val gramsPerLiter: Double)

/** Table sugar (sucrose) for natural carbonation in bottles or kegs. */
class PrimingCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<PrimingInput, Priming> {

    override val methodName: String = "Resucrage au saccharose"

    override fun calculate(input: PrimingInput): CalculationResult<Priming> {
        val check = InputCheck()
        val celsius = check.number(
            input.beerTemperature?.celsius, "priming.temperature", "température maximale de la bière", Rule.ANY,
        )
        val target = check.number(input.targetVolumes, "priming.targetVolumes", "volumes de CO₂ visés", Rule.POSITIVE)
        val liters = check.number(input.beerVolume?.liters, "priming.volume", "volume de bière", Rule.POSITIVE)
        var residual = 0.0
        if (celsius != null) {
            val t = Temperature.celsius(celsius).fahrenheit
            residual = 3.0378 - 0.050062 * t + 0.00026555 * t * t
            if (target != null && target <= residual) {
                check.invalid(
                    "priming.targetVolumes",
                    "La bière contient déjà au moins ce niveau de CO₂ : aucun sucre ne doit être ajouté.",
                )
            }
        }
        return check.result {
            val perLiter = (checkNotNull(target) - residual) * SUCROSE_GRAMS_PER_LITER_PER_VOLUME
            val priming = Priming(residual, perLiter * checkNotNull(liters), perLiter)
            CalculationResult.Computed(
                priming,
                Explanation(
                    title = "Sucre de resucrage",
                    formula = "sucre (g) = (CO₂ visé − CO₂ résiduel) × " +
                        "${formatter.number(SUCROSE_GRAMS_PER_LITER_PER_VOLUME, maxDecimals = 3)} × volume (L)",
                    steps = listOf(
                        "CO₂ résiduel : ${formatter.number(residual, maxDecimals = 2)} volume",
                        "Saccharose : ${formatter.measure(priming.sucroseGrams, "g", maxDecimals = 1)} " +
                            "(${formatter.measure(perLiter, "g/L", maxDecimals = 2)})",
                    ),
                    assumptions = listOf(
                        "Fermentation terminée, vérifiée par des densités stables.",
                        "Tout le saccharose devient alcool et CO₂.",
                    ),
                    limitations = listOf(
                        "La croissance de la levure n'est pas déduite.",
                        "Risque d'explosion des bouteilles si la fermentation n'est pas terminée.",
                    ),
                    references = listOf(BrewingReferences.RESIDUAL_CO2, BrewingReferences.SUCROSE_STOICHIOMETRY),
                ),
            )
        }
    }

    companion object {
        /** Molar volume of an ideal gas at 0 °C and 1 atm, in litres per mole. */
        const val MOLAR_VOLUME_LITERS = 22.414

        private const val SUCROSE_GRAMS_PER_MOLE = 342.297

        /** One mole of sucrose gives four moles of CO2. */
        private const val SUCROSE_GRAMS_PER_LITER_PER_VOLUME = SUCROSE_GRAMS_PER_MOLE / (4 * MOLAR_VOLUME_LITERS)
    }
}
