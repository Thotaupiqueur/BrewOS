package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume
import kotlin.math.pow

data class ColorGrain(val id: String, val name: String, val mass: Mass?, val colorEbc: SourcedValue?)

data class ColorInput(val grains: List<ColorGrain>, val volume: Volume?)

data class ColorEstimate(val color: BeerColor, val maltColorUnits: Double)

/** Beer colour with Morey's equation. */
class ColorCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<ColorInput, ColorEstimate> {

    override val methodName: String = "Morey"

    override fun calculate(input: ColorInput): CalculationResult<ColorEstimate> {
        val check = InputCheck()
        if (input.grains.isEmpty()) check.missing("color.grains", "céréales")
        val grains = input.grains.map { grain ->
            val mass = check.number(
                grain.mass?.kilograms, "color.mass.${grain.id}", "masse de « ${grain.name} »", Rule.NON_NEGATIVE,
            )
            val ebc = check.sourced(
                grain.colorEbc, "color.colour.${grain.id}", "couleur de « ${grain.name} »", Rule.NON_NEGATIVE,
            )
            if (mass == null || ebc == null) null else Mass.kilograms(mass) to BeerColor.ebc(ebc)
        }
        val volume = check.number(input.volume?.liters, "color.volume", "volume en fermenteur", Rule.POSITIVE)

        return check.result {
            val gallons = Volume.liters(checkNotNull(volume)).gallonsUs
            val mcu = grains.filterNotNull().sumOf { (mass, color) -> mass.pounds * color.lovibond } / gallons
            val color = BeerColor.srm(1.4922 * mcu.pow(0.6859))
            check.use(BrewingReferences.MOREY)
            val limitations = mutableListOf(
                "Estimation : la couleur réelle dépend aussi de l'ébullition, de l'oxydation et de la turbidité.",
            )
            if (color.srm > LIMIT_SRM) limitations.add("Au-delà d'environ 50 SRM, l'équation n'est plus valable.")
            CalculationResult.Computed(
                ColorEstimate(color, mcu),
                Explanation(
                    title = "Couleur",
                    formula = "MCU = Σ(masse en lb × couleur en °L) ÷ volume en gal ; SRM = 1,4922 × MCU^0,6859",
                    steps = listOf(
                        "MCU : ${formatter.number(mcu, maxDecimals = 1)}",
                        "Couleur : ${formatter.color(color)}",
                    ),
                    assumptions = listOf("Couleur du malt en EBC convertie en SRM (÷ 1,97) puis en °Lovibond."),
                    limitations = limitations,
                    references = check.sources,
                ),
            )
        }
    }

    private companion object {
        const val LIMIT_SRM = 50.0
    }
}
