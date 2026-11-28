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

        fun fromAssets(assets: AssetManager) = BundledCatalogRepository { assets.open(ASSET_PATH) }
    }
}
