package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Volume

data class ScaleItem(
    val id: String,
    val name: String,
    /** In the line's own unit. Null stays null. */
    val amount: Double?,
    /** True for grain, whose amount also depends on the efficiency. */
    val followsEfficiency: Boolean = false,
)

data class ScaleInput(
    val items: List<ScaleItem>,
    val fromVolume: Volume?,
    val toVolume: Volume?,
    /** Give both efficiencies, or neither to keep the same one. */
    val fromEfficiencyPercent: SourcedValue? = null,
    val toEfficiencyPercent: SourcedValue? = null,
)

data class ScaleResult(
    val volumeFactor: Double,
    val grainFactor: Double,
    val amounts: Map<String, Double?>,
)

/** Adapts quantities to another volume and, for grain, to another efficiency. */
class ScalingCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<ScaleInput, ScaleResult> {

    override val methodName: String = "Mise à l'échelle proportionnelle"

    override fun calculate(input: ScaleInput): CalculationResult<ScaleResult> {
        val check = InputCheck()
        val from = check.number(input.fromVolume?.liters, "scaling.fromVolume", "volume actuel", Rule.POSITIVE)
        val to = check.number(input.toVolume?.liters, "scaling.toVolume", "nouveau volume", Rule.POSITIVE)
        var efficiencyFactor: Double? = 1.0
        if (input.fromEfficiencyPercent != null || input.toEfficiencyPercent != null) {
            val old = check.sourced(
                input.fromEfficiencyPercent, "scaling.fromEfficiency", "rendement actuel", Rule.POSITIVE_PERCENT,
            )
            val new = check.sourced(
                input.toEfficiencyPercent, "scaling.toEfficiency", "nouveau rendement", Rule.POSITIVE_PERCENT,
            )
            efficiencyFactor = if (old != null && new != null) old / new else null
        }
        input.items.filter { it.amount != null && !Rule.NON_NEGATIVE.accepts(it.amount) }.forEach {
            check.invalid("scaling.amount.${it.id}", "Quantité invalide pour « ${it.name} ».")
        }
        return check.result {
            val volumeFactor = checkNotNull(to) / checkNotNull(from)
            val grainFactor = volumeFactor * checkNotNull(efficiencyFactor)
            val amounts = input.items.associate { item ->
                item.id to item.amount?.times(if (item.followsEfficiency) grainFactor else volumeFactor)
            }
            CalculationResult.Computed(
                ScaleResult(volumeFactor, grainFactor, amounts),
                Explanation(
                    title = "Mise à l'échelle",
                    formula = "quantité × nouveau volume ÷ volume actuel ; pour le grain, × rendement actuel ÷ nouveau",
                    steps = listOf(
                        "Facteur de volume : ${formatter.number(volumeFactor, maxDecimals = 3)}",
                        "Facteur des céréales : ${formatter.number(grainFactor, maxDecimals = 3)}",
                    ),
                    assumptions = listOf("Mêmes ingrédients, mêmes lots et même procédé."),
                    limitations = listOf(
                        "L'utilisation des houblons et les pertes ne sont pas proportionnelles : recalculez les IBU.",
                        "Les quantités non définies restent non définies.",
                    ),
                    references = check.sources,
                ),
            )
        }
    }
}
