package dev.thotaupiqueur.brewos.domain.water

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.WaterProfileEntry

/** A water analysis. Every value that is not known stays absent. Concentrations are in mg/L. */
data class WaterProfile(
    val id: String,
    val name: String,
    val commune: String? = null,
    val communeCode: String? = null,
    /** District or sector of the commune. */
    val district: String? = null,
    val networkCode: String? = null,
    val networkName: String? = null,
    val ions: Map<WaterIon, SourcedValue> = emptyMap(),
    /** Total alkalinity (TAC), in French degrees. */
    val alkalinityFrenchDegrees: SourcedValue? = null,
    val totalHardnessFrenchDegrees: SourcedValue? = null,
    val ph: SourcedValue? = null,
    val notes: String = "",
    /** Null for a profile typed or copied from the catalogue. */
    val importRecord: WaterImportRecord? = null,
) {
    companion object {
        /** Copy of a catalogue profile, with its source and with the same gaps. */
        fun fromCatalog(entry: WaterProfileEntry, catalog: Catalog, id: String): WaterProfile {
            val source: DataSource? = catalog.sourcesFor(entry).firstOrNull()?.let { source ->
                val collected = source.collectedOn ?: return@let source
                val reference = listOfNotNull(source.reference, "Collecté le $collected.").joinToString(" ")
                source.copy(reference = reference, collectedOn = null)
            }
            fun value(number: Double?) = number?.let { SourcedValue(it, source) }
            val ions = listOf(
                WaterIon.CALCIUM to entry.calciumMgPerL,
                WaterIon.MAGNESIUM to entry.magnesiumMgPerL,
                WaterIon.SODIUM to entry.sodiumMgPerL,
                WaterIon.SULFATE to entry.sulfateMgPerL,
                WaterIon.CHLORIDE to entry.chlorideMgPerL,
                WaterIon.BICARBONATE to entry.bicarbonateMgPerL,
            ).mapNotNull { (ion, number) -> value(number)?.let { ion to it } }.toMap()
            return WaterProfile(
                id = id,
                name = entry.name,
                ions = ions,
                alkalinityFrenchDegrees = value(entry.alkalinityFrenchDegrees),
                totalHardnessFrenchDegrees = value(entry.totalHardnessFrenchDegrees),
                ph = value(entry.ph),
                notes = entry.dataNotes.orEmpty(),
            )
        }
    }
}
