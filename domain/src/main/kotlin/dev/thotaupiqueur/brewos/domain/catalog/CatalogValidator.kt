package dev.thotaupiqueur.brewos.domain.catalog

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange

/** Integrity rules of the catalogue. A catalogue that breaks one of them must not be loaded. */
object CatalogValidator {

    /** Every problem found, in French. An empty list means the catalogue is consistent. */
    fun problems(catalog: Catalog): List<String> = buildList {
        checkSources(catalog.sources)
        checkUniqueIds(catalog.entries)
        for (entry in catalog.entries) checkProvenance(catalog, entry)
        checkValues(catalog)
    }

    private fun MutableList<String>.checkSources(sources: Map<String, DataSource>) {
        for ((id, source) in sources.entries.sortedBy { it.key }) {
            if (source.title.isBlank()) add("Source $id : titre vide.")
            val label = verifiedLabel(source.reliability) ?: continue
            if (source.verifiedOn == null) add("Source $id : fiabilité « $label » sans date de vérification.")
            if (source.url.isNullOrBlank()) add("Source $id : fiabilité « $label » sans URL.")
        }
    }

    /** Label of a reliability that claims a checked document, or null for the others. */
    private fun verifiedLabel(reliability: Reliability): String? = when (reliability) {
        Reliability.MANUFACTURER -> "Données du fabricant"
        Reliability.BIBLIOGRAPHIC -> "Source bibliographique"
        Reliability.INDICATIVE, Reliability.USER_ENTERED -> null
    }

    private fun MutableList<String>.checkUniqueIds(entries: List<CatalogEntry>) {
        entries.groupingBy { it.id }.eachCount()
            .filterValues { it > 1 }
            .keys.sorted()
            .forEach { add("Identifiant en double : $it.") }
    }

    private fun MutableList<String>.checkProvenance(catalog: Catalog, entry: CatalogEntry) {
        if (entry.name.isBlank()) add("${entry.id} : nom vide.")
        if (entry.sourceIds.isEmpty()) add("${entry.id} : aucune source.")
        for (sourceId in entry.sourceIds) {
            if (sourceId !in catalog.sources) add("${entry.id} : source inconnue « $sourceId ».")
        }
        // A style has no note field: its numbers come from the cited guideline.
        if (entry !is BeerStyle && catalog.provenanceOf(entry).isIndicative && entry.dataNotes.isNullOrBlank()) {
            add("${entry.id} : entrée indicative sans note expliquant l'origine des données.")
        }
    }

    private fun MutableList<String>.checkValues(catalog: Catalog) {
        for (malt in catalog.malts) {
            checkRange(malt.id, "couleur EBC", malt.colorEbc)
            checkRange(malt.id, "extrait", malt.extractDryBasisPercent)
            checkRange(malt.id, "humidité", malt.moisturePercent)
            checkRange(malt.id, "indice de Kolbach", malt.kolbachIndexPercent)
            checkRange(malt.id, "pouvoir diastasique", malt.diastaticPowerWk)
        }
        for (hop in catalog.hops) {
            checkRange(hop.id, "acides alpha", hop.alphaAcidPercent)
            checkRange(hop.id, "acides bêta", hop.betaAcidPercent)
            checkRange(hop.id, "cohumulone", hop.cohumulonePercentOfAlpha)
            checkRange(hop.id, "huiles totales", hop.totalOilMlPer100g)
        }
        for (yeast in catalog.yeasts) {
            checkRange(yeast.id, "atténuation", yeast.apparentAttenuationPercent)
            checkRange(yeast.id, "dosage", yeast.dosageGramsPerHectoliter)
            checkRange(yeast.id, "température de fermentation", yeast.fermentationTemperatureC, allowNegative = true)
        }
        for (water in catalog.waterProfiles) {
            checkNumber(water.id, "calcium", water.calciumMgPerL)
            checkNumber(water.id, "magnésium", water.magnesiumMgPerL)
            checkNumber(water.id, "sodium", water.sodiumMgPerL)
            checkNumber(water.id, "sulfates", water.sulfateMgPerL)
            checkNumber(water.id, "chlorures", water.chlorideMgPerL)
            checkNumber(water.id, "bicarbonates", water.bicarbonateMgPerL)
            checkNumber(water.id, "pH", water.ph)
            checkNumber(water.id, "dureté totale", water.totalHardnessFrenchDegrees)
            checkNumber(water.id, "alcalinité", water.alkalinityFrenchDegrees)
            checkRange(water.id, "chlore résiduel", water.residualChlorineMgPerL)
        }
        for (style in catalog.styles) {
            checkRange(style.id, "DI", style.originalGravity)
            checkRange(style.id, "DF", style.finalGravity)
            checkRange(style.id, "IBU", style.ibu)
            checkRange(style.id, "SRM", style.srm)
            checkRange(style.id, "ABV", style.abvPercent)
        }
    }

    private fun MutableList<String>.checkRange(
        id: String,
        field: String,
        range: ValueRange?,
        allowNegative: Boolean = false,
    ) {
        if (range == null) return
        if (!range.isValid) {
            add("$id : plage invalide pour « $field ».")
        } else if (!allowNegative && listOfNotNull(range.min, range.max).any { it < 0 }) {
            add("$id : « $field » négatif.")
        }
    }

    private fun MutableList<String>.checkNumber(id: String, field: String, value: Double?) {
        if (value == null) return
        if (!value.isFinite()) {
            add("$id : valeur non finie pour « $field ».")
        } else if (value < 0) {
            add("$id : « $field » négatif.")
        }
    }
}
