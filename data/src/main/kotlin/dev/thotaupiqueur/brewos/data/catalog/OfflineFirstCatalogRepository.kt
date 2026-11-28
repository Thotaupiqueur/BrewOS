package dev.thotaupiqueur.brewos.data.catalog

import android.content.Context
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogException
import dev.thotaupiqueur.brewos.domain.catalog.CatalogOrigin
import dev.thotaupiqueur.brewos.domain.catalog.CatalogRepository
import dev.thotaupiqueur.brewos.domain.catalog.CatalogSyncResult
import dev.thotaupiqueur.brewos.domain.catalog.LoadedCatalog
import dev.thotaupiqueur.brewos.domain.catalog.SyncableCatalogRepository
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * A downloaded catalogue is used only if it is valid, strictly newer than the bundled one, and keeps
 * every bundled identifier (recipes refer to them). Otherwise the bundled catalogue is used.
 *
 * Validation proves that a download is consistent, not that its values are right.
 */
class OfflineFirstCatalogRepository(
    private val bundled: CatalogRepository,
    private val directory: File,
    private val fetch: (URI) -> String,
) : SyncableCatalogRepository {

    private val downloadFile get() = File(directory, "downloaded.json")
    private val urlFile get() = File(directory, "sync-url.txt")

    override fun load(): LoadedCatalog {
        val shipped = bundled.loadCatalog()
        if (!downloadFile.isFile) return LoadedCatalog(shipped, CatalogOrigin.BUNDLED)

        fun fallback(why: String) = LoadedCatalog(
            shipped,
            CatalogOrigin.BUNDLED,
            hasDownload = true,
            notice = "Le catalogue téléchargé n'est pas utilisé : $why",
        )

        val downloaded = try {
            CatalogJsonReader.read(downloadFile.readText())
        } catch (error: CatalogException) {
            return fallback(explanationOf(error))
        } catch (error: IOException) {
            return fallback("fichier illisible (${error.message.orEmpty()}).")
        }
        val problem = rejectionOf(downloaded, shipped)
        if (problem != null) return fallback(problem)
        if (!isNewer(downloaded, than = shipped)) {
            return fallback(
                "sa version (${downloaded.catalogVersion}) n'est pas plus récente que celle de " +
                    "l'application (${shipped.catalogVersion}).",
            )
        }
        return LoadedCatalog(downloaded, CatalogOrigin.DOWNLOADED, hasDownload = true)
    }

    override fun synchronize(url: String): CatalogSyncResult {
        val uri = httpsUri(url.trim())
            ?: return CatalogSyncResult.Failed("Saisissez une adresse complète commençant par https://.")
        return try {
            val current = load().catalog
            write(urlFile, uri.toString())
            val text = fetch(uri)
            val remote = CatalogJsonReader.read(text)
            val problem = rejectionOf(remote, bundled.loadCatalog())
            when {
                problem != null -> CatalogSyncResult.Failed("Catalogue refusé : $problem")
                !isNewer(remote, than = current) -> CatalogSyncResult.NotNewer(remote.catalogVersion)
                else -> {
                    write(downloadFile, text)
                    CatalogSyncResult.Updated(LoadedCatalog(remote, CatalogOrigin.DOWNLOADED, hasDownload = true))
                }
            }
        } catch (error: CatalogException) {
            CatalogSyncResult.Failed(explanationOf(error))
        } catch (error: IOException) {
            CatalogSyncResult.Failed("Synchronisation impossible : ${error.message.orEmpty()}")
        } catch (error: SecurityException) {
            CatalogSyncResult.Failed("Synchronisation non autorisée : ${error.message.orEmpty()}")
        }
    }

    override fun removeDownload(): LoadedCatalog {
        if (downloadFile.exists() && !downloadFile.delete()) {
            throw IOException("Le catalogue téléchargé n'a pas pu être supprimé.")
        }
        return load()
    }

    override fun syncUrl(): String? = try {
        urlFile.takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }
    } catch (_: IOException) {
        null
    }

    /** The decoder message is technical, in English, and quotes the file: it is not shown. */
    private fun explanationOf(error: CatalogException): String = when (error) {
        is CatalogException.Unreadable -> "Le fichier reçu n'est pas un catalogue BrewOS lisible."
        else -> error.message.orEmpty()
    }

    /** Why a catalogue cannot replace the bundled one, whatever its version. */
    private fun rejectionOf(candidate: Catalog, shipped: Catalog): String? {
        if (Version.parse(candidate.catalogVersion) == null) {
            return "numéro de version illisible (${candidate.catalogVersion}) ; format attendu : AAAA-MM-JJ.N."
        }
        val missing = shipped.entries.map { it.id } - candidate.entries.map { it.id }.toSet()
        if (missing.isEmpty()) return null
        return "des entrées de l'application sont absentes (${missing.take(3).joinToString(", ")}), " +
            "alors que des recettes peuvent y faire référence."
    }

    private fun isNewer(candidate: Catalog, than: Catalog): Boolean {
        val version = Version.parse(candidate.catalogVersion) ?: return false
        val reference = Version.parse(than.catalogVersion) ?: return false
        return version > reference
    }

    /** "AAAA-MM-JJ.N". */
    private data class Version(val day: LocalDate, val number: Int) : Comparable<Version> {
        override fun compareTo(other: Version): Int = compareValuesBy(this, other, { it.day }, { it.number })

        companion object {
            private val FORMAT = Regex("(\\d{4}-\\d{2}-\\d{2})\\.(\\d{1,6})")

            fun parse(text: String): Version? {
                val (day, number) = FORMAT.matchEntire(text)?.destructured ?: return null
                return try {
                    Version(LocalDate.parse(day), number.toInt())
                } catch (_: DateTimeParseException) {
                    null
                }
            }
        }
    }

    private fun httpsUri(text: String): URI? = try {
        URI(text).takeIf { it.scheme.equals("https", ignoreCase = true) && !it.host.isNullOrEmpty() }
    } catch (_: URISyntaxException) {
        null
    }

    /** The new content replaces the old one in a single step, so a stopped write leaves no half file. */
    private fun write(file: File, text: String) {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("dossier du catalogue inaccessible.")
        val temporary = File(directory, file.name + ".tmp")
        temporary.writeText(text)
        Files.move(
            temporary.toPath(), file.toPath(),
            StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE,
        )
    }

    companion object {
        fun create(context: Context): SyncableCatalogRepository {
            val assets = context.applicationContext.assets
            // Each supplement keeps its own file, licence and origin.
            return SupplementedCatalogRepository(
                base = SupplementedCatalogRepository(
                    base = offlineFirst(context),
                    supplement = BundledCatalogRepository.fromAssets(assets, BundledCatalogRepository.OPEN_HOPS_ASSET_PATH),
                ),
                supplement = BundledCatalogRepository.fromAssets(
                    assets, BundledCatalogRepository.OPEN_BREWING_DATA_ASSET_PATH,
                ),
            )
        }

        private fun offlineFirst(context: Context): SyncableCatalogRepository {
            val assets = context.applicationContext.assets
            return OfflineFirstCatalogRepository(
                bundled = BundledCatalogRepository.fromAssets(assets),
                // Excluded from the Android backup like every other file (A-022).
                directory = File(context.applicationContext.filesDir, "catalog"),
                fetch = HttpCatalogFetcher()::fetch,
            )
        }
    }
}
