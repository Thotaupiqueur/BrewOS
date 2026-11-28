package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Volume
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class YeastPitchInput(
    val packageCount: Int?,
    /** Cells per package at manufacture, as printed on the package, in billions: a lot value with its source. */
    val cellsPerPackageBillions: SourcedValue?,
    val volume: Volume?,
    val originalGravity: Gravity?,
)

/**
 * Cells pitched, from the package label only. The pitch rate is its definition (million cells per mL
 * and per degree Plato): no target rate, viability loss or starter growth is modelled, for lack of a
 * source that BrewOS has checked (A-044).
 */
class YeastPitchCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<YeastPitchInput, Double> {

    override val methodName: String = "Taux d'ensemencement (définition)"

    /** Billions of cells printed on the packages: packages × cells per package. */
    fun labelledCells(input: YeastPitchInput): CalculationResult<Double> {
        val check = InputCheck()
        val cells = cells(input, check)
        return check.result {
            val total = checkNotNull(cells)
            CalculationResult.Computed(
                total,
                Explanation(
                    title = "Cellules annoncées",
                    formula = "cellules (milliards) = nombre de paquets × cellules par paquet",
                    steps = listOf("Total : ${formatter.number(total, maxDecimals = 1)} milliards"),
                    limitations = limitations,
                    references = check.sources,
                ),
            )
        }
    }

    /** Million cells per millilitre and per degree Plato. */
    override fun calculate(input: YeastPitchInput): CalculationResult<Double> {
        val check = InputCheck()
        val cells = cells(input, check)
        val liters = check.number(input.volume?.liters, "yeast.volume", "volume en fermenteur", Rule.POSITIVE)
        val gravity = input.originalGravity
        val plato = check.number(gravity?.plato, "yeast.originalGravity", "densité initiale", Rule.POSITIVE)
        return check.result {
            val millionCells = checkNotNull(cells) * 1000
            val milliliters = checkNotNull(liters) * 1000
            val rate = millionCells / (milliliters * checkNotNull(plato))
            CalculationResult.Computed(
                rate,
                Explanation(
                    title = "Taux d'ensemencement",
                    formula = "taux = cellules (millions) ÷ (volume (mL) × densité (°P))",
                    steps = listOf(
                        "Cellules : ${formatter.number(millionCells / 1000, maxDecimals = 1)} milliards",
                        "Densité : ${formatter.number(plato, maxDecimals = 2)} °P (approximation ASBC)",
                        "Taux : ${formatter.number(rate, maxDecimals = 2)} million de cellules par mL et par °P",
                    ),
                    assumptions = listOf("Le volume est celui du moût ensemencé, la densité celle de la recette."),
                    limitations = limitations,
                    references = check.sources,
                ),
            )
        }
    }

    /** Never estimated: BrewOS has no checked model of the loss of viability with age. */
    @Suppress("UNUSED_PARAMETER")
    fun viability(manufacturedOn: LocalDate?): CalculationResult<Double> = CalculationResult.NonCalculable(
        listOf(MissingInput("yeast.viability.model", "modèle de viabilité sourcé et testé (aucun n'est intégré)")),
    )

    /** Never estimated: BrewOS has no checked model of the growth of a starter. */
    fun starterGrowth(): CalculationResult<Double> = CalculationResult.NonCalculable(
        listOf(MissingInput("yeast.starter.model", "modèle de croissance en starter sourcé et testé (aucun n'est intégré)")),
    )

    private fun cells(input: YeastPitchInput, check: InputCheck): Double? {
        val packages = input.packageCount
        val count = if (packages == null) {
            check.missing("yeast.packageCount", "nombre de paquets")
            null
        } else if (packages <= 0) {
            check.invalid("yeast.packageCount", "nombre de paquets : un nombre entier strictement positif est attendu.")
            null
        } else {
            packages
        }
        val perPackage = check.sourced(
            input.cellsPerPackageBillions, "yeast.cellsPerPackage", "cellules par paquet (étiquette)", Rule.POSITIVE,
        )
        return if (count != null && perPackage != null) count * perPackage else null
    }

    companion object {
        private val limitations = listOf(
            "Cellules annoncées à la fabrication : la viabilité baisse ensuite et n'est pas estimée.",
            "Un starter n'est pas compté : sa croissance n'est pas estimée.",
            "BrewOS ne propose aucun taux cible : la recommandation dépend de la levure et de la source.",
        )

        /** Whole days since manufacture; null without a date or with a date in the future. */
        fun ageInDays(manufacturedOn: LocalDate?, today: LocalDate): Long? =
            manufacturedOn?.let { ChronoUnit.DAYS.between(it, today) }?.takeIf { it >= 0 }
    }
}
