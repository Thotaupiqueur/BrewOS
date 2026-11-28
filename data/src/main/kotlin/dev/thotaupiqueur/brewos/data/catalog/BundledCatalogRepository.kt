package dev.thotaupiqueur.brewos.data.catalog

import android.content.res.AssetManager
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogException
import dev.thotaupiqueur.brewos.domain.catalog.CatalogRepository
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream

/**
 * Read-only catalogue shipped with the application. It is read and validated on every call: caching
 * is left to the caller.
 */
class BundledCatalogRepository(private val openCatalog: () -> InputStream) : CatalogRepository {

    override fun loadCatalog(): Catalog = CatalogJsonReader.read(readText())

    private fun readText(): String = try {
        openCatalog().use { it.reader(Charsets.UTF_8).readText() }
    } catch (error: FileNotFoundException) {
        throw CatalogException.ResourceMissing(ASSET_PATH, error)
    } catch (error: IOException) {
        throw CatalogException.Unreadable(error.message.orEmpty(), error)
    }

    companion object {
        const val ASSET_PATH = "catalog/catalog.json"

        /** Hops from the listehoublon.fr data set (CC BY 4.0), made by tools/import_listehoublon.py. */
        const val OPEN_HOPS_ASSET_PATH = "catalog/open-hops-listehoublon.json"

        /** Entries of open-brewing-data (ODbL 1.0), each cross-checked by hand with its manufacturer document. */
        const val OPEN_BREWING_DATA_ASSET_PATH = "catalog/open-brewing-data.json"

        fun fromAssets(assets: AssetManager, path: String = ASSET_PATH) =
            BundledCatalogRepository { assets.open(path) }
    }
}
