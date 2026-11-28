package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.water.Salt
import dev.thotaupiqueur.brewos.core.water.WaterIon

data class SaltAddition(val salt: Salt, val grams: Double?)

data class SaltInput(
    /** Ions of the starting water, in mg/L. An ion that is not known is simply absent. */
    val base: Map<WaterIon, Double>,
    val additions: List<SaltAddition>,
    val volume: Volume?,
)

data class SaltResult(
    /** mg/L brought by the salts; zero for an ion they do not contain. */
    val added: Map<WaterIon, Double>,
    /** mg/L after the additions; null when the starting value is unknown. */
    val resulting: Map<WaterIon, Double?>,
)

/** Ions brought by weighed salts, from their chemical formulas. */
class SaltAdditionCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<SaltInput, SaltResult> {

    override val methodName: String = "Composition massique des sels"

    override fun calculate(input: SaltInput): CalculationResult<SaltResult> {
        val check = InputCheck()
        input.base.filterValues { !Rule.NON_NEGATIVE.accepts(it) }.keys.forEach {
            check.invalid("salts.base.${it.name}", "Concentration invalide : ${it.label}.")
        }
        if (input.additions.isEmpty()) check.missing("salts.additions", "sels à ajouter")
        val additions = input.additions.mapNotNull { addition ->
            val grams = check.number(
                addition.grams, "salts.grams.${addition.salt.name}",
                "masse de ${addition.salt.label.lowercase()}", Rule.NON_NEGATIVE,
            )
            grams?.let { addition.salt to it }
        }
        val volume = check.number(input.volume?.liters, "salts.volume", "volume d'eau traité", Rule.POSITIVE)

        return check.result {
            val liters = checkNotNull(volume)
            val added = WaterIon.entries.associateWith { ion ->
                additions.sumOf { (salt, grams) -> (salt.ionMilligramsPerGram[ion] ?: 0.0) * grams / liters }
            }
            val resulting = WaterIon.entries.associateWith { ion -> input.base[ion]?.plus(added.getValue(ion)) }
            val unknown = WaterIon.entries.filter { it !in input.base }
            val limitations = mutableListOf("Le pH n'est pas estimé : mesurez-le.")
            if (unknown.isNotEmpty()) {
                limitations.add(
                    "Concentration de départ inconnue, total non calculé pour : " +
                        unknown.joinToString(", ") { it.label } + ".",
                )
            }
            CalculationResult.Computed(
                SaltResult(added, resulting),
                Explanation(
                    title = "Ajouts de sels",
                    formula = "ion (mg/L) = masse de sel (g) × masse de l'ion ÷ masse molaire × 1 000 ÷ volume (L)",
                    inputs = listOf(ExplainedInput("Volume d'eau", formatter.volume(Volume.liters(liters)))),
                    steps = additions.map { (salt, grams) ->
                        "${salt.label} (${salt.formula}) : ${formatter.measure(grams, "g")}"
                    },
                    assumptions = listOf("Sels purs, de la forme indiquée, entièrement dissous."),
                    limitations = limitations,
                    references = listOf(BrewingReferences.ATOMIC_WEIGHTS),
                ),
            )
        }
    }
}

/**
 * Mash pH is not estimated: no sourced and tested model is implemented. This calculator states that
 * refusal in the same form as the others, so a screen cannot show a guessed value.
 */
class PhEstimator : Calculator<Unit, Double> {
    override val methodName: String = "Estimation du pH"

    override fun calculate(input: Unit): CalculationResult<Double> = CalculationResult.NonCalculable(
        listOf(MissingInput("ph.model", "modèle de pH sourcé et testé (aucun n'est intégré : mesurez le pH)")),
    )
}
