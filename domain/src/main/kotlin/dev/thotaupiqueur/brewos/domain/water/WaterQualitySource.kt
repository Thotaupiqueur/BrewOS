package dev.thotaupiqueur.brewos.domain.water

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.water.WaterIon
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** One distribution network serving a commune, or a district of it. */
data class WaterSector(
    val communeCode: String,
    val communeName: String,
    val district: String?,
    val networkCode: String,
    val networkName: String,
    /** Latest year for which the source lists this network. */
    val year: Int?,
    /** Day, as published, since which the network supplies this commune or district. */
    val supplySince: String? = null,
)

/** Parameters read from the public sanitary control, with the unit codes that are accepted. */
enum class WaterParameter(val code: String, val label: String, val unitCodes: List<String>, val ion: WaterIon?) {
    CALCIUM("1374", "Calcium", listOf("162"), WaterIon.CALCIUM),
    MAGNESIUM("1372", "Magnésium", listOf("320", "162"), WaterIon.MAGNESIUM),
    SODIUM("1375", "Sodium", listOf("162"), WaterIon.SODIUM),
    SULFATE("1338", "Sulfates", listOf("162"), WaterIon.SULFATE),
    CHLORIDE("1337", "Chlorures", listOf("162"), WaterIon.CHLORIDE),
    BICARBONATE("1327", "Bicarbonates (hydrogénocarbonates)", listOf("162"), WaterIon.BICARBONATE),
    TOTAL_ALKALINITY("1347", "Titre alcalimétrique complet (TAC)", listOf("28"), null),
    TOTAL_HARDNESS("1345", "Dureté (titre hydrotimétrique)", listOf("28"), null),
    PH("1302", "pH", listOf("264"), null),
}

/** One result as published: [text] is the printed result, which may be a threshold such as "<5". */
data class WaterSample(
    val parameterCode: String,
    val unitCode: String,
    val text: String,
    /** ISO 8601 date and time. */
    val sampledAt: String,
    val sampleCode: String,
    /** Where the analysis was made, as published: "T" in the field, "L" in a laboratory. */
    val analysisPlaceCode: String? = null,
)

/** What a published text says. A threshold is never a concentration. */
sealed interface PublishedResult {
    data class Measured(val value: Double) : PublishedResult

    /** Below the detection or quantification limit [limit]: the concentration is unknown. */
    data class BelowThreshold(val limit: Double) : PublishedResult

    data class AboveThreshold(val limit: Double) : PublishedResult

    /** "N.M.", free text, or a unit that is not the expected one. */
    data object NotUsable : PublishedResult
}

/** One published result kept with a profile, exactly as published. */
data class WaterObservation(
    val parameter: WaterParameter,
    val publishedText: String,
    val unitCode: String,
    /** ISO 8601 date and time. */
    val sampledAt: String,
    val sampleCode: String,
    val analysisPlaceCode: String? = null,
) {
    val result: PublishedResult
        get() {
            if (unitCode !in parameter.unitCodes) return PublishedResult.NotUsable
            val match = published.matchEntire(publishedText.trim()) ?: return PublishedResult.NotUsable
            val (sign, digits) = match.destructured
            val number = digits.replace(',', '.').toDouble()
            return when (sign) {
                "<" -> PublishedResult.BelowThreshold(number)
                ">" -> PublishedResult.AboveThreshold(number)
                else -> PublishedResult.Measured(number)
            }
        }

    /** Day of the sample, in UTC. */
    val sampledOn: LocalDate get() = sampleInstant(sampledAt).atOffset(ZoneOffset.UTC).toLocalDate()

    private companion object {
        val published = Regex("""([<>]?)\s*(\d+(?:[.,]\d+)?)""")
    }
}

/** Where an imported profile comes from, and the results it was built from. */
data class WaterImportRecord(
    val source: DataSource,
    val consultedOn: LocalDate,
    /** Year for which the source listed the network. */
    val listedYear: Int?,
    val supplySince: String?,
    /** The results of the latest sampling date of each parameter. */
    val observations: List<WaterObservation>,
) {
    fun observationsOf(parameter: WaterParameter) = observations.filter { it.parameter == parameter }

    /** Parameters for which the source published no result for this network. */
    val unpublished: List<WaterParameter>
        get() = WaterParameter.entries.filter { observationsOf(it).isEmpty() }
}

internal fun sampleInstant(text: String): Instant = try {
    Instant.parse(text)
} catch (error: java.time.format.DateTimeParseException) {
    throw WaterSourceException("Date de prélèvement illisible : « $text ».", error)
}

data class WaterImport(
    val profile: WaterProfile,
    /** What could not be imported, and why, in French. */
    val notes: List<String>,
)

/** The source could not be queried, or answered something that cannot be read. */
class WaterSourceException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A public water quality database. Both calls block and may throw [WaterSourceException]. */
interface WaterQualitySource {
    /** [query] is a commune name or a five-character INSEE code (not a postal code). */
    fun searchSectors(query: String): List<WaterSector>

    fun fetchProfile(sector: WaterSector, consultedOn: LocalDate, id: String): WaterImport
}

/**
 * Turns published results into a profile. For each parameter only the results of its most recent
 * sampling date count. A value exists only when they all give the same measured number: a threshold
 * ("<5"), an unexpected unit or two different results leave it absent. An older number is never put
 * in its place, and nothing is derived from another parameter.
 */
object WaterImportBuilder {
    private const val PAGE = "https://hubeau.eaufrance.fr/page/api-qualite-eau-potable"
    private const val TITLE = "Hub'Eau, qualité de l'eau potable (contrôle sanitaire)"

    fun build(sector: WaterSector, samples: List<WaterSample>, consultedOn: LocalDate, id: String): WaterImport {
        val notes = mutableListOf<String>()
        val values = mutableMapOf<WaterParameter, SourcedValue>()
        val observations = mutableListOf<WaterObservation>()
        for (parameter in WaterParameter.entries) {
            val latest = latestOf(parameter, samples)
            if (latest.isEmpty()) {
                notes.add("${parameter.label} : aucun résultat publié pour ce réseau.")
                continue
            }
            observations.addAll(latest)
            val first = latest.first()
            if (latest.map { it.result to it.unitCode }.distinct().size > 1) {
                val texts = latest.joinToString(" et ") { "« ${it.publishedText} »" }
                notes.add("${parameter.label} : résultats différents du ${first.sampledOn} ($texts), aucun n'est retenu.")
                continue
            }
            val result = first.result
            if (result is PublishedResult.Measured) {
                values[parameter] = SourcedValue(result.value, valueSource(sector, first, consultedOn))
            } else {
                notes.add("${parameter.label} : ${explanation(first)}")
            }
        }
        val name = listOfNotNull(sector.communeName, sector.district, sector.networkName).joinToString(" · ")
        val profile = WaterProfile(
            id = id,
            name = name,
            commune = sector.communeName,
            communeCode = sector.communeCode,
            district = sector.district,
            networkCode = sector.networkCode,
            networkName = sector.networkName,
            ions = values.mapNotNull { (parameter, value) -> parameter.ion?.let { it to value } }.toMap(),
            alkalinityFrenchDegrees = values[WaterParameter.TOTAL_ALKALINITY],
            totalHardnessFrenchDegrees = values[WaterParameter.TOTAL_HARDNESS],
            ph = values[WaterParameter.PH],
            notes = "Chaque valeur est le dernier résultat publié pour son paramètre : les dates peuvent différer.",
            importRecord = WaterImportRecord(
                source = networkSource(sector, consultedOn),
                consultedOn = consultedOn,
                listedYear = sector.year,
                supplySince = sector.supplySince,
                observations = observations,
            ),
        )
        return WaterImport(profile, notes)
    }

    /** The distinct results of the most recent sampling date, in an order that does not depend on the answer. */
    private fun latestOf(parameter: WaterParameter, samples: List<WaterSample>): List<WaterObservation> {
        val published = samples.filter { it.parameterCode == parameter.code }
        if (published.isEmpty()) return emptyList()
        val latest = published.maxOf { sampleInstant(it.sampledAt) }
        return published
            .filter { sampleInstant(it.sampledAt) == latest }
            .map {
                WaterObservation(
                    parameter, it.text.trim(), it.unitCode, it.sampledAt, it.sampleCode, it.analysisPlaceCode,
                )
            }
            .distinct()
            .sortedWith(compareBy({ it.sampleCode }, { it.analysisPlaceCode.orEmpty() }, { it.publishedText }))
    }

    /** Why a result that is not a measurement gives no value. */
    private fun explanation(observation: WaterObservation): String {
        val text = observation.publishedText
        val day = observation.sampledOn
        return when (observation.result) {
            is PublishedResult.BelowThreshold ->
                "sous le seuil publié « $text » le $day. La concentration n'est pas connue : ni zéro, ni le seuil."
            is PublishedResult.AboveThreshold ->
                "au-dessus du seuil publié « $text » le $day. La concentration n'est pas connue."
            else -> if (observation.unitCode !in observation.parameter.unitCodes) {
                "unité inattendue (code ${observation.unitCode}), valeur non reprise."
            } else {
                "dernier résultat « $text » du $day, sans valeur exploitable."
            }
        }
    }

    private fun valueSource(sector: WaterSector, observation: WaterObservation, consultedOn: LocalDate) = source(
        "Réseau ${sector.networkCode} (${sector.networkName}), commune ${sector.communeCode} ; " +
            "prélèvement ${observation.sampleCode} du ${observation.sampledOn}.",
        consultedOn,
    )

    private fun networkSource(sector: WaterSector, consultedOn: LocalDate): DataSource {
        val district = sector.district?.let { ", secteur $it" }.orEmpty()
        val year = sector.year?.let { ", liste $it" }.orEmpty()
        return source(
            "Unité de distribution ${sector.networkCode} (${sector.networkName}) ; commune " +
                "${sector.communeName} (INSEE ${sector.communeCode})$district$year. Données du contrôle " +
                "sanitaire, Licence Ouverte 2.0.",
            consultedOn,
        )
    }

    private fun source(reference: String, consultedOn: LocalDate) = DataSource(
        title = TITLE,
        reliability = Reliability.BIBLIOGRAPHIC,
        reference = reference,
        url = PAGE,
        verifiedOn = consultedOn,
    )
}
