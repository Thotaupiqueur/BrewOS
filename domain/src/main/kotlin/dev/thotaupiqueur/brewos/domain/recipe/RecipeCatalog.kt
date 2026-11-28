package dev.thotaupiqueur.brewos.domain.recipe

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.calculation.GrainBillCalculator
import dev.thotaupiqueur.brewos.core.calculation.GrainBillInput
import dev.thotaupiqueur.brewos.core.calculation.GrainBillLine
import dev.thotaupiqueur.brewos.core.calculation.GrainBillSummary
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogEntry
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory

/** The catalogue entry a line refers to, only if it is of the same kind as the line. */
fun Catalog.entryFor(line: RecipeIngredient): CatalogEntry? {
    val id = line.catalogId ?: return null
    return when (line.kind) {
        IngredientKind.MALT -> malt(id)
        IngredientKind.HOP -> hop(id)
        IngredientKind.YEAST -> yeast(id)
        IngredientKind.ADDITIVE -> additive(id)
    }
}

internal fun Catalog.maltCategoryOf(line: RecipeIngredient): MaltCategory? = line.catalogId?.let { malt(it) }?.category

/**
 * Grain bill of a recipe. Hulls are left out. A line without a mass makes the whole result not
 * calculable: shares computed on the other lines alone would be wrong.
 */
object RecipeGrainBill {
    fun lines(recipe: Recipe, catalog: Catalog): List<RecipeIngredient> =
        recipe.ingredientsOf(IngredientKind.MALT).filter { catalog.maltCategoryOf(it) != MaltCategory.HULLS }

    /**
     * The amount per litre refers to the packaged volume, when it is defined.
     *
     * @throws dev.thotaupiqueur.brewos.core.validation.InvalidInputException on an invalid mass.
     */
    fun calculate(
        recipe: Recipe,
        catalog: Catalog,
        formatter: QuantityFormatter,
    ): CalculationResult<GrainBillSummary> = GrainBillCalculator(formatter).calculate(
        GrainBillInput(
            lines = lines(recipe, catalog).map { GrainBillLine(it.id, it.name, it.mass) },
            finalVolume = recipe.packagedVolumeLiters?.takeIf { it > 0 }?.let(Volume::liters),
        ),
    )
}
