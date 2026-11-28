package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume

data class WaterVolumeInput(
    /** Wort wanted in the fermenter. */
    val fermenterVolume: Volume?,
    /** Every grain that soaks up water, hulls included. */
    val grainMass: Mass?,
    val boilMinutes: Int?,
    /** Hops that stay in the kettle (boil and whirlpool); zero when there are none. */
    val kettleHopMass: Mass?,
    val evaporationLitersPerHour: SourcedValue?,
    /** Share of the hot volume lost on cooling. */
    val coolingShrinkagePercent: SourcedValue?,
    /** Wort left in the kettle: trub and dead space. */
    val kettleLossLiters: SourcedValue?,
    val grainAbsorptionLitersPerKg: SourcedValue?,
    /** Wort left in the mash vessel and pipes. */
    val mashLossLiters: SourcedValue?,
    /** Only needed with kettle hops. */
    val hopAbsorptionLitersPerKg: SourcedValue?,
    /** Optional: only gives the expected packaged volume. */
    val fermenterLossLiters: SourcedValue? = null,
)

data class WaterVolumes(
    val cooledPostBoil: Volume,
    val hotPostBoil: Volume,
    val preBoil: Volume,
    val totalWater: Volume,
    val expectedPackaged: Volume?,
)

/** Water and wort volumes, chained backwards from the fermenter. */
class WaterVolumeCalculator(private val formatter: QuantityFormatter = QuantityFormatter()) :
    Calculator<WaterVolumeInput, WaterVolumes> {

    override val methodName: String = "Bilan des volumes"

    override fun calculate(input: WaterVolumeInput): CalculationResult<WaterVolumes> {
        val check = InputCheck()
        val fermenter = check.number(
            input.fermenterVolume?.liters, "volumes.fermenterVolume", "volume en fermenteur", Rule.POSITIVE,
        )
        val grain = check.number(input.grainMass?.kilograms, "volumes.grainMass", "masse totale de grain", Rule.POSITIVE)
        val minutes = check.number(
            input.boilMinutes?.toDouble(), "volumes.boilMinutes", "durée d'ébullition", Rule.NON_NEGATIVE,
        )
        val hops = check.number(
            input.kettleHopMass?.kilograms, "volumes.hopMass", "masse des houblons en cuve", Rule.NON_NEGATIVE,
        )
        val evaporation = check.sourced(
            input.evaporationLitersPerHour, "volumes.evaporation", "évaporation par heure", Rule.NON_NEGATIVE,
        )
        val shrinkage = check.sourced(
            input.coolingShrinkagePercent, "volumes.shrinkage", "retrait au refroidissement", Rule.PERCENT,
        )
        if (shrinkage != null && shrinkage >= 100) {
            check.invalid("volumes.shrinkage", "Le retrait au refroidissement doit rester inférieur à 100 %.")
        }
        val kettleLoss = check.sourced(
            input.kettleLossLiters, "volumes.kettleLoss", "pertes en cuve d'ébullition", Rule.NON_NEGATIVE,
        )
        val absorption = check.sourced(
            input.grainAbsorptionLitersPerKg, "volumes.grainAbsorption", "absorption des grains", Rule.NON_NEGATIVE,
        )
        val mashLoss = check.sourced(
            input.mashLossLiters, "volumes.mashLoss", "pertes à l'empâtage", Rule.NON_NEGATIVE,
        )
        val hopAbsorption = if (hops == null || hops > 0) {
            check.sourced(
                input.hopAbsorptionLitersPerKg, "volumes.hopAbsorption", "absorption des houblons", Rule.NON_NEGATIVE,
            )
        } else {
            0.0
        }
        val fermenterLoss = input.fermenterLossLiters?.let {
            check.sourced(it, "volumes.fermenterLoss", "pertes au fermenteur", Rule.NON_NEGATIVE)
        }
        if (fermenter != null && fermenterLoss != null && fermenterLoss > fermenter) {
            check.invalid("volumes.fermenterLoss", "Les pertes au fermenteur dépassent le volume en fermenteur.")
        }

        return check.result {
            val into = checkNotNull(fermenter)
            val hopLoss = checkNotNull(hopAbsorption) * checkNotNull(hops)
            val cooled = into + checkNotNull(kettleLoss) + hopLoss
            val hot = cooled / (1 - checkNotNull(shrinkage) / 100)
            val boiledOff = checkNotNull(evaporation) * checkNotNull(minutes) / 60
            val preBoil = hot + boiledOff
            val grainLoss = checkNotNull(absorption) * checkNotNull(grain)
            val total = preBoil + grainLoss + checkNotNull(mashLoss)
            val volumes = WaterVolumes(
                Volume.liters(cooled),
                Volume.liters(hot),
                Volume.liters(preBoil),
                Volume.liters(total),
                fermenterLoss?.let { Volume.liters(into - it) },
            )
            CalculationResult.Computed(volumes, explain(volumes, into, hopLoss, boiledOff, grainLoss, check))
        }
    }

    private fun explain(
        volumes: WaterVolumes,
        fermenter: Double,
        hopLoss: Double,
        boiledOff: Double,
        grainLoss: Double,
        check: InputCheck,
    ): Explanation {
        fun liters(value: Double) = formatter.volume(Volume.liters(value), maxDecimals = 2)
        return Explanation(
            title = "Volumes d'eau et de moût",
            formula = "moût froid = fermenteur + pertes en cuve + houblons ; moût chaud = moût froid ÷ (1 − retrait) ; " +
                "avant ébullition = moût chaud + évaporation ; eau = avant ébullition + grains + pertes à l'empâtage",
            inputs = listOf(ExplainedInput("Volume en fermenteur", liters(fermenter))),
            steps = listOf(
                "Absorbé par les houblons : ${liters(hopLoss)}",
                "Moût refroidi en fin d'ébullition : ${liters(volumes.cooledPostBoil.liters)}",
                "Moût chaud en fin d'ébullition : ${liters(volumes.hotPostBoil.liters)}",
                "Évaporé : ${liters(boiledOff)}",
                "Avant ébullition : ${liters(volumes.preBoil.liters)}",
                "Absorbé par les grains : ${liters(grainLoss)}",
                "Eau totale : ${liters(volumes.totalWater.liters)}",
            ),
            assumptions = listOf(
                "Évaporation constante pendant toute l'ébullition.",
                "Toute l'eau est ajoutée en une fois ou en rinçage : le total est le même.",
            ),
            limitations = listOf(
                "La dilatation de l'eau avant ébullition et le volume occupé par le grain ne sont pas modélisés.",
            ),
            references = check.sources,
        )
    }
}
