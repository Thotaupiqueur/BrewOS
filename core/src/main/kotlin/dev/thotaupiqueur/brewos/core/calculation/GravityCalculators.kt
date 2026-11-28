package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.measurement.ReadingKind
import dev.thotaupiqueur.brewos.core.provenance.SourcedRange
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.units.Volume

/** One fermentable, with the values of the lot that was actually bought. */
data class Fermentable(
    val id: String,
    val name: String,
    val mass: Mass?,
    /** Laboratory extract, fine grind, dry basis. */
    val extractDryBasisPercent: SourcedValue?,
    val moisturePercent: SourcedValue?,
)

data class GravityInput(
    val fermentables: List<Fermentable>,
    /** Efficiency into the fermenter, relative to the as-is laboratory extract. */
    val efficiencyPercent: SourcedValue?,
    /** Wort volume in the fermenter. */
    val volume: Volume?,
)

data class GravityEstimate(
    val originalGravity: Gravity,
    /** Gravity points times litres at 100 % efficiency; used to measure the actual efficiency. */
    val potentialPointLiters: Double,
)

/** Original gravity from the extract of each fermentable. */
class GravityCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<GravityInput, GravityEstimate> {

    override val methodName: String = "Densité par points d'extrait"

    /**
     * Gravity points times litres that [fermentables] would give at 100 % efficiency. It needs
     * neither the efficiency nor the volume.
     */
    fun potentialPointLiters(fermentables: List<Fermentable>): CalculationResult<Double> {
        val whole = SourcedValue(100.0, BrewingReferences.PALMER_EXTRACT)
        return when (val result = calculate(GravityInput(fermentables, whole, Volume.liters(1.0)))) {
            is CalculationResult.Computed ->
                CalculationResult.Computed(result.value.potentialPointLiters, result.explanation)
            is CalculationResult.NonCalculable -> result
        }
    }

    override fun calculate(input: GravityInput): CalculationResult<GravityEstimate> {
        val check = InputCheck()
        if (input.fermentables.isEmpty()) check.missing("gravity.fermentables", "céréales")
        val lines = input.fermentables.map { line ->
            val mass = check.number(
                line.mass?.kilograms, "gravity.mass.${line.id}", "masse de « ${line.name} »", Rule.NON_NEGATIVE,
            )
            val extract = check.sourced(
                line.extractDryBasisPercent, "gravity.extract.${line.id}",
                "extrait sur sec de « ${line.name} »", Rule.POSITIVE_PERCENT,
            )
            val moisture = check.sourced(
                line.moisturePercent, "gravity.moisture.${line.id}",
                "humidité de « ${line.name} »", Rule.PERCENT,
            )
            if (mass == null || extract == null || moisture == null) {
                null
            } else {
                Triple(line.name, mass, extract / 100 * (1 - moisture / 100))
            }
        }
        val efficiency = check.sourced(
            input.efficiencyPercent, "gravity.efficiency", "rendement jusqu'au fermenteur", Rule.POSITIVE_PERCENT,
        )
        val volume = check.number(input.volume?.liters, "gravity.volume", "volume en fermenteur", Rule.POSITIVE)

        return check.result {
            val potential = lines.filterNotNull().sumOf { (_, mass, asIs) -> mass * asIs * SUCROSE_POINT_LITERS_PER_KG }
            val actualEfficiency = checkNotNull(efficiency)
            val actualVolume = checkNotNull(volume)
            val points = potential * actualEfficiency / 100 / actualVolume
            val gravity = Gravity.points(points)
            check.use(BrewingReferences.PALMER_EXTRACT)
            CalculationResult.Computed(
                GravityEstimate(gravity, potential),
                Explanation(
                    title = "Densité initiale",
                    formula = "points = Σ(masse × extrait sur sec × (1 − humidité) × " +
                        "${formatter.number(SUCROSE_POINT_LITERS_PER_KG, maxDecimals = 1)}) × rendement ÷ volume",
                    inputs = listOf(
                        ExplainedInput("Rendement", formatter.percent(actualEfficiency)),
                        ExplainedInput("Volume en fermenteur", formatter.volume(Volume.liters(actualVolume))),
                    ),
                    steps = lines.filterNotNull().map { (name, mass, asIs) ->
                        "$name : ${formatter.mass(Mass.kilograms(mass))} à ${formatter.percent(asIs * 100)} " +
                            "d'extrait tel quel"
                    } + "DI = ${formatter.gravity(gravity)}",
                    assumptions = listOf(
                        "Le rendement est défini par rapport à l'extrait tel quel (extrait sur sec corrigé de " +
                            "l'humidité), jusqu'au fermenteur.",
                        "Tout fermentescible passe par ce même rendement.",
                    ),
                    limitations = listOf(
                        "Estimation théorique : seule une mesure au densimètre donne la densité réelle.",
                    ),
                    references = check.sources,
                ),
            )
        }
    }

    companion object {
        /**
         * 46 points per pound per US gallon (sucrose), converted to points times litres per kilogram.
         */
        const val SUCROSE_POINT_LITERS_PER_KG =
            46.0 * Volume.LITERS_PER_US_GALLON / Mass.KILOGRAMS_PER_POUND
    }
}

data class FinalGravityInput(
    val originalGravity: Gravity?,
    /** Apparent attenuation, in percent: both bounds are needed. */
    val attenuationPercent: SourcedRange?,
)

/** [low] is reached with the highest attenuation. */
data class GravityRange(val low: Gravity, val high: Gravity)

class FinalGravityCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<FinalGravityInput, GravityRange> {

    override val methodName: String = "Atténuation apparente"

    override fun calculate(input: FinalGravityInput): CalculationResult<GravityRange> {
        val check = InputCheck()
        val og = check.number(
            input.originalGravity?.specificGravity, "finalGravity.originalGravity", "densité initiale", Rule.POSITIVE,
        )
        val bounds = check.bounds(input.attenuationPercent, "finalGravity.attenuation", "atténuation apparente", Rule.PERCENT)
        return check.result {
            val points = (checkNotNull(og) - 1) * 1000
            val (low, high) = checkNotNull(bounds)
            val range = GravityRange(
                Gravity.points(points * (1 - high / 100)),
                Gravity.points(points * (1 - low / 100)),
            )
            CalculationResult.Computed(
                range,
                Explanation(
                    title = "Densité finale",
                    formula = "points finaux = points initiaux × (1 − atténuation apparente)",
                    inputs = listOf(
                        ExplainedInput(
                            "Densité initiale", formatter.gravity(Gravity.specificGravity(og)),
                            kind = ReadingKind.CALCULATED,
                        ),
                        ExplainedInput("Atténuation", formatter.numberRange(ValueRange(low, high), "%")),
                    ),
                    steps = listOf("DF entre ${formatter.gravity(range.low)} et ${formatter.gravity(range.high)}"),
                    assumptions = listOf("La levure atteint l'atténuation annoncée."),
                    limitations = listOf(
                        "L'atténuation réelle dépend du moût, de l'empâtage et de la conduite de la fermentation.",
                    ),
                    references = check.sources,
                ),
            )
        }
    }
}

/** Both bounds of a sourced range; a single bound is never used as a value. */
internal fun InputCheck.bounds(
    value: SourcedRange?,
    key: String,
    label: String,
    rule: Rule,
): Pair<Double, Double>? {
    if (value == null) {
        missing(key, label)
        return null
    }
    val low = value.range.min
    val high = value.range.max
    if (low == null) missing("$key.min", "minimum de « $label »")
    if (high == null) missing("$key.max", "maximum de « $label »")
    if (low == null || high == null) return null
    if (!rule.accepts(low) || !rule.accepts(high) || low > high) {
        invalid(key, "$label : plage invalide, ${rule.requirement} est attendu.")
        return null
    }
    val source = value.citedSource
    if (source == null) {
        missing("$key.source", "source de la valeur « $label »")
        return null
    }
    use(source)
    return low to high
}

data class AbvInput(
    val originalGravity: Gravity?,
    /** Lowest and highest final gravity; equal for a single measurement. */
    val finalGravityLow: Gravity?,
    val finalGravityHigh: Gravity?,
)

/** Alcohol by volume, in percent, as a range ([ValueRange.min] equals max for one measurement). */
class AbvCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<AbvInput, ValueRange> {

    override val methodName: String = "Formule usuelle × 131,25"

    override fun calculate(input: AbvInput): CalculationResult<ValueRange> {
        val check = InputCheck()
        val og = check.number(
            input.originalGravity?.specificGravity, "abv.originalGravity", "densité initiale", Rule.POSITIVE,
        )
        val low = input.finalGravityLow?.specificGravity
        val high = input.finalGravityHigh?.specificGravity
        if (low == null || high == null) {
            check.missing("abv.finalGravity", "densité finale")
        } else {
            if (listOf(low, high).any { !Rule.POSITIVE.accepts(it) } || low > high) {
                check.invalid("abv.finalGravity", "Densité finale invalide.")
            } else if (og != null && high > og) {
                check.invalid("abv.finalGravity", "La densité finale ne peut pas dépasser la densité initiale.")
            }
        }
        return check.result {
            val start = checkNotNull(og)
            val abv = ValueRange(
                (start - checkNotNull(high)) * FACTOR,
                (start - checkNotNull(low)) * FACTOR,
            )
            CalculationResult.Computed(
                abv,
                Explanation(
                    title = "Alcool",
                    formula = "ABV (%) = (DI − DF) × 131,25",
                    steps = listOf("Alcool : ${formatter.numberRange(abv, "% vol", maxDecimals = 1)}"),
                    assumptions = listOf("Densités corrigées de la température de lecture."),
                    limitations = listOf(
                        "Approximation : l'écart avec les méthodes plus précises grandit pour les bières fortes.",
                        "Ne compte pas l'alcool produit par un resucrage.",
                    ),
                    references = listOf(BrewingReferences.ABV_STANDARD),
                ),
            )
        }
    }

    private companion object {
        const val FACTOR = 131.25
    }
}
