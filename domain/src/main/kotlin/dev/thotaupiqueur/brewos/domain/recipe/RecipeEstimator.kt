package dev.thotaupiqueur.brewos.domain.recipe

import dev.thotaupiqueur.brewos.core.calculation.AbvCalculator
import dev.thotaupiqueur.brewos.core.calculation.AbvInput
import dev.thotaupiqueur.brewos.core.calculation.BitternessEstimate
import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.calculation.ColorCalculator
import dev.thotaupiqueur.brewos.core.calculation.ColorEstimate
import dev.thotaupiqueur.brewos.core.calculation.ColorGrain
import dev.thotaupiqueur.brewos.core.calculation.ColorInput
import dev.thotaupiqueur.brewos.core.calculation.Fermentable
import dev.thotaupiqueur.brewos.core.calculation.FinalGravityCalculator
import dev.thotaupiqueur.brewos.core.calculation.FinalGravityInput
import dev.thotaupiqueur.brewos.core.calculation.ForcedCarbonationCalculator
import dev.thotaupiqueur.brewos.core.calculation.ForcedCarbonationInput
import dev.thotaupiqueur.brewos.core.calculation.GravityCalculator
import dev.thotaupiqueur.brewos.core.calculation.GravityEstimate
import dev.thotaupiqueur.brewos.core.calculation.GravityInput
import dev.thotaupiqueur.brewos.core.calculation.GravityRange
import dev.thotaupiqueur.brewos.core.calculation.HopAddition
import dev.thotaupiqueur.brewos.core.calculation.HopUse
import dev.thotaupiqueur.brewos.core.calculation.IbuCalculator
import dev.thotaupiqueur.brewos.core.calculation.IbuInput
import dev.thotaupiqueur.brewos.core.calculation.MissingInput
import dev.thotaupiqueur.brewos.core.calculation.Priming
import dev.thotaupiqueur.brewos.core.calculation.PrimingCalculator
import dev.thotaupiqueur.brewos.core.calculation.PrimingInput
import dev.thotaupiqueur.brewos.core.calculation.SaltAddition
import dev.thotaupiqueur.brewos.core.calculation.WaterVolumeCalculator
import dev.thotaupiqueur.brewos.core.calculation.WaterVolumeInput
import dev.thotaupiqueur.brewos.core.calculation.WaterVolumes
import dev.thotaupiqueur.brewos.core.calculation.YeastDose
import dev.thotaupiqueur.brewos.core.calculation.YeastDoseCalculator
import dev.thotaupiqueur.brewos.core.calculation.YeastDoseInput
import dev.thotaupiqueur.brewos.core.calculation.YeastPitchCalculator
import dev.thotaupiqueur.brewos.core.calculation.YeastPitchInput
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedRange
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Pressure
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogEntry
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.equipment.BrewTechnique
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile

/** Choices attached to a recipe for its calculations. Nothing here has a default value. */
data class RecipeBrewSettings(
    val recipeId: String,
    val equipmentId: String? = null,
    val yeastSurcharge: SourcedValue? = null,
    val targetCo2Volumes: Double? = null,
    val carbonationTemperatureC: Double? = null,
    val waterProfileId: String? = null,
    val salts: List<SaltAddition> = emptyList(),
    val saltWaterLiters: Double? = null,
)

/** One estimate: a calculation result, or the list of invalid values that prevented it. */
sealed interface Estimate<out T> {
    data class Result<T>(val result: CalculationResult<T>) : Estimate<T>

    data class Invalid(val issues: List<ValidationIssue>) : Estimate<Nothing>

    /** The computed value, or null. */
    val valueOrNull: T?
        get() = ((this as? Result<T>)?.result as? CalculationResult.Computed<T>)?.value
}

data class RecipeEstimates(
    val volumes: Estimate<WaterVolumes>,
    val originalGravity: Estimate<GravityEstimate>,
    val finalGravity: Estimate<GravityRange>,
    val alcohol: Estimate<ValueRange>,
    val bitterness: Estimate<BitternessEstimate>,
    val color: Estimate<ColorEstimate>,
    /** The manufacturer's amount, before any adjustment for gravity. */
    val yeastManufacturer: Estimate<ValueRange>,
    val yeast: Estimate<YeastDose>,
    /** Million cells per mL and per °P, from the label of the packages (A-044). */
    val yeastPitchRate: Estimate<Double>,
    val forcedCarbonation: Estimate<Pressure>,
    val priming: Estimate<Priming>,
    /** Average boil gravity used for the bitterness, when it could be derived. */
    val boilGravity: Gravity?,
    val warnings: List<ValidationIssue>,
)

/**
 * Gathers the inputs of a recipe and runs the calculators of `:core`. It contains no brewing formula
 * of its own, apart from the conservation of extract that gives the average boil gravity.
 */
class RecipeEstimator(private val formatter: QuantityFormatter = QuantityFormatter()) {

    fun estimate(
        recipe: Recipe,
        catalog: Catalog,
        equipment: EquipmentProfile?,
        settings: RecipeBrewSettings,
    ): RecipeEstimates {
        val fermenter = recipe.fermenterVolumeLiters?.let(Volume::liters)
        val packaged = recipe.packagedVolumeLiters?.let(Volume::liters)
        fun field(field: EquipmentField): SourcedValue? = equipment?.values?.get(field)

        val volumes = safely {
            WaterVolumeCalculator(formatter).calculate(
                WaterVolumeInput(
                    fermenterVolume = fermenter,
                    grainMass = totalMass(recipe.ingredientsOf(IngredientKind.MALT)),
                    boilMinutes = recipe.process.boilDurationMinutes,
                    kettleHopMass = kettleHopMass(recipe),
                    evaporationLitersPerHour = field(EquipmentField.EVAPORATION_LITERS_PER_HOUR),
                    coolingShrinkagePercent = field(EquipmentField.COOLING_SHRINKAGE_PERCENT),
                    kettleLossLiters = field(EquipmentField.KETTLE_LOSS_LITERS),
                    grainAbsorptionLitersPerKg = field(EquipmentField.GRAIN_ABSORPTION_LITERS_PER_KG),
                    mashLossLiters = field(EquipmentField.MASH_LOSS_LITERS),
                    hopAbsorptionLitersPerKg = field(EquipmentField.HOP_ABSORPTION_LITERS_PER_KG),
                    fermenterLossLiters = field(EquipmentField.FERMENTER_LOSS_LITERS),
                ),
            )
        }
        val gravity = safely {
            GravityCalculator(formatter).calculate(
                GravityInput(
                    fermentables(recipe, catalog),
                    field(EquipmentField.EFFICIENCY_PERCENT),
                    fermenter,
                ),
            )
        }
        val og = gravity.valueOrNull?.originalGravity

        val yeastLine = recipe.ingredientsOf(IngredientKind.YEAST).singleOrNull()
        val finalGravity = safely {
            if (yeastLine == null) {
                singleYeastMissing()
            } else {
                FinalGravityCalculator(formatter)
                    .calculate(FinalGravityInput(og, attenuation(yeastLine, catalog)))
                    .withUpstream("finalGravity.originalGravity", gravity)
            }
        }
        val fg = finalGravity.valueOrNull
        val alcohol = safely {
            AbvCalculator(formatter).calculate(AbvInput(og, fg?.low, fg?.high))
                .withUpstream("abv.originalGravity", gravity)
                .withUpstream("abv.finalGravity", finalGravity)
        }

        val boilGravity = boilGravity(og, volumes.valueOrNull)
        val bitterness = safely {
            IbuCalculator(formatter)
                .calculate(IbuInput(hops(recipe), packaged, boilGravity))
                .withUpstream("ibu.boilGravity", gravity, volumes)
        }
        val color = safely {
            ColorCalculator(formatter).calculate(
                ColorInput(
                    grains(recipe, catalog).map {
                        ColorGrain(it.id, it.name, it.mass, it.sourced(it.colorEbc))
                    },
                    fermenter,
                ),
            )
        }

        val dose = yeastLine?.let { catalogRange(it, catalog) { entry -> catalog.yeast(entry.id)?.dosageGramsPerHectoliter } }
        val yeastCalculator = YeastDoseCalculator(formatter)
        val manufacturer = safely {
            if (yeastLine == null) singleYeastMissing() else yeastCalculator.manufacturerDose(fermenter, dose)
        }
        val yeast = safely {
            if (yeastLine == null) {
                singleYeastMissing()
            } else {
                yeastCalculator.calculate(YeastDoseInput(fermenter, dose, og, settings.yeastSurcharge))
                    .withUpstream("yeast.originalGravity", gravity)
            }
        }

        val temperature = settings.carbonationTemperatureC?.let(Temperature::celsius)
        return RecipeEstimates(
            volumes = volumes,
            originalGravity = gravity,
            finalGravity = finalGravity,
            alcohol = alcohol,
            bitterness = bitterness,
            color = color,
            yeastManufacturer = manufacturer,
            yeast = yeast,
            yeastPitchRate = safely {
                if (yeastLine == null) {
                    singleYeastMissing()
                } else {
                    YeastPitchCalculator(formatter).calculate(
                        YeastPitchInput(
                            yeastLine.packageCount,
                            yeastLine.sourced(yeastLine.cellsPerPackageBillions),
                            fermenter,
                            og,
                        ),
                    ).withUpstream("yeast.originalGravity", gravity)
                }
            },
            forcedCarbonation = safely {
                ForcedCarbonationCalculator(formatter)
                    .calculate(ForcedCarbonationInput(temperature, settings.targetCo2Volumes))
            },
            priming = safely {
                PrimingCalculator(formatter)
                    .calculate(PrimingInput(temperature, settings.targetCo2Volumes, packaged))
            },
            boilGravity = boilGravity,
            warnings = warnings(recipe, equipment, volumes.valueOrNull),
        )
    }

    private fun boilGravity(og: Gravity?, volumes: WaterVolumes?): Gravity? {
        if (og == null || volumes == null || volumes.preBoil.liters <= 0) return null
        // The same extract is in a larger volume before the boil.
        val before = og.points * (volumes.hotPostBoil / volumes.preBoil)
        return Gravity.points((before + og.points) / 2)
    }

    private fun warnings(
        recipe: Recipe,
        equipment: EquipmentProfile?,
        volumes: WaterVolumes?,
    ): List<ValidationIssue> {
        if (equipment == null) return emptyList()
        val warnings = mutableListOf<ValidationIssue>()
        fun capacity(field: EquipmentField): Double? =
            equipment.values[field]?.takeIf { it.citedSource != null }?.value

        val kettle = capacity(EquipmentField.KETTLE_USABLE_VOLUME_LITERS)
        if (kettle != null && volumes != null) {
            // In a bag-in-the-kettle brew, all the water goes into the kettle at once.
            val fullVolume = equipment.technique == BrewTechnique.BIAB
            val needed = if (fullVolume) volumes.totalWater else volumes.preBoil
            if (needed.liters > kettle) {
                warnings.add(
                    ValidationIssue(
                        "equipment.kettle.capacity",
                        ValidationSeverity.WARNING,
                        "${if (fullVolume) "L'eau totale" else "Le volume avant ébullition"} " +
                            "(${formatter.volume(needed)}) dépasse le volume utilisable de la cuve " +
                            "(${formatter.volume(Volume.liters(kettle))}).",
                        detail = "Le volume occupé par le grain n'est pas compté.",
                    ),
                )
            }
        }
        val fermenterCapacity = capacity(EquipmentField.FERMENTER_USABLE_VOLUME_LITERS)
        val fermenter = recipe.fermenterVolumeLiters
        if (fermenterCapacity != null && fermenter != null && fermenter > fermenterCapacity) {
            warnings.add(
                ValidationIssue(
                    "equipment.fermenter.capacity",
                    ValidationSeverity.WARNING,
                    "Le volume en fermenteur dépasse le volume utilisable du fermenteur.",
                ),
            )
        }
        return warnings
    }

    /** Grams of the hops that soak up wort in the kettle; null when one of them has no mass. */
    private fun kettleHopMass(recipe: Recipe): Mass? = totalMassOrZero(
        recipe.ingredientsOf(IngredientKind.HOP).filter {
            it.stage in setOf(IngredientStage.FIRST_WORT, IngredientStage.BOIL, IngredientStage.WHIRLPOOL)
        },
    )

    private fun totalMass(lines: List<RecipeIngredient>): Mass? =
        if (lines.isEmpty()) null else totalMassOrZero(lines)

    private fun totalMassOrZero(lines: List<RecipeIngredient>): Mass? {
        if (lines.any { it.mass == null }) return null
        return lines.fold(Mass.ZERO) { sum, line -> sum + checkNotNull(line.mass) }
    }

    private fun hops(recipe: Recipe): List<HopAddition> = recipe.ingredientsOf(IngredientKind.HOP).map {
        val use = when (it.stage) {
            IngredientStage.BOIL -> HopUse.BOIL
            IngredientStage.WHIRLPOOL -> HopUse.WHIRLPOOL
            IngredientStage.DRY_HOP, IngredientStage.FERMENTATION, IngredientStage.PACKAGING -> HopUse.COLD
            IngredientStage.MASH, IngredientStage.FIRST_WORT -> HopUse.UNMODELLED
        }
        HopAddition(it.id, it.name, use, it.mass, it.sourced(it.alphaAcidPercent), it.timingMinutes, it.temperatureC)
    }

    /** The attenuation typed on the line, otherwise the range of the catalogue entry. */
    private fun attenuation(line: RecipeIngredient, catalog: Catalog): SourcedRange? {
        val typed = line.attenuationPercent
        if (typed != null) return SourcedRange(ValueRange.exactly(typed), line.lineSource())
        return catalogRange(line, catalog) { entry -> catalog.yeast(entry.id)?.apparentAttenuationPercent }
    }

    private fun catalogRange(
        line: RecipeIngredient,
        catalog: Catalog,
        range: (CatalogEntry) -> ValueRange?,
    ): SourcedRange? {
        val entry = catalog.entryFor(line) ?: return null
        val value = range(entry) ?: return null
        val sources = catalog.sourcesFor(entry)
        if (sources.isEmpty()) return SourcedRange(value, null)
        val summary = catalog.provenanceOf(entry)
        return SourcedRange(
            value,
            DataSource(
                title = sources.joinToString(" ; ") { it.title },
                reliability = summary.reliability,
                url = sources.firstNotNullOfOrNull { it.url },
                verifiedOn = summary.verifiedOn,
            ),
        )
    }

    private fun singleYeastMissing(): CalculationResult<Nothing> = CalculationResult.NonCalculable(
        listOf(MissingInput("yeast.single", "une seule ligne de levure dans la recette")),
    )

    private inline fun <T> safely(calculation: () -> CalculationResult<T>): Estimate<T> = try {
        Estimate.Result(calculation())
    } catch (error: InvalidInputException) {
        Estimate.Invalid(error.issues)
    }

    /**
     * Replaces a missing derived input ([key]) by what is missing to compute it, so the user sees
     * the values to fill in rather than the name of an intermediate result.
     */
    private fun <T> CalculationResult<T>.withUpstream(
        key: String,
        vararg upstream: Estimate<*>,
    ): CalculationResult<T> {
        if (this !is CalculationResult.NonCalculable || missing.none { it.key == key }) return this
        val causes = upstream.flatMap {
            val result = (it as? Estimate.Result<*>)?.result as? CalculationResult.NonCalculable
            result?.missing.orEmpty()
        }
        if (causes.isEmpty()) return this
        return CalculationResult.NonCalculable(
            missing.flatMap { if (it.key == key) causes else listOf(it) }.distinct(),
        )
    }
}

/** The origin typed on a line, as a source; null without one. */
internal fun RecipeIngredient.lineSource(): DataSource? = propertiesSource
    ?.takeIf { it.isNotBlank() }
    ?.let { DataSource("$name : $it", Reliability.USER_ENTERED) }

internal fun RecipeIngredient.sourced(value: Double?): SourcedValue? =
    value?.let { SourcedValue(it, lineSource()) }

/** Malt lines that give extract and colour: every one except hulls. */
internal fun grains(recipe: Recipe, catalog: Catalog): List<RecipeIngredient> =
    recipe.ingredientsOf(IngredientKind.MALT).filter { catalog.maltCategoryOf(it) != MaltCategory.HULLS }

internal fun fermentables(recipe: Recipe, catalog: Catalog): List<Fermentable> = grains(recipe, catalog).map {
    Fermentable(it.id, it.name, it.mass, it.sourced(it.extractDryBasisPercent), it.sourced(it.moisturePercent))
}
