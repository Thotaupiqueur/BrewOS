package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.measurement.ReadingKind
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity

data class GrainBillLine(
    val id: String,
    val name: String,
    /** Null while the quantity has not been entered. */
    val mass: Mass?,
)

data class GrainBillInput(
    val lines: List<GrainBillLine>,
    /** Optional: only needed for the amount of grain per litre. */
    val finalVolume: Volume? = null,
)

data class GrainBillShare(
    val id: String,
    val name: String,
    val mass: Mass,
    /** Share of the total mass, from 0 to 100. */
    val percent: Double,
)

data class GrainBillSummary(
    val totalMass: Mass,
    val shares: List<GrainBillShare>,
    /** Kilograms of grain per litre of final volume, when that volume is known. */
    val kilogramsPerLiter: Double?,
)

/** Mass distribution of a grain bill. It uses neither extract nor colour. */
class GrainBillCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<GrainBillInput, GrainBillSummary> {

    override val methodName: String = "Répartition massique"

    override fun calculate(input: GrainBillInput): CalculationResult<GrainBillSummary> {
        val issues = invalidValues(input)
        if (issues.isNotEmpty()) throw InvalidInputException(issues)

        if (input.lines.isEmpty()) return notCalculable(MissingInput("grainBill.lines", "céréales"))
        val missing = input.lines
            .filter { it.mass == null }
            .map { MissingInput("grainBill.mass.${it.id}", "masse de « ${it.name} »") }
        if (missing.isNotEmpty()) return CalculationResult.NonCalculable(missing)

        val masses = input.lines.map { it to checkNotNull(it.mass) }
        val total = masses.fold(Mass.ZERO) { sum, (_, mass) -> sum + mass }
        if (total.kilograms <= 0) {
            return notCalculable(MissingInput("grainBill.totalMass", "masse de céréales"))
        }

        val summary = GrainBillSummary(
            totalMass = total,
            shares = masses.map { (line, mass) ->
                GrainBillShare(line.id, line.name, mass, mass / total * 100)
            },
            kilogramsPerLiter = input.finalVolume?.let { total.kilograms / it.liters },
        )
        return CalculationResult.Computed(summary, explain(summary, input.finalVolume))
    }

    private fun invalidValues(input: GrainBillInput): List<ValidationIssue> {
        val issues = input.lines
            .filter { line -> line.mass != null && !(line.mass.kilograms.isFinite() && line.mass.kilograms >= 0) }
            .map { line ->
                error(
                    "grainBill.mass.invalid",
                    "La masse de « ${line.name} » doit être un nombre positif ou nul.",
                    line.id,
                )
            }
        val volume = input.finalVolume ?: return issues
        if (volume.liters.isFinite() && volume.liters > 0) return issues
        return issues + error(
            "grainBill.finalVolume.invalid",
            "Le volume final doit être un nombre strictement positif.",
            "finalVolume",
        )
    }

    private fun error(code: String, message: String, field: String) =
        ValidationIssue(code, ValidationSeverity.ERROR, message, relatedFields = listOf(field))

    private fun notCalculable(missing: MissingInput) = CalculationResult.NonCalculable(listOf(missing))

    private fun explain(summary: GrainBillSummary, finalVolume: Volume?): Explanation {
        val inputs = summary.shares.map {
            ExplainedInput(it.name, formatter.mass(it.mass), kind = ReadingKind.THEORETICAL)
        }.toMutableList()
        val steps = summary.shares.map {
            "${it.name} : ${formatter.mass(it.mass)} = ${formatter.percent(it.percent)}"
        }.toMutableList()
        steps.add("Masse totale : ${formatter.mass(summary.totalMass)}")

        val perLiter = summary.kilogramsPerLiter
        if (finalVolume != null && perLiter != null) {
            val volume = formatter.volume(finalVolume)
            inputs.add(ExplainedInput("Volume final", volume, kind = ReadingKind.THEORETICAL))
            steps.add("Pour $volume : ${formatter.kilogramsPerLiter(perLiter)}")
        }

        return Explanation(
            title = "Répartition des céréales",
            formula = "part d'une ligne (%) = masse de la ligne ÷ masse totale × 100",
            inputs = inputs,
            steps = steps,
            assumptions = listOf(
                "Seules les lignes transmises sont comptées : l'appelant décide si les balles de riz en font partie.",
            ),
            limitations = listOf("Ne tient compte ni de l'extrait ni de la couleur des céréales."),
        )
    }
}
