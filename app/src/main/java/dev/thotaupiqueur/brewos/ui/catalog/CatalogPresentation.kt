package dev.thotaupiqueur.brewos.ui.catalog

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.search.TextNormalizer
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.core.units.ColorUnit
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.catalog.AdditiveEntry
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.catalog.CatalogEntry
import dev.thotaupiqueur.brewos.domain.catalog.HopEntry
import dev.thotaupiqueur.brewos.domain.catalog.MaltEntry
import dev.thotaupiqueur.brewos.domain.catalog.ProvenanceSummary
import dev.thotaupiqueur.brewos.domain.catalog.WaterProfileEntry
import dev.thotaupiqueur.brewos.domain.catalog.YeastEntry
import dev.thotaupiqueur.brewos.ui.label
import java.text.Collator
import java.util.Locale

data class Fact(val label: String, val value: String)

/** Sheet of a catalogue entry or style. Nothing is computed or completed. */
data class EntryDetail(
    val title: String,
    val subtitle: String?,
    val facts: List<Fact>,
    /** Values the source does not give: they are never estimated. */
    val missing: List<String>,
    val provenance: ProvenanceSummary,
    val sources: List<DataSource>,
    val descriptors: List<String> = emptyList(),
    val usage: String? = null,
    val notes: String? = null,
)

/** Collects the known values and names the missing ones, in the same order. */
private class Facts {
    val facts = mutableListOf<Fact>()
    val missing = mutableListOf<String>()

    fun add(label: String, value: String?, missingName: String = label.replaceFirstChar { it.lowercase() }) {
        if (value == null) missing += missingName else facts += Fact(label, value)
    }
}

class CatalogDetailBuilder(private val catalog: Catalog, private val formatter: QuantityFormatter) {

    fun entry(category: CatalogCategory, id: String): EntryDetail? = when (category) {
        CatalogCategory.MALTS -> catalog.malt(id)?.let(::malt)
        CatalogCategory.HOPS -> catalog.hop(id)?.let(::hop)
        CatalogCategory.YEASTS -> catalog.yeast(id)?.let(::yeast)
        CatalogCategory.ADDITIVES -> catalog.additive(id)?.let(::additive)
        CatalogCategory.WATERS -> catalog.waterProfile(id)?.let(::water)
    }

    fun style(id: String): EntryDetail? {
        val style = catalog.style(id) ?: return null
        fun gravity(range: ValueRange) =
            formatter.range(range) { formatter.gravity(Gravity.specificGravity(it)) }
        return detail(
            entry = style,
            subtitle = "BJCP 2021 · ${style.code} · ${style.category}",
            facts = listOf(
                Fact("Densité initiale (DI)", gravity(style.originalGravity)),
                Fact("Densité finale (DF)", gravity(style.finalGravity)),
                Fact("Amertume", formatter.numberRange(style.ibu, "IBU")),
                Fact("Couleur", color(style.ebc)),
                Fact("Alcool", formatter.numberRange(style.abvPercent, "%", maxDecimals = 1)),
            ),
            notes = "Ces plages sont des repères de référence, pas des obligations. La description complète du " +
                "style est dans la source.",
        )
    }

    private fun detail(
        entry: CatalogEntry,
        subtitle: String?,
        facts: List<Fact>,
        missing: List<String> = emptyList(),
        descriptors: List<String> = emptyList(),
        usage: String? = null,
        notes: String? = entry.dataNotes,
    ) = EntryDetail(
        title = entry.name,
        subtitle = subtitle,
        facts = facts,
        missing = missing,
        provenance = catalog.provenanceOf(entry),
        sources = catalog.sourcesFor(entry),
        descriptors = descriptors,
        usage = usage,
        notes = notes,
    )

    private fun malt(malt: MaltEntry): EntryDetail {
        val known = Facts()
        known.add("Catégorie", malt.category.label)
        known.add("Fabricant", malt.maker)
        known.add("Couleur", malt.colorEbc?.let(::color))
        known.add("Extrait (sur sec)", malt.extractDryBasisPercent?.let(::percent))
        known.add("Humidité", malt.moisturePercent?.let(::percent))
        known.add("Indice de Kolbach", malt.kolbachIndexPercent?.let(::percent), "indice de Kolbach")
        known.add("Pouvoir diastasique", malt.diastaticPowerWk?.let { formatter.numberRange(it, "°WK") })
        for (tag in malt.tags) {
            when (tag) {
                "filtration-risk" -> known.add("Repère indicatif", "Risque de colmatage")
                "filtration-aid" -> known.add("Repère indicatif", "Aide à la filtration")
            }
        }
        return detail(malt, malt.maker, known.facts, known.missing, usage = malt.usageNotes)
    }

    private fun hop(hop: HopEntry): EntryDetail {
        val known = Facts()
        known.add("Origine", hop.origin)
        known.add("Acides alpha", hop.alphaAcidPercent?.let(::percent))
        known.add("Acides bêta", hop.betaAcidPercent?.let(::percent))
        known.add("Cohumulone (part de l'alpha)", hop.cohumulonePercentOfAlpha?.let(::percent))
        known.add("Huiles totales", hop.totalOilMlPer100g?.let { formatter.numberRange(it, "mL/100 g") })
        val missing = known.missing +
            if (hop.aromaDescriptors.isEmpty()) listOf("descripteurs d'arôme") else emptyList()
        return detail(hop, hop.origin, known.facts, missing, descriptors = hop.aromaDescriptors)
    }

    private fun yeast(yeast: YeastEntry): EntryDetail {
        val known = Facts()
        known.add("Type", yeast.type)
        known.add("Forme", yeast.form.label)
        known.add("Fabricant", yeast.maker)
        known.add("Température de fermentation", yeast.fermentationTemperatureC?.let(::temperature))
        known.add("Atténuation apparente", yeast.apparentAttenuationPercent?.let(::percent))
        known.add("Floculation", yeast.flocculation)
        known.add("Dosage fabricant", yeast.dosageGramsPerHectoliter?.let { formatter.numberRange(it, "g/hL") })
        // The catalogue format has no field for it.
        return detail(yeast, yeast.maker, known.facts, known.missing + "tolérance à l'alcool")
    }

    private fun additive(additive: AdditiveEntry) = detail(
        additive,
        additive.category,
        listOf(Fact("Catégorie", additive.category)),
        missing = listOf("toute donnée technique"),
        usage = additive.usageNotes,
    )

    private fun water(water: WaterProfileEntry): EntryDetail {
        val known = Facts()
        fun ion(label: String, value: Double?, missingName: String = label.replaceFirstChar { it.lowercase() }) =
            known.add(label, value?.let { formatter.measure(it, "mg/L") }, missingName)
        ion("Calcium (Ca²⁺)", water.calciumMgPerL)
        ion("Magnésium (Mg²⁺)", water.magnesiumMgPerL)
        ion("Sodium (Na⁺)", water.sodiumMgPerL)
        ion("Sulfates (SO₄²⁻)", water.sulfateMgPerL)
        ion("Chlorures (Cl⁻)", water.chlorideMgPerL)
        ion("Bicarbonates (HCO₃⁻)", water.bicarbonateMgPerL)
        known.add("pH", water.ph?.let { formatter.number(it, maxDecimals = 2) }, "pH")
        known.add("Dureté totale", water.totalHardnessFrenchDegrees?.let { formatter.measure(it, "°f", 1) })
        known.add(
            "Alcalinité (TAC)",
            water.alkalinityFrenchDegrees?.let { formatter.measure(it, "°f", 1) },
            "alcalinité (TAC)",
        )
        known.add("Chlore résiduel", water.residualChlorineMgPerL?.let { formatter.numberRange(it, "mg/L") })
        return detail(water, "Profil d'eau", known.facts, known.missing)
    }

    private fun percent(range: ValueRange) = formatter.numberRange(range, "%", maxDecimals = 1)

    private fun color(ebc: ValueRange): String = when (formatter.preferences.color) {
        ColorUnit.EBC -> formatter.numberRange(ebc, "EBC", maxDecimals = 1)
        ColorUnit.SRM -> formatter.numberRange(ebc.converted { BeerColor.ebc(it).srm }, "SRM", maxDecimals = 1)
    }

    private fun temperature(celsius: ValueRange): String = when (formatter.preferences.temperature) {
        TemperatureUnit.CELSIUS -> formatter.numberRange(celsius, "°C", maxDecimals = 1)
        TemperatureUnit.FAHRENHEIT -> formatter.numberRange(
            celsius.converted { Temperature.celsius(it).fahrenheit }, "°F", maxDecimals = 1,
        )
    }

    private fun ValueRange.converted(convert: (Double) -> Double) =
        ValueRange(min?.let(convert), max?.let(convert))
}

data class CatalogRow(val id: String, val title: String, val subtitle: String, val provenance: ProvenanceSummary)

private fun frenchOrder(): Comparator<String> {
    val collator = Collator.getInstance(Locale.FRANCE)
    return Comparator { a, b -> collator.compare(a, b) }
}

/** Rows of a category, by name. The search ignores accents and requires every word. */
fun categoryRows(catalog: Catalog, category: CatalogCategory, query: String): List<CatalogRow> {
    fun row(entry: CatalogEntry, subtitle: String, searchable: List<String?>) =
        CatalogRow(entry.id, entry.name, subtitle, catalog.provenanceOf(entry)) to
            TextNormalizer.fold((listOf(entry.name) + searchable).filterNotNull().joinToString(" "))

    val rows = when (category) {
        CatalogCategory.MALTS -> catalog.malts.map {
            val subtitle = listOfNotNull(it.maker, it.category.label).joinToString(" · ")
            row(it, subtitle, listOf(it.maker, it.category.label))
        }
        CatalogCategory.HOPS -> catalog.hops.map {
            row(it, it.origin ?: "Houblon", listOf(it.origin) + it.aromaDescriptors)
        }
        CatalogCategory.YEASTS -> catalog.yeasts.map {
            val subtitle = listOfNotNull(it.maker, it.form.label).joinToString(" · ")
            row(it, subtitle, listOf(it.maker, it.type, it.form.label))
        }
        CatalogCategory.ADDITIVES -> catalog.additives.map { row(it, it.category, listOf(it.category)) }
        CatalogCategory.WATERS -> catalog.waterProfiles.map { row(it, "Profil d'eau", emptyList()) }
    }
    val tokens = TextNormalizer.tokens(query)
    val order = frenchOrder()
    return rows
        .filter { (_, text) -> tokens.all { it in text } }
        .map { it.first }
        .sortedWith { a, b -> order.compare(a.title, b.title) }
}

data class StyleRow(val id: String, val code: String, val name: String)

data class StyleGroup(val category: String, val styles: List<StyleRow>)

/** Styles grouped by category, in BJCP code order. */
fun styleGroups(catalog: Catalog): List<StyleGroup> = catalog.styles
    .sortedBy { it.code }
    .groupBy { it.category }
    .map { (category, styles) -> StyleGroup(category, styles.map { StyleRow(it.id, it.code, it.name) }) }
    .sortedBy { it.category }
