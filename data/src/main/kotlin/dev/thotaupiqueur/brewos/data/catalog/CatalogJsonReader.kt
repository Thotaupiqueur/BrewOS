package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogException
import dev.thotaupiqueur.brewos.domain.catalog.CatalogValidator
import java.net.URI
import java.net.URISyntaxException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Turns the text of catalog.json into a validated [Catalog]. */
internal object CatalogJsonReader {
    private const val SUPPORTED_SCHEMA_VERSION = 1

    fun read(text: String): Catalog {
        // The version is read first: a newer schema may not have the shape decoded below.
        val version = schemaVersion(text)
        if (version != SUPPORTED_SCHEMA_VERSION) {
            throw CatalogException.Invalid(listOf("Version de schéma non prise en charge : $version."))
        }
        // Unknown keys are refused (library default): a misspelt key must not silently drop a value.
        val document = decoding { Json.decodeFromString<CatalogDocument>(text) }

        val problems = mutableListOf<String>()
        val catalog = Catalog(
            catalogVersion = document.catalogVersion,
            sources = document.sources.mapValues { (id, record) -> toSource(id, record, problems) },
            malts = document.malts.map { it.toModel() },
            hops = document.hops.map { it.toModel() },
            yeasts = document.yeasts.map { it.toModel() },
            additives = document.additives.map { it.toModel() },
            waterProfiles = document.waterProfiles.map { it.toModel() },
            styles = document.styles.map { it.toModel() },
        )
        problems += CatalogValidator.problems(catalog)
        if (problems.isNotEmpty()) throw CatalogException.Invalid(problems)
        return catalog
    }

    private fun schemaVersion(text: String): Int {
        val root = decoding { Json.parseToJsonElement(text) }
        val value = (root as? JsonObject)?.get("schemaVersion") as? JsonPrimitive
        return value?.takeUnless { it.isString }?.intOrNull
            ?: throw CatalogException.Unreadable("numéro « schemaVersion » absent ou illisible.")
    }

    private fun <T> decoding(block: () -> T): T = try {
        block()
    } catch (error: SerializationException) {
        throw CatalogException.Unreadable(error.message.orEmpty(), error)
    }

    private fun toSource(id: String, record: SourceRecord, problems: MutableList<String>): DataSource {
        fun day(text: String?, what: String) = text?.let {
            parseDay(it).also { day -> if (day == null) problems += "Source $id : date de $what illisible ($it)." }
        }
        val verifiedOn = day(record.verifiedOn, "vérification")
        val collectedOn = day(record.collectedOn, "collecte")
        val url = record.url
        if (url != null && !isWebAddress(url)) problems += "Source $id : URL illisible ($url)."
        return DataSource(
            title = record.title,
            reliability = record.reliability.model,
            reference = record.reference,
            url = url,
            verifiedOn = verifiedOn,
            collectedOn = collectedOn,
        )
    }

    /** Strict "AAAA-MM-JJ" date, null when the text is not an existing day. */
    private fun parseDay(text: String): LocalDate? = try {
        LocalDate.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun isWebAddress(text: String): Boolean = try {
        val uri = URI(text)
        (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrEmpty()
    } catch (_: URISyntaxException) {
        false
    }
}
