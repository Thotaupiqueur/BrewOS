package dev.thotaupiqueur.brewos.ui.brew

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import dev.thotaupiqueur.brewos.core.calculation.SaltAddition
import dev.thotaupiqueur.brewos.core.calculation.SaltAdditionCalculator
import dev.thotaupiqueur.brewos.core.calculation.SaltInput
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.water.Salt
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.ui.components.MeasureRow
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SelectField
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.recipes.FormField
import dev.thotaupiqueur.brewos.ui.recipes.NumberInput
import dev.thotaupiqueur.brewos.ui.recipes.NumberRule

private val GRAMS = NumberRule(0.0, 10_000.0, "g")
private val LITERS = NumberRule(0.0, 10_000.0, "L", excludesMin = true)

/** Salts weighed into a water of the recipe. Only the salts that were typed are added. */
@Composable
fun WaterSaltsScreen(
    waters: List<WaterProfile>,
    settings: RecipeBrewSettings,
    /** From the volume calculation; null when it is not calculable. */
    calculatedWaterLiters: Double?,
    formatter: QuantityFormatter,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onSettings: (RecipeBrewSettings) -> Unit,
    onBack: () -> Unit,
) {
    val water = waters.find { it.id == settings.waterProfileId }
    var liters by rememberSaveable(settings.saltWaterLiters) {
        mutableStateOf(NumberInput.text(settings.saltWaterLiters))
    }
    var grams by rememberSaveable(settings.salts) {
        mutableStateOf(
            Salt.entries.map { salt -> NumberInput.text(settings.salts.find { it.salt == salt }?.grams) },
        )
    }
    val errors = listOfNotNull(LITERS.problem(liters)?.let { "Volume : $it" }) +
        Salt.entries.mapNotNull { salt -> GRAMS.problem(grams[salt.ordinal])?.let { "${salt.label} : $it" } }
    val additions = Salt.entries.mapNotNull { salt ->
        NumberInput.parse(grams[salt.ordinal])?.let { SaltAddition(salt, it) }
    }

    ScreenScaffold("Eau et sels", onBack, errorMessage = errorMessage, onDismissError = onDismissError) {
        ScrollingColumn {
            SelectField(
                label = "Eau de départ",
                options = listOf<Pair<String?, String>>(null to "Aucune") + waters.map { it.id to it.name },
                selected = water?.id,
                onSelect = { onSettings(settings.copy(waterProfileId = it)) },
            )
            if (waters.isEmpty()) SupportingText("Aucune eau enregistrée : ajoutez-en une depuis l'onglet Brassage.")
            if (water != null) {
                SupportingText(
                    "TAC : " + (water.alkalinityFrenchDegrees?.let { formatter.measure(it.value, "°f") }
                        ?: "non renseigné, il n'est pas estimé") +
                        "\npH de l'eau : " + (water.ph?.let { formatter.number(it.value, maxDecimals = 2) }
                        ?: "non renseigné"),
                )
            }
            FormField("Volume d'eau traité (L)", liters, { liters = it }, keyboardType = KeyboardType.Decimal)
            if (calculatedWaterLiters != null) {
                SecondaryAction(
                    "Reprendre l'eau totale calculée : " +
                        formatter.measure(calculatedWaterLiters, "L", maxDecimals = 1),
                ) { liters = NumberInput.text(Math.round(calculatedWaterLiters * 10) / 10.0) }
            }
            SectionHeader("Sels pesés (g)")
            SupportingText("Vérifiez la forme exacte sur l'emballage : anhydre et hydraté ne se remplacent pas.")
            Salt.entries.forEach { salt ->
                FormField(
                    "${salt.label} ${salt.formula}", grams[salt.ordinal],
                    { text -> grams = grams.toMutableList().also { it[salt.ordinal] = text } },
                    keyboardType = KeyboardType.Decimal,
                )
            }
            Problems(errors)
            SecondaryAction("Enregistrer les sels", enabled = errors.isEmpty()) {
                onSettings(settings.copy(salts = additions, saltWaterLiters = NumberInput.parse(liters)))
            }

            SectionHeader("Résultat")
            if (errors.isEmpty()) {
                val base = water?.ions?.filterValues { it.citedSource != null }?.mapValues { it.value.value }.orEmpty()
                val volume = NumberInput.parse(liters)
                val result = remember(base, additions, volume, formatter.preferences) {
                    try {
                        SaltAdditionCalculator(formatter).calculate(
                            SaltInput(base, additions, volume?.let(Volume::liters)),
                        )
                    } catch (error: InvalidInputException) {
                        null
                    }
                }
                if (result != null) {
                    val card = calculationCard("Ions après ajouts", result) { "Détail ci-dessous" }
                    EstimateCardView(card)
                    val computed = (result as? dev.thotaupiqueur.brewos.core.calculation.CalculationResult.Computed)
                        ?.value
                    computed?.let { values ->
                        WaterIon.entries.forEach { ion ->
                            val total = values.resulting[ion]
                            MeasureRow(
                                ion.label,
                                total?.let { formatter.measure(it, "mg/L", maxDecimals = 1) }
                                    ?: ("inconnu (+" +
                                        formatter.measure(values.added.getValue(ion), "mg/L", maxDecimals = 1) + ")"),
                            )
                        }
                    }
                }
            }
            EstimateCardView(phCard())
        }
    }
}
