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
)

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
 * Turns published results into a profile. For each parameter only the most recent result counts: if
 * it is a threshold ("<5") or in an unexpected unit, the value stays absent. An older number is
 * never put in its place, and nothing is derived from another parameter.
 */
object WaterImportBuilder {
    private val number = Regex("""\d+([.,]\d+)?""")

    fun build(sector: WaterSector, samples: List<WaterSample>, consultedOn: LocalDate, id: String): WaterImport {
        val notes = mutableListOf<String>()
        val values = mutableMapOf<WaterParameter, SourcedValue>()
        for (parameter in WaterParameter.entries) {
            val latest = samples
                .filter { it.parameterCode == parameter.code }
                .maxByOrNull { instantOf(it.sampledAt) }
            if (latest == null) {
                notes.add("${parameter.label} : aucun résultat publié pour ce réseau.")
                continue
            }
            val day = instantOf(latest.sampledAt).atOffset(ZoneOffset.UTC).toLocalDate()
            val text = latest.text.trim()
            when {
                latest.unitCode !in parameter.unitCodes ->
                    notes.add("${parameter.label} : unité inattendue (code ${latest.unitCode}), valeur non reprise.")
                !number.matches(text) ->
                    notes.add("${parameter.label} : dernier résultat « $text » du $day, sans valeur exploitable.")
                else -> values[parameter] = SourcedValue(
                    text.replace(',', '.').toDouble(),
                    source(sector, latest, day, consultedOn),
                )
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
        )
        return WaterImport(profile, notes)
    }

    private fun instantOf(text: String): Instant = try {
        Instant.parse(text)
    } catch (error: java.time.format.DateTimeParseException) {
        throw WaterSourceException("Date de prélèvement illisible : « $text ».", error)
    }

    private fun source(sector: WaterSector, sample: WaterSample, day: LocalDate, consultedOn: LocalDate) = DataSource(
        title = "Hub'Eau, qualité de l'eau potable (contrôle sanitaire)",
        reliability = Reliability.BIBLIOGRAPHIC,
        reference = "Réseau ${sector.networkCode} (${sector.networkName}), commune ${sector.communeCode} ; " +
            "prélèvement ${sample.sampleCode} du $day.",
        url = "https://hubeau.eaufrance.fr/page/api-qualite-eau-potable",
        verifiedOn = consultedOn,
    )
}
