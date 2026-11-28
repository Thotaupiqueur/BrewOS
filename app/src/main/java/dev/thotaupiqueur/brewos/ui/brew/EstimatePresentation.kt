package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.calculation.Explanation
import dev.thotaupiqueur.brewos.core.calculation.PhEstimator
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.domain.recipe.Estimate
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimates

/** One estimate ready to be shown: a value, or the reasons why there is none. */
data class EstimateCard(
    val title: String,
    val value: String? = null,
    val missing: List<String> = emptyList(),
    val invalid: List<String> = emptyList(),
    val explanation: Explanation? = null,
)

fun <T> estimateCard(title: String, estimate: Estimate<T>, value: (T) -> String): EstimateCard = when (estimate) {
    is Estimate.Invalid -> EstimateCard(title, invalid = estimate.issues.map { it.message })
    is Estimate.Result -> calculationCard(title, estimate.result, value)
}

fun <T> calculationCard(title: String, result: CalculationResult<T>, value: (T) -> String): EstimateCard =
    when (result) {
        is CalculationResult.Computed ->
            EstimateCard(title, value(result.value), explanation = result.explanation)
        is CalculationResult.NonCalculable ->
            EstimateCard(title, missing = result.missing.map { it.label }.distinct())
    }

fun estimateCards(estimates: RecipeEstimates, formatter: QuantityFormatter): List<EstimateCard> {
    fun gravity(value: Gravity) = formatter.gravity(value)
    return listOf(
        estimateCard("Volumes d'eau", estimates.volumes) {
            "Eau : ${formatter.volume(it.totalWater)} · avant ébullition : ${formatter.volume(it.preBoil)}"
        },
        estimateCard("Densité initiale", estimates.originalGravity) { gravity(it.originalGravity) },
        estimateCard("Densité finale", estimates.finalGravity) {
            if (it.low == it.high) gravity(it.low) else "${gravity(it.low)} à ${gravity(it.high)}"
        },
        estimateCard("Alcool", estimates.alcohol) { formatter.numberRange(it, "% vol", maxDecimals = 1) },
        estimateCard("Amertume", estimates.bitterness) { "${formatter.number(it.total, maxDecimals = 0)} IBU" },
        estimateCard("Couleur", estimates.color) { formatter.color(it.color) },
        estimateCard("Levure : dose du fabricant", estimates.yeastManufacturer) {
            formatter.numberRange(it, "g", maxDecimals = 1)
        },
        estimateCard("Levure : dose selon la densité", estimates.yeast) {
            formatter.numberRange(it.grams, "g", maxDecimals = 1) + if (it.surcharged) " (majorée)" else ""
        },
        estimateCard("Levure : taux d'ensemencement (étiquette)", estimates.yeastPitchRate) {
            "${formatter.number(it, maxDecimals = 2)} million de cellules/mL/°P"
        },
        estimateCard("Pression de carbonatation forcée", estimates.forcedCarbonation) {
            formatter.pressure(it, showsReference = true)
        },
        estimateCard("Sucre de resucrage", estimates.priming) {
            formatter.measure(it.sucroseGrams, "g", maxDecimals = 0) + " de saccharose"
        },
        phCard(),
    )
}

/** The mash pH is refused, in the same form as the other results. */
fun phCard(): EstimateCard = calculationCard("pH d'empâtage", PhEstimator().calculate(Unit)) { "" }
