package dev.thotaupiqueur.brewos.domain.recipe

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.calculation.ScaleInput
import dev.thotaupiqueur.brewos.core.calculation.ScaleItem
import dev.thotaupiqueur.brewos.core.calculation.ScaleResult
import dev.thotaupiqueur.brewos.core.calculation.ScalingCalculator
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import java.time.Instant

/** Adapts a recipe to another fermenter volume. The original recipe is never modified. */
object RecipeScaling {
    fun compute(
        recipe: Recipe,
        catalog: Catalog,
        newFermenterLiters: Double?,
        fromEfficiency: SourcedValue? = null,
        toEfficiency: SourcedValue? = null,
        formatter: QuantityFormatter = QuantityFormatter(),
    ): CalculationResult<ScaleResult> {
        val grainIds = grains(recipe, catalog).map { it.id }.toSet()
        return ScalingCalculator(formatter).calculate(
            ScaleInput(
                items = recipe.ingredients.map { ScaleItem(it.id, it.name, it.amount, it.id in grainIds) },
                fromVolume = recipe.fermenterVolumeLiters?.let(Volume::liters),
                toVolume = newFermenterLiters?.let(Volume::liters),
                fromEfficiencyPercent = fromEfficiency,
                toEfficiencyPercent = toEfficiency,
            ),
        )
    }

    /** A new recipe with the scaled amounts and volumes. */
    fun apply(
        recipe: Recipe,
        result: ScaleResult,
        newFermenterLiters: Double,
        now: Instant,
        newId: () -> String,
    ): Recipe {
        val scaled = recipe.copy(ingredients = recipe.ingredients.map { it.copy(amount = result.amounts[it.id]) })
        val label = QuantityFormatter().number(newFermenterLiters, maxDecimals = 1)
        return scaled.duplicated(now, newId).copy(
            name = "${recipe.name} ($label L)",
            fermenterVolumeLiters = newFermenterLiters,
            packagedVolumeLiters = recipe.packagedVolumeLiters?.times(result.volumeFactor),
        )
    }
}
