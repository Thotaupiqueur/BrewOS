package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.catalog.AdditiveEntry
import dev.thotaupiqueur.brewos.domain.catalog.BeerStyle
import dev.thotaupiqueur.brewos.domain.catalog.HopEntry
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.MaltEntry
import dev.thotaupiqueur.brewos.domain.catalog.WaterProfileEntry
import dev.thotaupiqueur.brewos.domain.catalog.YeastEntry
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Shape of catalog.json (see docs/CATALOG_FORMAT.md in the iOS reference). A property without a
 * default value is required. These records keep serialization out of the domain model.
 */

@Serializable
internal data class CatalogDocument(
    val schemaVersion: Int,
    val catalogVersion: String,
    val sources: Map<String, SourceRecord>,
    val malts: List<MaltRecord>,
    val hops: List<HopRecord>,
    val yeasts: List<YeastRecord>,
    val additives: List<AdditiveRecord>,
    val waterProfiles: List<WaterProfileRecord>,
    val styles: List<StyleRecord>,
)

@Serializable
internal data class SourceRecord(
    val title: String,
    val reliability: ReliabilityRecord,
    val reference: String? = null,
    val url: String? = null,
    val verifiedOn: String? = null,
    /** BrewOS addition to the iOS format. */
    val collectedOn: String? = null,
)

@Serializable
internal enum class ReliabilityRecord(val model: Reliability) {
    @SerialName("manufacturer") MANUFACTURER(Reliability.MANUFACTURER),
    @SerialName("bibliographic") BIBLIOGRAPHIC(Reliability.BIBLIOGRAPHIC),
    @SerialName("indicative") INDICATIVE(Reliability.INDICATIVE),
    @SerialName("userEntered") USER_ENTERED(Reliability.USER_ENTERED),
}

@Serializable
internal data class RangeRecord(val min: Double? = null, val max: Double? = null) {
    fun toModel() = ValueRange(min, max)
}

@Serializable
internal enum class MaltCategoryRecord(val model: MaltCategory) {
    @SerialName("base") BASE(MaltCategory.BASE),
    @SerialName("specialty") SPECIALTY(MaltCategory.SPECIALTY),
    @SerialName("crystal") CRYSTAL(MaltCategory.CRYSTAL),
    @SerialName("roasted") ROASTED(MaltCategory.ROASTED),
    @SerialName("adjunct") ADJUNCT(MaltCategory.ADJUNCT),
    @SerialName("sugar") SUGAR(MaltCategory.SUGAR),
    @SerialName("hulls") HULLS(MaltCategory.HULLS),
}

@Serializable
internal data class MaltRecord(
    val id: String,
    val name: String,
    val category: MaltCategoryRecord,
    val tags: List<String>,
    val sourceIds: List<String>,
    val maker: String? = null,
    val colorEBC: RangeRecord? = null,
    val extractDryBasisPercent: RangeRecord? = null,
    val moisturePercent: RangeRecord? = null,
    val kolbachIndexPercent: RangeRecord? = null,
    val diastaticPowerWK: RangeRecord? = null,
    val usageNotes: String? = null,
    val dataNotes: String? = null,
) {
    fun toModel() = MaltEntry(
        id = id,
        name = name,
        category = category.model,
        sourceIds = sourceIds,
        maker = maker,
        colorEbc = colorEBC?.toModel(),
        extractDryBasisPercent = extractDryBasisPercent?.toModel(),
        moisturePercent = moisturePercent?.toModel(),
        kolbachIndexPercent = kolbachIndexPercent?.toModel(),
        diastaticPowerWk = diastaticPowerWK?.toModel(),
        usageNotes = usageNotes,
        tags = tags,
        dataNotes = dataNotes,
    )
}

@Serializable
internal data class HopRecord(
    val id: String,
    val name: String,
    val aromaDescriptors: List<String>,
    val sourceIds: List<String>,
    val origin: String? = null,
    val alphaAcidPercent: RangeRecord? = null,
    val betaAcidPercent: RangeRecord? = null,
    val cohumulonePercentOfAlpha: RangeRecord? = null,
    val totalOilMlPer100g: RangeRecord? = null,
    val dataNotes: String? = null,
) {
    fun toModel() = HopEntry(
        id = id,
        name = name,
        sourceIds = sourceIds,
        origin = origin,
        alphaAcidPercent = alphaAcidPercent?.toModel(),
        betaAcidPercent = betaAcidPercent?.toModel(),
        cohumulonePercentOfAlpha = cohumulonePercentOfAlpha?.toModel(),
        totalOilMlPer100g = totalOilMlPer100g?.toModel(),
        aromaDescriptors = aromaDescriptors,
        dataNotes = dataNotes,
    )
}

@Serializable
internal enum class YeastFormRecord(val model: YeastForm) {
    @SerialName("dry") DRY(YeastForm.DRY),
    @SerialName("liquid") LIQUID(YeastForm.LIQUID),
}

@Serializable
internal data class YeastRecord(
    val id: String,
    val name: String,
    val type: String,
    val form: YeastFormRecord,
    val sourceIds: List<String>,
    val maker: String? = null,
    val fermentationTemperatureC: RangeRecord? = null,
    val apparentAttenuationPercent: RangeRecord? = null,
    val flocculation: String? = null,
    val dosageGramsPerHectoliter: RangeRecord? = null,
    val dataNotes: String? = null,
) {
    fun toModel() = YeastEntry(
        id = id,
        name = name,
        type = type,
        form = form.model,
        sourceIds = sourceIds,
        maker = maker,
        fermentationTemperatureC = fermentationTemperatureC?.toModel(),
        apparentAttenuationPercent = apparentAttenuationPercent?.toModel(),
        flocculation = flocculation,
        dosageGramsPerHectoliter = dosageGramsPerHectoliter?.toModel(),
        dataNotes = dataNotes,
    )
}

@Serializable
internal data class AdditiveRecord(
    val id: String,
    val name: String,
    val category: String,
    val sourceIds: List<String>,
    val usageNotes: String? = null,
    val dataNotes: String? = null,
) {
    fun toModel() = AdditiveEntry(id, name, category, sourceIds, usageNotes, dataNotes)
}

@Serializable
internal data class WaterProfileRecord(
    val id: String,
    val name: String,
    val sourceIds: List<String>,
    val calciumMgPerL: Double? = null,
    val magnesiumMgPerL: Double? = null,
    val sodiumMgPerL: Double? = null,
    val sulfateMgPerL: Double? = null,
    val chlorideMgPerL: Double? = null,
    val bicarbonateMgPerL: Double? = null,
    val ph: Double? = null,
    val totalHardnessFrenchDegrees: Double? = null,
    val alkalinityFrenchDegrees: Double? = null,
    val residualChlorineMgPerL: RangeRecord? = null,
    val dataNotes: String? = null,
) {
    fun toModel() = WaterProfileEntry(
        id = id,
        name = name,
        sourceIds = sourceIds,
        calciumMgPerL = calciumMgPerL,
        magnesiumMgPerL = magnesiumMgPerL,
        sodiumMgPerL = sodiumMgPerL,
        sulfateMgPerL = sulfateMgPerL,
        chlorideMgPerL = chlorideMgPerL,
        bicarbonateMgPerL = bicarbonateMgPerL,
        ph = ph,
        totalHardnessFrenchDegrees = totalHardnessFrenchDegrees,
        alkalinityFrenchDegrees = alkalinityFrenchDegrees,
        residualChlorineMgPerL = residualChlorineMgPerL?.toModel(),
        dataNotes = dataNotes,
    )
}

@Serializable
internal data class StyleRecord(
    val id: String,
    val code: String,
    val name: String,
    val category: String,
    val originalGravity: RangeRecord,
    val finalGravity: RangeRecord,
    val ibu: RangeRecord,
    val srm: RangeRecord,
    val abvPercent: RangeRecord,
    val sourceIds: List<String>,
) {
    fun toModel() = BeerStyle(
        id = id,
        code = code,
        name = name,
        category = category,
        originalGravity = originalGravity.toModel(),
        finalGravity = finalGravity.toModel(),
        ibu = ibu.toModel(),
        srm = srm.toModel(),
        abvPercent = abvPercent.toModel(),
        sourceIds = sourceIds,
    )
}
