package dev.thotaupiqueur.brewos.domain.catalog

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import java.time.LocalDate

/** Provenance of one entry, summarised for display. */
data class ProvenanceSummary(
    /** Reliability of the weakest source. */
    val reliability: Reliability,
    /** True when every source of the entry has a verification date. */
    val isVerified: Boolean,
    /** Oldest verification date among the dated sources. */
    val verifiedOn: LocalDate?,
) {
    val isIndicative: Boolean get() = reliability == Reliability.INDICATIVE
}

data class Catalog(
    val catalogVersion: String,
    val sources: Map<String, DataSource>,
    val malts: List<MaltEntry>,
    val hops: List<HopEntry>,
    val yeasts: List<YeastEntry>,
    val additives: List<AdditiveEntry>,
    val waterProfiles: List<WaterProfileEntry>,
    val styles: List<BeerStyle>,
) {
    /** Every entry of every kind. */
    val entries: List<CatalogEntry> get() = malts + hops + yeasts + additives + waterProfiles + styles

    fun malt(id: String): MaltEntry? = malts.find { it.id == id }
    fun hop(id: String): HopEntry? = hops.find { it.id == id }
    fun yeast(id: String): YeastEntry? = yeasts.find { it.id == id }
    fun additive(id: String): AdditiveEntry? = additives.find { it.id == id }
    fun waterProfile(id: String): WaterProfileEntry? = waterProfiles.find { it.id == id }
    fun style(id: String): BeerStyle? = styles.find { it.id == id }

    /** Known sources of an entry, in the entry's order. */
    fun sourcesFor(entry: CatalogEntry): List<DataSource> = entry.sourceIds.mapNotNull { sources[it] }

    /** How to name a range of [entry]: it is the manufacturer's only when every source is. */
    fun rangeLabel(entry: CatalogEntry): String {
        val found = sourcesFor(entry)
        return if (found.isNotEmpty() && found.all { it.reliability == Reliability.MANUFACTURER }) {
            "plage du fabricant"
        } else {
            "plage indicative du catalogue"
        }
    }

    fun provenanceOf(entry: CatalogEntry): ProvenanceSummary {
        val found = sourcesFor(entry)
        val weakest = found.minByOrNull { trustRank(it.reliability) }
            ?: return ProvenanceSummary(Reliability.INDICATIVE, isVerified = false, verifiedOn = null)
        val dates = found.mapNotNull { it.verifiedOn }
        return ProvenanceSummary(
            reliability = weakest.reliability,
            isVerified = dates.size == found.size,
            verifiedOn = dates.minOrNull(),
        )
    }

    companion object {
        val EMPTY = Catalog("", emptyMap(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

        /** From the least trusted (0) to the most trusted. */
        private fun trustRank(reliability: Reliability): Int = when (reliability) {
            Reliability.INDICATIVE -> 0
            Reliability.USER_ENTERED -> 1
            Reliability.BIBLIOGRAPHIC -> 2
            Reliability.MANUFACTURER -> 3
        }
    }
}
