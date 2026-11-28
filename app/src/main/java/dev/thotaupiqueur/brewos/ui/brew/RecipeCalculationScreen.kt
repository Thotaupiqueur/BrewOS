package dev.thotaupiqueur.brewos.ui.brew

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimates
import dev.thotaupiqueur.brewos.domain.recipe.RecipeScaling
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SelectField
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.recipes.FormField
import dev.thotaupiqueur.brewos.ui.recipes.NumberInput
import dev.thotaupiqueur.brewos.ui.recipes.NumberRule

private val SURCHARGE = NumberRule(1.0, 5.0)
private val CO2 = NumberRule(0.0, 10.0, excludesMin = true)
private val BEER_TEMPERATURE = NumberRule(-5.0, 40.0, "°C")
private val VOLUME = NumberRule(0.0, 10_000.0, "L", excludesMin = true)

@Composable
fun RecipeCalculationScreen(
    recipe: Recipe,
    catalog: Catalog,
    formatter: QuantityFormatter,
    equipment: List<EquipmentProfile>,
    settings: RecipeBrewSettings,
    estimates: RecipeEstimates,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onSettings: (RecipeBrewSettings) -> Unit,
    onOpenWater: () -> Unit,
    onCreateScaled: (newLiters: Double) -> Unit,
    onStartBrew: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold("Calculs et brassage", onBack, errorMessage = errorMessage, onDismissError = onDismissError) {
        ScrollingColumn {
            SupportingText(recipe.name)
            SectionHeader("Matériel")
            SelectField(
                label = "Profil de matériel",
                options = listOf<Pair<String?, String>>(null to "Aucun") + equipment.map { it.id to it.name },
                selected = settings.equipmentId?.takeIf { id -> equipment.any { it.id == id } },
                onSelect = { onSettings(settings.copy(equipmentId = it)) },
            )
            if (equipment.isEmpty()) {
                SupportingText("Aucun matériel enregistré : ajoutez-le depuis l'onglet Brassage.")
            }
            Problems(estimates.warnings.map { it.message })

            SectionHeader("Estimations")
            SupportingText(
                "Chaque valeur provient de la recette, du matériel et de sources citées. Rien n'est " +
                    "complété par défaut.",
            )
            estimateCards(estimates, formatter).forEach { EstimateCardView(it) }

            SettingsForm(settings, onSettings)

            SectionHeader("Eau et sels")
            SecondaryAction("Eau et sels", onClick = onOpenWater)

            ScalingForm(recipe, catalog, formatter, onCreateScaled)

            SectionHeader("Jour de brassage")
            SupportingText(
                "Le brassin garde une copie de la recette et du matériel tels qu'ils sont maintenant.",
            )
            PrimaryAction("Démarrer un brassin", onClick = onStartBrew)
        }
    }
}

@Composable
private fun SettingsForm(settings: RecipeBrewSettings, onSettings: (RecipeBrewSettings) -> Unit) {
    val stored = settings.yeastSurcharge
    var surcharge by rememberSaveable(stored) { mutableStateOf(NumberInput.text(stored?.value)) }
    var citation by rememberSaveable(stored) { mutableStateOf(stored?.source?.title.orEmpty()) }
    var co2 by rememberSaveable(settings.targetCo2Volumes) {
        mutableStateOf(NumberInput.text(settings.targetCo2Volumes))
    }
    var temperature by rememberSaveable(settings.carbonationTemperatureC) {
        mutableStateOf(NumberInput.text(settings.carbonationTemperatureC))
    }
    val errors = listOfNotNull(
        SURCHARGE.problem(surcharge)?.let { "Majoration : $it" },
        CO2.problem(co2)?.let { "CO₂ visé : $it" },
        BEER_TEMPERATURE.problem(temperature)?.let { "Température : $it" },
    )
    SectionHeader("Réglages des calculs")
    SupportingText("Saisie en °C. BrewOS ne fournit aucun taux de majoration de levure : indiquez le vôtre et sa source.")
    FormField(
        "Majoration de levure au-delà de 1.060 (facteur)", surcharge, { surcharge = it },
        keyboardType = KeyboardType.Decimal,
    )
    FormField("Source de la majoration", citation, { citation = it })
    FormField("CO₂ visé (volumes)", co2, { co2 = it }, keyboardType = KeyboardType.Decimal)
    FormField(
        "Température de la bière pour la carbonatation (°C)", temperature, { temperature = it },
        keyboardType = KeyboardType.Decimal,
    )
    SupportingText(
        "Pour un resucrage : la température la plus haute atteinte depuis la fin de la fermentation.",
    )
    Problems(errors)
    SecondaryAction("Appliquer ces réglages", enabled = errors.isEmpty()) {
        val factor = NumberInput.parse(surcharge)?.let { number ->
            val source = citation.trim().takeIf { it.isNotEmpty() }
                ?.let { DataSource(it, Reliability.USER_ENTERED) }
            SourcedValue(number, source)
        }
        onSettings(
            settings.copy(
                yeastSurcharge = factor,
                targetCo2Volumes = NumberInput.parse(co2),
                carbonationTemperatureC = NumberInput.parse(temperature),
            ),
        )
    }
}

@Composable
private fun ScalingForm(
    recipe: Recipe,
    catalog: Catalog,
    formatter: QuantityFormatter,
    onCreate: (Double) -> Unit,
) {
    var liters by rememberSaveable { mutableStateOf("") }
    val problem = VOLUME.problem(liters)
    val target = NumberInput.parse(liters).takeIf { problem == null }
    SectionHeader("Mise à l'échelle")
    FormField("Nouveau volume en fermenteur (L)", liters, { liters = it }, keyboardType = KeyboardType.Decimal)
    Problems(listOfNotNull(problem))
    if (target != null) {
        val card = remember(recipe, catalog, target, formatter.preferences) {
            val result: CalculationResult<*>? = try {
                RecipeScaling.compute(recipe, catalog, target, formatter = formatter)
            } catch (error: InvalidInputException) {
                null
            }
            result?.let { calculationCard("Mise à l'échelle", it) { "Prête à être appliquée à une copie" } }
        }
        if (card != null) {
            EstimateCardView(card)
            SupportingText("La recette d'origine n'est pas modifiée.")
            SecondaryAction("Créer la copie à ce volume", enabled = card.value != null) {
                liters = ""
                onCreate(target)
            }
        } else {
            Problems(listOf("Une quantité de la recette est invalide."))
        }
    }
}
