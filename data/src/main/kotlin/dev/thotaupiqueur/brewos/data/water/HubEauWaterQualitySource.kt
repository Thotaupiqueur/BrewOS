package dev.thotaupiqueur.brewos.data.water

import dev.thotaupiqueur.brewos.data.catalog.HttpCatalogFetcher
import dev.thotaupiqueur.brewos.domain.water.WaterImport
import dev.thotaupiqueur.brewos.domain.water.WaterImportBuilder
import dev.thotaupiqueur.brewos.domain.water.WaterParameter
import dev.thotaupiqueur.brewos.domain.water.WaterQualitySource
import dev.thotaupiqueur.brewos.domain.water.WaterSample
import dev.thotaupiqueur.brewos.domain.water.WaterSector
import dev.thotaupiqueur.brewos.domain.water.WaterSourceException
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.time.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Hub'Eau « Qualité de l'eau potable » (French public sanitary control). Open API without a key:
 * only the commune searched for and the network chosen are sent.
 *
 * The API answers 206 for a page of a longer list, which is a success.
 */
class HubEauWaterQualitySource(
    private val currentYear: () -> Int = { LocalDate.now().year },
    private val fetch: (URI) -> String = HttpCatalogFetcher(
        timeoutMillis = TIMEOUT_MILLIS,
        acceptedStatuses = setOf(200, 206),
    )::fetch,
) : WaterQualitySource {

    override fun searchSectors(query: String): List<WaterSector> {
        val text = query.trim()
        if (text.length < MINIMUM_QUERY) {
            throw WaterSourceException("Saisissez au moins $MINIMUM_QUERY caractères.")
        }
        val filter = if (inseeCode.matches(text)) "code_commune" else "nom_commune"
        val year = currentYear()
        // The year is required: without it the service times out or answers 502. Early in a year,
        // its list may not be published yet.
        val records = sequenceOf(year, year - 1)
            .map { networks("$filter=${encode(text)}", it) }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
        // A name may match several communes: each keeps the networks of its latest listed year.
        return records
            .groupBy { it.communeCode }
            .flatMap { (_, records) ->
                val latest = records.maxOf { it.year.toIntOrNull() ?: 0 }
                records.filter { (it.year.toIntOrNull() ?: 0) == latest }
            }
            .map {
                WaterSector(
                    communeCode = it.communeCode,
                    communeName = it.communeName,
                    district = it.district?.trim()?.takeIf { name -> name.isNotEmpty() && name != "-" },
                    networkCode = it.networkCode,
                    networkName = it.networkName,
                    year = it.year.toIntOrNull(),
                    supplySince = it.supplySince,
                )
            }
            .distinct()
            .sortedWith(compareBy({ it.communeName }, { it.district.orEmpty() }, { it.networkName }))
    }

    private fun networks(filter: String, year: Int): List<NetworkRecord> {
        val page = get<NetworkRecord>("communes_udi?$filter&annee=$year&size=$SEARCH_SIZE")
        if (page.next != null) {
            throw WaterSourceException("Recherche trop large : précisez le nom ou saisissez le code INSEE.")
        }
        return page.data
    }

    /** One request per parameter, so that rarely measured ions are not pushed out of the page. */
    override fun fetchProfile(sector: WaterSector, consultedOn: LocalDate, id: String): WaterImport {
        val samples = WaterParameter.entries.flatMap { parameter ->
            get<ResultRecord>(
                "resultats_dis?code_commune=${encode(sector.communeCode)}" +
                    "&code_reseau=${encode(sector.networkCode)}&code_parametre=${parameter.code}" +
                    "&size=$RESULT_SIZE&sort=desc&fields=$FIELDS",
            ).data.mapNotNull { it.toSample() }
        }
        return WaterImportBuilder.build(sector, samples, consultedOn, id)
    }

    private inline fun <reified T> get(path: String): Page<T> {
        val text = try {
            fetch(URI.create(BASE + path))
        } catch (error: IOException) {
            throw WaterSourceException("Hub'Eau est indisponible : ${error.message}", error)
        }
        return try {
            json.decodeFromString<Page<T>>(text)
        } catch (error: SerializationException) {
            throw WaterSourceException("Réponse de Hub'Eau illisible.", error)
        } catch (error: IllegalArgumentException) {
            throw WaterSourceException("Réponse de Hub'Eau illisible.", error)
        }
    }

    private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8")

    @Serializable
    private data class Page<T>(val data: List<T>, val next: String? = null)

    @Serializable
    private data class NetworkRecord(
        @SerialName("code_commune") val communeCode: String,
        @SerialName("nom_commune") val communeName: String,
        @SerialName("nom_quartier") val district: String? = null,
        @SerialName("code_reseau") val networkCode: String,
        @SerialName("nom_reseau") val networkName: String,
        @SerialName("annee") val year: String,
        @SerialName("debut_alim") val supplySince: String? = null,
    )

    @Serializable
    private data class ResultRecord(
        @SerialName("code_parametre") val parameterCode: String,
        @SerialName("code_unite") val unitCode: String? = null,
        /**
         * The printed result. `resultat_numerique` is deliberately not read: it holds 0 for a result
         * below a threshold such as "<5".
         */
        @SerialName("resultat_alphanumerique") val text: String? = null,
        @SerialName("date_prelevement") val sampledAt: String? = null,
        @SerialName("code_prelevement") val sampleCode: String? = null,
        @SerialName("code_lieu_analyse") val analysisPlaceCode: String? = null,
    ) {
        fun toSample(): WaterSample? {
            if (sampledAt == null) return null
            return WaterSample(
                parameterCode, unitCode.orEmpty(), text.orEmpty(), sampledAt, sampleCode.orEmpty(),
                analysisPlaceCode,
            )
        }
    }

    private companion object {
        const val BASE = "https://hubeau.eaufrance.fr/api/v1/qualite_eau_potable/"
        const val FIELDS = "code_parametre,code_unite,resultat_alphanumerique,date_prelevement," +
            "code_prelevement,code_lieu_analyse"
        const val MINIMUM_QUERY = 2
        const val SEARCH_SIZE = 2000
        const val RESULT_SIZE = 5
        const val TIMEOUT_MILLIS = 30_000
        val inseeCode = Regex("""\d[0-9AB]\d{3}""")
        val json = Json { ignoreUnknownKeys = true }
    }
}
