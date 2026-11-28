package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow

enum class HopUse {
    BOIL,
    WHIRLPOOL,

    /** Dry hop and other additions to cold beer: listed, and not counted. */
    COLD,

    /** Mash or first wort hopping: no sourced model, so no total can be given. */
    UNMODELLED,
}

data class HopAddition(
    val id: String,
    val name: String,
    val use: HopUse,
    val mass: Mass?,
    /** Alpha acid of the lot, in percent. */
    val alphaAcidPercent: SourcedValue?,
    /** Boil: minutes before the end. Whirlpool: length of the stand. */
    val minutes: Int?,
    /** Whirlpool temperature. */
    val temperatureC: Double?,
)

data class IbuInput(
    val hops: List<HopAddition>,
    /** Tinseth's "volume of finished beer". */
    val finishedVolume: Volume?,
    /** Average gravity over the boil. */
    val boilGravity: Gravity?,
)

data class HopContribution(
    val id: String,
    val name: String,
    /** Decimal alpha acid utilisation, after the temperature factor. */
    val utilization: Double,
    val ibu: Double,
    val temperatureFactor: Double?,
)

data class BitternessEstimate(
    val total: Double,
    val contributions: List<HopContribution>,
    /** Names of the cold additions left out of the total. */
    val notCounted: List<String>,
)

/** Tinseth bitterness, with a temperature factor for the whirlpool. */
class IbuCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<IbuInput, BitternessEstimate> {

    override val methodName: String = "Tinseth"

    private class Counted(
        val addition: HopAddition,
        val grams: Double,
        val alpha: Double,
        val minutes: Int,
        val factor: Double?,
    )

    override fun calculate(input: IbuInput): CalculationResult<BitternessEstimate> {
        val check = InputCheck()
        if (input.hops.isEmpty()) check.missing("ibu.hops", "houblons")
        val cold = input.hops.filter { it.use == HopUse.COLD }
        val counted = input.hops.filter { it.use != HopUse.COLD }.mapNotNull { read(it, check) }
        val volume = check.number(
            input.finishedVolume?.liters, "ibu.volume", "volume de bière finie", Rule.POSITIVE,
        )
        val gravity = check.number(
            input.boilGravity?.specificGravity, "ibu.boilGravity", "densité moyenne d'ébullition", Rule.POSITIVE,
        )

        return check.result {
            val liters = checkNotNull(volume)
            val sg = checkNotNull(gravity)
            val contributions = counted.map { hop ->
                val utilization = utilization(sg, hop.minutes) * (hop.factor ?: 1.0)
                val concentration = hop.alpha / 100 * hop.grams * 1000 / liters
                HopContribution(
                    hop.addition.id, hop.addition.name, utilization, utilization * concentration, hop.factor,
                )
            }
            val estimate = BitternessEstimate(contributions.sumOf { it.ibu }, contributions, cold.map { it.name })
            check.use(BrewingReferences.TINSETH)
            if (counted.any { it.factor != null }) check.use(BrewingReferences.WHIRLPOOL_TEMPERATURE)
            CalculationResult.Computed(estimate, explain(estimate, liters, sg, counted, check))
        }
    }

    private fun read(hop: HopAddition, check: InputCheck): Counted? {
        if (hop.use == HopUse.UNMODELLED) {
            check.missing(
                "ibu.model.${hop.id}",
                "modèle sourcé pour l'ajout « ${hop.name} » (empâtage ou premier moût)",
            )
            return null
        }
        val grams = check.number(hop.mass?.grams, "ibu.mass.${hop.id}", "masse de « ${hop.name} »", Rule.NON_NEGATIVE)
        val alpha = check.sourced(
            hop.alphaAcidPercent, "ibu.alpha.${hop.id}", "acide alpha de « ${hop.name} »", Rule.PERCENT,
        )
        val minutes = check.number(
            hop.minutes?.toDouble(), "ibu.minutes.${hop.id}", "durée de « ${hop.name} »", Rule.NON_NEGATIVE,
        )
        var factor: Double? = null
        if (hop.use == HopUse.WHIRLPOOL) {
            val label = "température de whirlpool de « ${hop.name} »"
            val celsius = check.number(hop.temperatureC, "ibu.temperature.${hop.id}", label, Rule.NON_NEGATIVE)
            if (celsius != null && celsius > BOILING_C) {
                check.invalid("ibu.temperature.${hop.id}", "La $label ne peut pas dépasser 100 °C.")
            } else if (celsius != null) {
                factor = temperatureFactor(celsius)
            }
            if (factor == null) return null
        }
        if (grams == null || alpha == null || minutes == null) return null
        return Counted(hop, grams, alpha, minutes.toInt(), factor)
    }

    private fun explain(
        estimate: BitternessEstimate,
        liters: Double,
        gravity: Double,
        counted: List<Counted>,
        check: InputCheck,
    ): Explanation {
        val limitations = mutableListOf(
            "Estimation : l'amertume réelle se mesure en laboratoire.",
        )
        if (counted.any { it.factor != null }) {
            limitations.add(
                "Whirlpool : température supposée constante pendant toute la durée ; le refroidissement " +
                    "et l'isomérisation continue des houblons d'ébullition ne sont pas comptés. Modèle " +
                    "non confirmé par une publication consultée.",
            )
        }
        if (estimate.notCounted.isNotEmpty()) {
            limitations.add(
                "Houblonnage à froid non compté dans les IBU (aucun modèle sourcé) : " +
                    estimate.notCounted.joinToString(", ") + ".",
            )
        }
        return Explanation(
            title = "Amertume (IBU)",
            formula = "IBU = utilisation × mg/L d'alpha ajoutés ; utilisation = " +
                "1,65 × 0,000125^(densité − 1) × (1 − e^(−0,04 × minutes)) ÷ 4,15, " +
                "× facteur de température au whirlpool",
            inputs = listOf(
                ExplainedInput("Volume de bière finie", formatter.volume(Volume.liters(liters))),
                ExplainedInput("Densité moyenne d'ébullition", formatter.gravity(Gravity.specificGravity(gravity))),
            ),
            steps = estimate.contributions.map {
                "${it.name} : utilisation ${formatter.number(it.utilization * 100, maxDecimals = 1)} % → " +
                    "${formatter.number(it.ibu, maxDecimals = 1)} IBU"
            } + "Total : ${formatter.number(estimate.total, maxDecimals = 1)} IBU",
            assumptions = listOf(
                "Volume de bière finie : le volume conditionné, selon la définition de Tinseth.",
                "Constantes de Tinseth non ajustées à votre matériel.",
            ),
            limitations = limitations,
            references = check.sources,
        )
    }

    companion object {
        private const val BOILING_C = 100.0
        private const val KELVIN_OFFSET = 273.15

        /** Tinseth: bigness factor times boil time factor. */
        fun utilization(specificGravity: Double, minutes: Int): Double =
            1.65 * 0.000125.pow(specificGravity - 1) * (1 - exp(-0.04 * minutes)) / 4.15

        /** Utilisation relative to boiling, capped at 1. */
        fun temperatureFactor(celsius: Double): Double =
            min(1.0, 2.39e11 * exp(-9773 / (celsius + KELVIN_OFFSET)))
    }
}
