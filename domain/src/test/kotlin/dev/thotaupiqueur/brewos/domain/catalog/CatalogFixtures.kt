package dev.thotaupiqueur.brewos.domain.catalog

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange
import java.time.LocalDate

/** Minimal fictitious entries. None of these values describes a real product. */
internal object CatalogFixtures {
    val verifiedSource = DataSource(
        title = "Fiche",
        reliability = Reliability.MANUFACTURER,
        url = "https://example.org",
        verifiedOn = LocalDate.of(2026, 1, 1),
    )
    val indicativeSource = DataSource(title = "Indicatif", reliability = Reliability.INDICATIVE)

    fun malt(
        id: String = "m1",
        name: String = "Malt",
        sourceIds: List<String> = listOf("s.ok"),
        dataNotes: String? = null,
    ) = MaltEntry(id = id, name = name, category = MaltCategory.BASE, sourceIds = sourceIds, dataNotes = dataNotes)

    fun hop(id: String = "h1") = HopEntry(id = id, name = "Houblon", sourceIds = listOf("s.ok"))

    fun yeast(id: String = "y1") = YeastEntry(
        id = id,
        name = "Levure",
        type = "type",
        form = YeastForm.DRY,
        sourceIds = listOf("s.ok"),
    )

    fun additive(id: String = "a1", sourceIds: List<String> = listOf("s.ok"), dataNotes: String? = null) =
        AdditiveEntry(id = id, name = "Ajout", category = "c", sourceIds = sourceIds, dataNotes = dataNotes)

    fun water(id: String = "w1") = WaterProfileEntry(id = id, name = "Eau", sourceIds = listOf("s.ok"))

    fun style(id: String = "st1", sourceIds: List<String> = listOf("s.ok")) = BeerStyle(
        id = id,
        code = "X",
        name = "Style",
        category = "c",
        originalGravity = ValueRange(1.0, 2.0),
        finalGravity = ValueRange(1.0, 2.0),
        ibu = ValueRange(1.0, 2.0),
        srm = ValueRange(1.0, 2.0),
        abvPercent = ValueRange(1.0, 2.0),
        sourceIds = sourceIds,
    )

    fun catalog(
        sources: Map<String, DataSource> = mapOf("s.ok" to verifiedSource, "s.ind" to indicativeSource),
        malts: List<MaltEntry> = emptyList(),
        hops: List<HopEntry> = emptyList(),
        yeasts: List<YeastEntry> = emptyList(),
        additives: List<AdditiveEntry> = emptyList(),
        waterProfiles: List<WaterProfileEntry> = emptyList(),
        styles: List<BeerStyle> = emptyList(),
    ) = Catalog("test", sources, malts, hops, yeasts, additives, waterProfiles, styles)
}
