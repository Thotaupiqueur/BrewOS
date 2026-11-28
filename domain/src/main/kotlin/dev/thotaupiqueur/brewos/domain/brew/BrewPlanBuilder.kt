package dev.thotaupiqueur.brewos.domain.brew

import dev.thotaupiqueur.brewos.core.calculation.WaterVolumes
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient

/** The brew day steps of a recipe. A value that is not defined is said so, never replaced. */
object BrewPlanBuilder {
    private val formatter = QuantityFormatter()

    fun steps(recipe: Recipe, volumes: WaterVolumes?, newId: () -> String): List<BrewStep> {
        val steps = mutableListOf<BrewStep>()
        fun add(title: String, detail: List<String>, minutes: Int? = null) {
            steps.add(BrewStep(newId(), title, detail.joinToString("\n"), minutes))
        }

        val grains = recipe.ingredientsOf(IngredientKind.MALT)
        add(
            "Préparation",
            listOf(
                volumes?.let { "Eau totale calculée : ${formatter.volume(it.totalWater)}" }
                    ?: "Volume d'eau non calculable : voir les calculs de la recette.",
                "Nettoyer et désinfecter le matériel.",
            ) + grains.map { "Peser ${it.describe()}" },
        )

        val process = recipe.process
        add(
            "Empâtage",
            listOf(
                "Température : ${temperature(process.mashTemperatureC)}",
                "Durée : ${duration(process.mashDurationMinutes)}",
            ),
            process.mashDurationMinutes,
        )
        process.mashOutTemperatureC?.let { add("Mash-out", listOf("Température : ${temperature(it)}")) }

        val hops = recipe.ingredientsOf(IngredientKind.HOP)
        val boilHops = hops.filter { it.stage == IngredientStage.BOIL }
            .sortedByDescending { it.timingMinutes ?: -1 }
        val firstWort = hops.filter { it.stage == IngredientStage.FIRST_WORT }
        add(
            "Ébullition",
            listOf("Durée : ${duration(process.boilDurationMinutes)}") +
                firstWort.map { "Au premier moût : ${it.describe()}" } +
                boilHops.map {
                    val timing = it.timingMinutes?.let { minutes -> "à $minutes min de la fin" }
                        ?: "moment non défini"
                    "$timing : ${it.describe()}"
                },
            process.boilDurationMinutes,
        )

        hops.filter { it.stage == IngredientStage.WHIRLPOOL }
            .groupBy { it.temperatureC to it.timingMinutes }
            .forEach { (settings, additions) ->
                val (celsius, minutes) = settings
                add(
                    "Whirlpool",
                    listOf("Température : ${temperature(celsius)}", "Durée : ${duration(minutes)}") +
                        additions.map { it.describe() },
                    minutes,
                )
            }

        add(
            "Refroidissement et transfert",
            listOf(
                "Refroidir, transférer dans le fermenteur désinfecté.",
                "Mesurer le volume et la densité initiale.",
            ),
        )
        val yeasts = recipe.ingredientsOf(IngredientKind.YEAST)
        add(
            "Ensemencement",
            yeasts.map { it.describe() }.ifEmpty { listOf("Levure non définie dans la recette.") },
        )
        return steps
    }

    private fun RecipeIngredient.describe(): String {
        val amount = mass?.let(formatter::mass)
            ?: volume?.let { formatter.volume(it, maxDecimals = 3) }
            ?: "quantité non définie"
        return "$name ($amount)"
    }

    private fun temperature(celsius: Double?): String =
        celsius?.let { formatter.temperature(Temperature.celsius(it)) } ?: "non définie"

    private fun duration(minutes: Int?): String = minutes?.let { "$it min" } ?: "non définie, pas de minuteur"
}
