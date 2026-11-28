package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.calculation.Explanation
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.catalog.ProvenanceSummary
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeAnalyzer
import dev.thotaupiqueur.brewos.domain.recipe.RecipeGrainBill
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.entryFor
import dev.thotaupiqueur.brewos.ui.catalog.Fact
import dev.thotaupiqueur.brewos.ui.label
import dev.thotaupiqueur.brewos.ui.longDate
import java.text.Collator
import java.util.Locale

enum class RecipeFilter(val label: String) {
    ALL("Toutes"),
    FAVORITES("Favoris"),
    BUILT_IN("Préchargées"),
    MINE("Mes recettes"),
}

enum class RecipeSort(val label: String) {
    RECENT("Modification récente"),
    NAME("Nom"),
}

data class RecipeRow(
    val id: String,
    val name: String,
    val styleLabel: String,
    val volume: String?,
    val isFavorite: Boolean,
    val isBuiltIn: Boolean,
    val ingredientCount: Int,
)

fun recipeRows(
    recipes: List<Recipe>,
    filter: RecipeFilter,
    sort: RecipeSort,
    formatter: QuantityFormatter,
): List<RecipeRow> {
    val filtered = recipes.filter {
        when (filter) {
            RecipeFilter.ALL -> true
            RecipeFilter.FAVORITES -> it.isFavorite
            RecipeFilter.BUILT_IN -> it.isBuiltIn
            RecipeFilter.MINE -> !it.isBuiltIn
        }
    }
    val collator = Collator.getInstance(Locale.FRANCE)
    val sorted = when (sort) {
        RecipeSort.RECENT -> filtered.sortedByDescending { it.updatedAt }
        RecipeSort.NAME -> filtered.sortedWith { a, b -> collator.compare(a.name, b.name) }
    }
    return sorted.map { recipe ->
        RecipeRow(
            id = recipe.id,
            name = recipe.name,
            styleLabel = recipe.styleLabel,
            volume = recipe.packagedVolumeLiters
                ?.let { formatter.volume(Volume.liters(it)) + " conditionnés" },
            isFavorite = recipe.isFavorite,
            isBuiltIn = recipe.isBuiltIn,
            ingredientCount = recipe.ingredients.size,
        )
    }
}

enum class IngredientOrigin {
    CATALOG,

    /** Typed by the user, without any catalogue data. */
    CUSTOM,

    /** Refers to an entry that the current catalogue does not have. */
    NOT_IN_CATALOG,
    CATALOG_UNAVAILABLE,
}

data class CatalogLink(val category: CatalogCategory, val id: String)

data class IngredientRow(
    val id: String,
    val name: String,
    val amount: String,
    val details: String,
    val note: String?,
    val origin: IngredientOrigin,
    val provenance: ProvenanceSummary?,
    val catalogLink: CatalogLink?,
)

data class IngredientGroup(val kind: IngredientKind, val rows: List<IngredientRow>)

data class RecipeDetail(
    val general: List<Fact>,
    val process: List<Fact>,
    val targets: List<Fact>,
    val groups: List<IngredientGroup>,
)

/** [catalog] is null while it is loading or when it could not be loaded. */
fun recipeDetail(recipe: Recipe, catalog: Catalog?, formatter: QuantityFormatter): RecipeDetail =
    RecipeDetailBuilder(catalog, formatter).build(recipe)

private class RecipeDetailBuilder(private val catalog: Catalog?, private val formatter: QuantityFormatter) {

    fun build(recipe: Recipe) = RecipeDetail(
        general = general(recipe),
        process = process(recipe),
        targets = targets(recipe),
        groups = IngredientKind.entries.mapNotNull { kind ->
            recipe.ingredientsOf(kind)
                .takeIf { it.isNotEmpty() }
                ?.let { lines -> IngredientGroup(kind, lines.map(::row)) }
        },
    )

    private fun general(recipe: Recipe): List<Fact> {
        fun volume(liters: Double?) = liters?.let { formatter.volume(Volume.liters(it)) } ?: UNDEFINED
        val reference = recipe.referenceStyleId?.let { id ->
            val style = catalog?.style(id)
            Fact(
                "Style de référence",
                when {
                    style != null -> "${style.code} · ${style.name}"
                    catalog != null -> "Introuvable ($id)"
                    else -> "Catalogue indisponible"
                },
            )
        }
        return listOfNotNull(
            Fact("Style", recipe.styleLabel.ifBlank { UNDEFINED }),
            reference,
            Fact("Volume conditionné", volume(recipe.packagedVolumeLiters)),
            Fact("Volume fermenté", volume(recipe.fermenterVolumeLiters)),
            Fact(
                "Durée prévue",
                recipe.plannedDurationHours?.let { formatter.measure(it, "h", 1) } ?: UNDEFINED_FEMININE,
            ),
            Fact("Difficulté", recipe.difficulty?.label ?: UNDEFINED_FEMININE),
        )
    }

    private fun process(recipe: Recipe): List<Fact> {
        val process = recipe.process
        fun temperature(celsius: Double?) = celsius?.let(::temperatureText) ?: UNDEFINED
        fun minutes(value: Int?) = value?.let(::minutesText) ?: UNDEFINED
        return listOf(
            Fact("Température d'empâtage", temperature(process.mashTemperatureC)),
            Fact("Durée d'empâtage", minutes(process.mashDurationMinutes)),
            Fact("Mash-out", temperature(process.mashOutTemperatureC)),
            Fact("Ébullition", minutes(process.boilDurationMinutes)),
            Fact(
                "Fermentation",
                bounds(process.fermentationTemperatureMinC, process.fermentationTemperatureMaxC, ::temperatureText),
            ),
        )
    }

    private fun targets(recipe: Recipe): List<Fact> {
        fun gravity(value: Double) = formatter.gravity(Gravity.specificGravity(value))
        val targets = recipe.targets
        return listOf(
            Fact("Densité initiale visée", targets.originalGravity?.let(::gravity) ?: UNDEFINED_FEMININE),
            Fact("Densité finale visée", bounds(targets.finalGravityMin, targets.finalGravityMax, ::gravity)),
        )
    }

    /** Typed bounds, shown as typed even when inverted: the analysis reports that case. */
    private fun bounds(low: Double?, high: Double?, format: (Double) -> String): String = when {
        low != null && high != null -> if (low == high) format(low) else "${format(low)} à ${format(high)}"
        low != null -> "≥ ${format(low)}"
        high != null -> "≤ ${format(high)}"
        else -> UNDEFINED_FEMININE
    }

    private fun temperatureText(celsius: Double) = formatter.temperature(Temperature.celsius(celsius))

    private fun minutesText(minutes: Int) = formatter.measure(minutes.toDouble(), "min", 0)

    private fun row(line: RecipeIngredient): IngredientRow {
        val entry = catalog?.entryFor(line)
        val origin = when {
            line.catalogId == null -> IngredientOrigin.CUSTOM
            catalog == null -> IngredientOrigin.CATALOG_UNAVAILABLE
            entry == null -> IngredientOrigin.NOT_IN_CATALOG
            else -> IngredientOrigin.CATALOG
        }
        return IngredientRow(
            id = line.id,
            name = line.name,
            amount = amount(line),
            details = details(line),
            note = line.note,
            origin = origin,
            provenance = entry?.let { catalog.provenanceOf(it) },
            catalogLink = entry?.let { CatalogLink(line.kind.category, it.id) },
        )
    }

    private fun amount(line: RecipeIngredient): String {
        line.mass?.let { return formatter.mass(it) }
        val volume = line.volume ?: return "À définir"
        return if (formatter.preferences.volume == VolumeUnit.LITERS && volume.liters < 1) {
            formatter.measure(volume.milliliters, "mL", 1)
        } else {
            formatter.volume(volume, maxDecimals = 2)
        }
    }

    private fun details(line: RecipeIngredient): String {
        val parts = mutableListOf(line.stage.label)
        when (line.stage) {
            IngredientStage.BOIL -> line.timingMinutes?.let { parts += "${minutesText(it)} avant la fin" }
            IngredientStage.WHIRLPOOL -> {
                line.timingMinutes?.let { parts += "palier de ${minutesText(it)}" }
                line.temperatureC?.let { parts += "à ${temperatureText(it)}" }
            }
            IngredientStage.DRY_HOP -> line.durationDays?.let { parts += formatter.measure(it, "j", 1) }
            else -> Unit
        }
        line.alphaAcidPercent?.let { parts += "α ${formatter.measure(it, "%", 2)}" }
        if (line.kind == IngredientKind.YEAST) parts += yeastDetails(line)
        return parts.joinToString(" · ")
    }

    private fun yeastDetails(line: RecipeIngredient): List<String> = buildList {
        line.yeastForm?.let { add(it.label) }
        val packages = line.packageCount?.let { if (it == 1) "1 paquet" else "$it paquets" }
        val cells = line.cellsPerPackageBillions?.let { formatter.measure(it, "milliards", 1) + " de cellules" }
        when {
            packages != null && cells != null -> add("$packages de $cells")
            packages != null -> add(packages)
            cells != null -> add("$cells par paquet")
        }
        line.manufacturedOn?.let { add("fabriquée le ${longDate(it)}") }
        val starter = listOfNotNull(
            line.starterVolumeLiters?.let { "de ${formatter.volume(Volume.liters(it))}" },
            line.starterGravity?.let { "à ${formatter.gravity(Gravity.specificGravity(it))}" },
        )
        if (starter.isNotEmpty()) add("starter " + starter.joinToString(" "))
    }

    private val IngredientKind.category: CatalogCategory
        get() = when (this) {
            IngredientKind.MALT -> CatalogCategory.MALTS
            IngredientKind.HOP -> CatalogCategory.HOPS
            IngredientKind.YEAST -> CatalogCategory.YEASTS
            IngredientKind.ADDITIVE -> CatalogCategory.ADDITIVES
        }

    private companion object {
        const val UNDEFINED = "Non défini"
        const val UNDEFINED_FEMININE = "Non définie"
    }
}

data class GrainShare(val name: String, val mass: String, val percent: String)

sealed interface GrainSection {
    data class Computed(
        val shares: List<GrainShare>,
        val total: String,
        val perLiter: String?,
        val explanation: Explanation,
    ) : GrainSection

    /** [missing] names every missing input. */
    data class NotCalculable(val missing: List<String>) : GrainSection

    data class Invalid(val problems: List<String>) : GrainSection
}

data class RecipeAnalysis(val issues: List<ValidationIssue>, val grain: GrainSection?) {
    fun count(severity: ValidationSeverity) = issues.count { it.severity == severity }
}

fun recipeAnalysis(recipe: Recipe, catalog: Catalog, formatter: QuantityFormatter) = RecipeAnalysis(
    issues = RecipeAnalyzer(formatter).analyze(recipe, catalog),
    grain = grainSection(recipe, catalog, formatter),
)

private fun grainSection(recipe: Recipe, catalog: Catalog, formatter: QuantityFormatter): GrainSection? {
    if (RecipeGrainBill.lines(recipe, catalog).isEmpty()) return null
    val result = try {
        RecipeGrainBill.calculate(recipe, catalog, formatter)
    } catch (error: InvalidInputException) {
        return GrainSection.Invalid(error.issues.map { it.message })
    }
    return when (result) {
        is CalculationResult.NonCalculable -> GrainSection.NotCalculable(result.missing.map { it.label })
        is CalculationResult.Computed -> GrainSection.Computed(
            shares = result.value.shares.map {
                GrainShare(it.name, formatter.mass(it.mass), formatter.percent(it.percent))
            },
            total = formatter.mass(result.value.totalMass),
            perLiter = result.value.kilogramsPerLiter?.let(formatter::kilogramsPerLiter),
            explanation = result.explanation,
        )
    }
}
