package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.calculation.AbvCalculator
import dev.thotaupiqueur.brewos.core.calculation.AbvInput
import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.progress.initialSettings
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimator
import dev.thotaupiqueur.brewos.domain.recipe.RecipeTargets

/** Where a key value of a recipe comes from. Neither is a measurement. */
enum class VitalBasis {
    /** Computed by BrewOS from the sourced values of the recipe and its equipment. */
    ESTIMATED,

    /** Derived from the goals typed by the brewer (target gravities). */
    TARGET,
}

data class Vital(val text: String, val basis: VitalBasis)

/**
 * What a recipe card shows first. A null value is not computed: the card says so and never shows
 * a default. The colour is the only input of the swatch.
 */
data class RecipeVitals(
    val alcohol: Vital?,
    val bitterness: Vital?,
    val color: BeerColor?,
    val colorText: String?,
    val volume: String?,
) {
    companion object {
        val NONE = RecipeVitals(null, null, null, null, null)
    }
}

/**
 * Key values of [recipe], from the same estimator as « Calculs et brassage », with the brewer's
 * settings for this recipe (or the defaults of A-046). [catalog] and [brewing] are null while they
 * are not read: the values that need them are then left out.
 *
 * The alcohol falls back on the target gravities, marked as such; the bitterness and the colour
 * have no target in a recipe and stay absent.
 */
fun recipeVitals(
    recipe: Recipe,
    catalog: Catalog?,
    brewing: BrewingData?,
    formatter: QuantityFormatter,
): RecipeVitals {
    val volume = recipe.packagedVolumeLiters?.let { formatter.volume(Volume.liters(it)) }
    val target = targetAlcohol(recipe.targets, formatter)?.let { Vital(abvText(it, formatter), VitalBasis.TARGET) }
    if (catalog == null) return RecipeVitals(target, null, null, null, volume)

    val settings = brewing?.let { initialSettings(recipe.id, it) } ?: RecipeBrewSettings(recipe.id)
    val equipment = brewing?.equipment?.find { it.id == settings.equipmentId }
    val estimates = RecipeEstimator(formatter).estimate(recipe, catalog, equipment, settings)
    val alcohol = estimates.alcohol.valueOrNull
        ?.takeIf { it.isValid }
        ?.let { Vital(abvText(it, formatter), VitalBasis.ESTIMATED) }
    val bitterness = estimates.bitterness.valueOrNull
        ?.let { Vital("${formatter.number(it.total, maxDecimals = 0)} IBU", VitalBasis.ESTIMATED) }
    val color = estimates.color.valueOrNull?.color?.takeIf { it.ebc.isFinite() }
    return RecipeVitals(
        alcohol = alcohol ?: target,
        bitterness = bitterness,
        color = color,
        colorText = color?.let(formatter::color),
        volume = volume,
    )
}

private fun abvText(range: ValueRange, formatter: QuantityFormatter): String =
    formatter.numberRange(range, "%", maxDecimals = 1)

/** Alcohol between the target gravities, with the usual formula; null when a target is missing or impossible. */
internal fun targetAlcohol(targets: RecipeTargets, formatter: QuantityFormatter): ValueRange? {
    val og = targets.originalGravity ?: return null
    val low = targets.finalGravityMin ?: targets.finalGravityMax ?: return null
    val high = targets.finalGravityMax ?: targets.finalGravityMin ?: return null
    return try {
        val result = AbvCalculator(formatter).calculate(
            AbvInput(Gravity.specificGravity(og), Gravity.specificGravity(low), Gravity.specificGravity(high)),
        )
        (result as? CalculationResult.Computed)?.value?.takeIf { it.isValid }
    } catch (error: InvalidInputException) {
        null
    } catch (error: IllegalArgumentException) {
        null
    }
}
