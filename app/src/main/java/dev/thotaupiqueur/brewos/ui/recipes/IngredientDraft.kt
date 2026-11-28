package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.calculation.YeastPitchCalculator
import dev.thotaupiqueur.brewos.core.calculation.YeastPitchInput
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import java.text.Collator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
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

// Typing guards only, like the other bounds of the editor (A-026): not brewing limits.
private val PACKAGES = NumberRule(0.0, 100.0, excludesMin = true, wholeNumber = true)
private val CELLS = NumberRule(0.0, 10_000.0, excludesMin = true)
private val STARTER_VOLUME = NumberRule(0.0, 100.0, "L", excludesMin = true)
private val STARTER_GRAVITY = NumberRule(0.990, 1.200, isGravity = true)

private val frenchDate = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

/** A date typed as 28/10/2026 or 2026-10-28; null when blank or unreadable. */
internal fun parseDay(text: String): LocalDate? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    return runCatching { LocalDate.parse(trimmed, frenchDate) }.getOrNull()
        ?: runCatching { LocalDate.parse(trimmed) }.getOrNull()
}

private const val NOT_MODELLED = "non estimée, aucun modèle sourcé n'est intégré"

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
    val yeastForm: YeastPitchForm? = null,
    val packages: String = "",
    /** Billions of cells per package, as printed on the label. */
    val cells: String = "",
    /** Manufacturing date, typed as 28/10/2026. */
    val manufactured: String = "",
    val starterVolume: String = "",
    val starterGravity: String = "",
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
            IngredientKind.HOP -> listOf(AmountUnit.GRAMS)
            IngredientKind.YEAST -> listOf(AmountUnit.GRAMS, AmountUnit.MILLILITERS)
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
    val showsYeast get() = kind == IngredientKind.YEAST
    val showsStarter get() = showsYeast && yeastForm == YeastPitchForm.STARTER

    /** Starter values are cleared when the yeast is no longer a starter. */
    fun withYeastForm(form: YeastPitchForm?): IngredientDraft {
        val changed = copy(yeastForm = form)
        return if (changed.showsStarter) changed else changed.copy(starterVolume = "", starterGravity = "")
    }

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
                cells = "", manufactured = "",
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

    /**
     * What can be said about this yeast now: the cells printed on the label, the age, and in words
     * what BrewOS does not estimate. Values from the catalogue stay landmarks.
     */
    fun yeastFeedback(catalog: Catalog, formatter: QuantityFormatter, today: LocalDate): List<String> {
        if (!showsYeast) return emptyList()
        val line = toIngredient(today) ?: return emptyList()
        val calculator = YeastPitchCalculator(formatter)
        val labelled = calculator.labelledCells(
            YeastPitchInput(
                line.packageCount,
                line.cellsPerPackageBillions?.let { value ->
                    SourcedValue(value, line.propertiesSource?.let { DataSource(it, Reliability.USER_ENTERED) })
                },
                volume = null,
                originalGravity = null,
            ),
        )
        return buildList {
            add(
                when (labelled) {
                    is CalculationResult.Computed ->
                        "Cellules annoncées : ${formatter.number(labelled.value, maxDecimals = 1)}" +
                            "${QuantityFormatter.UNIT_SEPARATOR}milliards (étiquette, à la fabrication)"
                    is CalculationResult.NonCalculable ->
                        "Cellules annoncées : non calculable, il manque : " +
                            labelled.missing.joinToString(" ; ") { it.label }
                },
            )
            YeastPitchCalculator.ageInDays(line.manufacturedOn, today)?.let {
                add("Âge : $it${QuantityFormatter.UNIT_SEPARATOR}jours depuis la fabrication")
            }
            add("Viabilité : $NOT_MODELLED")
            if (showsStarter) add("Croissance du starter : $NOT_MODELLED")
            val entry = catalogId?.let { catalog.yeast(it) }
            entry?.fermentationTemperatureC?.let { range ->
                val label = "Plage de température " + catalog.rangeLabel(entry).removePrefix("plage ")
                add("$label : " + formatter.numberRange(range, "°C", maxDecimals = 1))
            }
        }
    }

    fun errors(today: LocalDate = LocalDate.now()): List<String> = buildList {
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
        if (showsYeast) {
            check("Nombre de paquets", packages, PACKAGES)
            check("Cellules par paquet", cells, CELLS)
            if (manufactured.isNotBlank()) {
                val day = parseDay(manufactured)
                when {
                    day == null -> add("Date de fabrication : date attendue, par exemple 28/10/2026.")
                    day.isAfter(today) -> add("Date de fabrication : elle ne peut pas être dans le futur.")
                }
            }
        }
        if (showsStarter) {
            check("Volume du starter", starterVolume, STARTER_VOLUME)
            check("Densité du starter", starterGravity, STARTER_GRAVITY)
        }
    }

    fun toIngredient(today: LocalDate = LocalDate.now()): RecipeIngredient? {
        if (errors(today).isNotEmpty()) return null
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
            yeastForm = if (showsYeast) yeastForm else null,
            packageCount = value(showsYeast, packages)?.toInt(),
            cellsPerPackageBillions = value(showsYeast, cells),
            manufacturedOn = if (showsYeast) parseDay(manufactured) else null,
            starterVolumeLiters = value(showsStarter, starterVolume),
            starterGravity = value(showsStarter, starterGravity),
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
            yeastForm = line.yeastForm,
            packages = line.packageCount?.toString().orEmpty(),
            cells = NumberInput.text(line.cellsPerPackageBillions),
            manufactured = line.manufacturedOn?.format(frenchDate).orEmpty(),
            starterVolume = NumberInput.text(line.starterVolumeLiters),
            starterGravity = NumberInput.gravityText(line.starterGravity),
        )
    }
}
