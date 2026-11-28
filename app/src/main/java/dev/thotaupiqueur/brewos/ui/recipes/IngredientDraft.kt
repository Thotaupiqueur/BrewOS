package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import java.text.Collator
import java.util.Locale

data class CatalogChoice(val id: String, val name: String)

fun catalogChoices(catalog: Catalog, kind: IngredientKind): List<CatalogChoice> {
    val order = Collator.getInstance(Locale.FRANCE)
    return entryChoices(catalog, kind).sortedWith { a, b -> order.compare(a.name, b.name) }
}

private fun entryChoices(catalog: Catalog, kind: IngredientKind): List<CatalogChoice> = when (kind) {
    IngredientKind.MALT -> catalog.malts.map { CatalogChoice(it.id, it.name) }
    IngredientKind.HOP -> catalog.hops.map { CatalogChoice(it.id, it.name) }
    IngredientKind.YEAST -> catalog.yeasts.map { CatalogChoice(it.id, it.name) }
    IngredientKind.ADDITIVE -> catalog.additives.map { CatalogChoice(it.id, it.name) }
}

private val AMOUNT = NumberRule(0.0, 100_000.0, excludesMin = true)
private val ALPHA = NumberRule(0.0, 40.0, "%", excludesMin = true)
private val TIMING = NumberRule(0.0, 1000.0, "min", wholeNumber = true)
private val TEMPERATURE = NumberRule(0.0, 100.0, "°C")
private val DRY_HOP_DAYS = NumberRule(0.0, 60.0, "j")
private val EXTRACT = NumberRule(0.0, 100.0, "%", excludesMin = true)
private val MOISTURE = NumberRule(0.0, 100.0, "%")
private val COLOR = NumberRule(0.0, 3000.0, "EBC")
private val ATTENUATION = NumberRule(0.0, 100.0, "%", excludesMin = true)

/**
 * One ingredient line being edited, in base units. No technical value is ever filled in from the
 * catalogue: only the name is copied.
 */
data class IngredientDraft(
    val lineId: String,
    val isNew: Boolean,
    val kind: IngredientKind,
    /** Null for a custom ingredient. */
    val catalogId: String?,
    val name: String,
    val amount: String,
    val unit: AmountUnit,
    val stage: IngredientStage,
    val timing: String = "",
    val temperature: String = "",
    val duration: String = "",
    val alpha: String = "",
    val note: String = "",
    val extract: String = "",
    val moisture: String = "",
    val color: String = "",
    val attenuation: String = "",
    /** Origin of the technical values typed on this line. */
    val source: String = "",
) {
    val stageChoices: List<IngredientStage>
        get() = when (kind) {
            IngredientKind.MALT -> listOf(IngredientStage.MASH, IngredientStage.BOIL)
            IngredientKind.HOP -> listOf(
                IngredientStage.FIRST_WORT, IngredientStage.BOIL,
                IngredientStage.WHIRLPOOL, IngredientStage.DRY_HOP,
            )
            IngredientKind.YEAST -> listOf(IngredientStage.FERMENTATION)
            IngredientKind.ADDITIVE -> listOf(
                IngredientStage.MASH, IngredientStage.BOIL, IngredientStage.WHIRLPOOL,
                IngredientStage.FERMENTATION, IngredientStage.PACKAGING,
            )
        }

    val unitChoices: List<AmountUnit>
        get() = when (kind) {
            IngredientKind.MALT -> listOf(AmountUnit.KILOGRAMS, AmountUnit.GRAMS)
            IngredientKind.HOP, IngredientKind.YEAST -> listOf(AmountUnit.GRAMS)
            IngredientKind.ADDITIVE -> AmountUnit.entries
        }

    private val isHop get() = kind == IngredientKind.HOP
    val showsTiming get() = isHop && (stage == IngredientStage.BOIL || stage == IngredientStage.WHIRLPOOL)
    val showsTemperature get() = isHop && stage == IngredientStage.WHIRLPOOL
    val showsDuration get() = isHop && stage == IngredientStage.DRY_HOP
    val showsAlpha get() = isHop && stage != IngredientStage.DRY_HOP
    val showsLotValues get() = kind == IngredientKind.MALT
    val showsAttenuation get() = kind == IngredientKind.YEAST
    val showsSource get() = showsLotValues || showsAttenuation || showsAlpha

    fun withKind(kind: IngredientKind): IngredientDraft = if (kind == this.kind) {
        this
    } else {
        IngredientDraft.new(lineId, kind).copy(
            isNew = isNew,
            name = if (isNew) "" else name,
            amount = amount,
            note = note,
        )
    }

    /** Lot values typed for another product are cleared: they belong to a package. */
    fun withCatalogSelection(id: String?, choices: List<CatalogChoice>): IngredientDraft =
        if (id == catalogId) {
            this
        } else {
            copy(
                catalogId = id,
                name = choices.find { it.id == id }?.name ?: name,
                alpha = "", extract = "", moisture = "", color = "", attenuation = "", source = "",
            )
        }

    /** The fields that do not apply to the new stage are cleared. */
    fun withStage(stage: IngredientStage): IngredientDraft {
        val changed = copy(stage = stage)
        return changed.copy(
            timing = if (changed.showsTiming) timing else "",
            temperature = if (changed.showsTemperature) temperature else "",
            duration = if (changed.showsDuration) duration else "",
        )
    }

    /** The catalogue range, as a landmark only. */
    fun alphaHint(catalog: Catalog, formatter: QuantityFormatter): String? {
        if (!isHop) return null
        val entry = catalogId?.let { catalog.hop(it) } ?: return null
        val range = entry.alphaAcidPercent ?: return null
        val label = catalog.rangeLabel(entry).replaceFirstChar(Char::uppercase)
        return "$label : " + formatter.numberRange(range, "%", maxDecimals = 1)
    }

    fun errors(): List<String> = buildList {
        if (name.isBlank()) add("Le nom est obligatoire.")
        fun check(label: String, text: String, rule: NumberRule) {
            rule.problem(text)?.let { add("$label : $it") }
        }
        check("Quantité", amount, AMOUNT)
        if (showsAlpha) check("Acide alpha", alpha, ALPHA)
        if (showsTiming) check("Durée", timing, TIMING)
        if (showsTemperature) check("Température", temperature, TEMPERATURE)
        if (showsDuration) check("Durée du dry hop", duration, DRY_HOP_DAYS)
        if (showsLotValues) {
            check("Extrait sur sec", extract, EXTRACT)
            check("Humidité", moisture, MOISTURE)
            check("Couleur", color, COLOR)
        }
        if (showsAttenuation) check("Atténuation", attenuation, ATTENUATION)
    }

    fun toIngredient(): RecipeIngredient? {
        if (errors().isNotEmpty()) return null
        fun value(shown: Boolean, text: String) = if (shown) NumberInput.parse(text) else null
        return RecipeIngredient(
            id = lineId,
            kind = kind,
            name = name.trim(),
            stage = stage,
            catalogId = catalogId,
            amount = NumberInput.parse(amount),
            unit = unit,
            timingMinutes = value(showsTiming, timing)?.toInt(),
            temperatureC = value(showsTemperature, temperature),
            durationDays = value(showsDuration, duration),
            alphaAcidPercent = value(showsAlpha, alpha),
            note = note.trim().ifEmpty { null },
            extractDryBasisPercent = value(showsLotValues, extract),
            moisturePercent = value(showsLotValues, moisture),
            colorEbc = value(showsLotValues, color),
            attenuationPercent = value(showsAttenuation, attenuation),
            propertiesSource = if (showsSource) source.trim().ifEmpty { null } else null,
        )
    }

    companion object {
        fun new(lineId: String, kind: IngredientKind = IngredientKind.MALT) = IngredientDraft(
            lineId = lineId,
            isNew = true,
            kind = kind,
            catalogId = null,
            name = "",
            amount = "",
            unit = if (kind == IngredientKind.MALT) AmountUnit.KILOGRAMS else AmountUnit.GRAMS,
            stage = when (kind) {
                IngredientKind.MALT -> IngredientStage.MASH
                IngredientKind.HOP -> IngredientStage.BOIL
                IngredientKind.YEAST, IngredientKind.ADDITIVE -> IngredientStage.FERMENTATION
            },
        )

        fun of(line: RecipeIngredient) = IngredientDraft(
            lineId = line.id,
            isNew = false,
            kind = line.kind,
            catalogId = line.catalogId,
            name = line.name,
            amount = NumberInput.text(line.amount),
            unit = line.unit,
            stage = line.stage,
            timing = line.timingMinutes?.toString().orEmpty(),
            temperature = NumberInput.text(line.temperatureC),
            duration = NumberInput.text(line.durationDays),
            alpha = NumberInput.text(line.alphaAcidPercent),
            note = line.note.orEmpty(),
            extract = NumberInput.text(line.extractDryBasisPercent),
            moisture = NumberInput.text(line.moisturePercent),
            color = NumberInput.text(line.colorEbc),
            attenuation = NumberInput.text(line.attenuationPercent),
            source = line.propertiesSource.orEmpty(),
        )
    }
}
