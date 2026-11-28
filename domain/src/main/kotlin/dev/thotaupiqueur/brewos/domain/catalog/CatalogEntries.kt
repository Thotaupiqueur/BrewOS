package dev.thotaupiqueur.brewos.domain.catalog

import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.core.units.ValueRange

/**
 * An entry of the read-only catalogue. Every entry names at least one source. A technical value that
 * the source does not give stays null: it is never estimated.
 */
sealed interface CatalogEntry {
    /** Unique across the whole catalogue and stable: recipes refer to it. */
    val id: String
    val name: String
    val sourceIds: List<String>

    /** Discrepancies between sources, interpretations and limits. */
    val dataNotes: String?
}

enum class MaltCategory { BASE, SPECIALTY, CRYSTAL, ROASTED, ADJUNCT, SUGAR, HULLS }

data class MaltEntry(
    override val id: String,
    override val name: String,
    val category: MaltCategory,
    override val sourceIds: List<String>,
    val maker: String? = null,
    val colorEbc: ValueRange? = null,
    val extractDryBasisPercent: ValueRange? = null,
    val moisturePercent: ValueRange? = null,
    val kolbachIndexPercent: ValueRange? = null,
    val diastaticPowerWk: ValueRange? = null,
    val usageNotes: String? = null,
    /** Indicative markers used by empirical analysis rules, such as "filtration-risk". */
    val tags: List<String> = emptyList(),
    override val dataNotes: String? = null,
) : CatalogEntry

data class HopEntry(
    override val id: String,
    override val name: String,
    override val sourceIds: List<String>,
    val origin: String? = null,
    val alphaAcidPercent: ValueRange? = null,
    val betaAcidPercent: ValueRange? = null,
    val cohumulonePercentOfAlpha: ValueRange? = null,
    val totalOilMlPer100g: ValueRange? = null,
    val aromaDescriptors: List<String> = emptyList(),
    override val dataNotes: String? = null,
) : CatalogEntry

enum class YeastForm { DRY, LIQUID }

data class YeastEntry(
    override val id: String,
    override val name: String,
    val type: String,
    val form: YeastForm,
    override val sourceIds: List<String>,
    val maker: String? = null,
    val fermentationTemperatureC: ValueRange? = null,
    val apparentAttenuationPercent: ValueRange? = null,
    val flocculation: String? = null,
    val dosageGramsPerHectoliter: ValueRange? = null,
    override val dataNotes: String? = null,
) : CatalogEntry

data class AdditiveEntry(
    override val id: String,
    override val name: String,
    val category: String,
    override val sourceIds: List<String>,
    val usageNotes: String? = null,
    override val dataNotes: String? = null,
) : CatalogEntry

data class WaterProfileEntry(
    override val id: String,
    override val name: String,
    override val sourceIds: List<String>,
    val calciumMgPerL: Double? = null,
    val magnesiumMgPerL: Double? = null,
    val sodiumMgPerL: Double? = null,
    val sulfateMgPerL: Double? = null,
    val chlorideMgPerL: Double? = null,
    val bicarbonateMgPerL: Double? = null,
    val ph: Double? = null,
    val totalHardnessFrenchDegrees: Double? = null,
    val alkalinityFrenchDegrees: Double? = null,
    val residualChlorineMgPerL: ValueRange? = null,
    override val dataNotes: String? = null,
) : CatalogEntry

data class BeerStyle(
    override val id: String,
    val code: String,
    override val name: String,
    val category: String,
    val originalGravity: ValueRange,
    val finalGravity: ValueRange,
    val ibu: ValueRange,
    val srm: ValueRange,
    val abvPercent: ValueRange,
    override val sourceIds: List<String>,
) : CatalogEntry {
    override val dataNotes: String? get() = null

    /** Reference colour converted from SRM to EBC. */
    val ebc: ValueRange get() = ValueRange(srm.min?.let(::srmToEbc), srm.max?.let(::srmToEbc))

    private fun srmToEbc(value: Double) = BeerColor.srm(value).ebc
}
