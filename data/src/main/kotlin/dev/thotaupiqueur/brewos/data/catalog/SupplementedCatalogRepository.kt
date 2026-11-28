package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogEntry
import dev.thotaupiqueur.brewos.domain.catalog.CatalogRepository
import dev.thotaupiqueur.brewos.domain.catalog.CatalogSyncResult
import dev.thotaupiqueur.brewos.domain.catalog.LoadedCatalog
import dev.thotaupiqueur.brewos.domain.catalog.SyncableCatalogRepository

/**
 * Adds the entries of a [supplement] shipped with the application to whichever catalogue [base] uses.
 * The supplement is kept in its own file because it has its own licence and origin. It never changes
 * a base entry: on a common identifier, the base wins.
 */
class SupplementedCatalogRepository(
    private val base: SyncableCatalogRepository,
    private val supplement: CatalogRepository,
) : SyncableCatalogRepository {

    override fun load(): LoadedCatalog = supplemented(base.load())

    override fun synchronize(url: String): CatalogSyncResult = when (val result = base.synchronize(url)) {
        is CatalogSyncResult.Updated -> CatalogSyncResult.Updated(supplemented(result.loaded))
        else -> result
    }

    override fun removeDownload(): LoadedCatalog = supplemented(base.removeDownload())

    override fun syncUrl(): String? = base.syncUrl()

    private fun supplemented(loaded: LoadedCatalog) =
        loaded.copy(catalog = merged(loaded.catalog, supplement.loadCatalog()))

    private fun merged(catalog: Catalog, extra: Catalog): Catalog {
        val ids = catalog.entries.map { it.id }.toSet()
        // An entry whose source identifier is already used would be shown with another entry's source.
        fun <T : CatalogEntry> added(entries: List<T>) =
            entries.filter { entry -> entry.id !in ids && entry.sourceIds.none { it in catalog.sources } }

        val malts = added(extra.malts)
        val hops = added(extra.hops)
        val yeasts = added(extra.yeasts)
        val additives = added(extra.additives)
        val waters = added(extra.waterProfiles)
        val styles = added(extra.styles)
        val used = (malts + hops + yeasts + additives + waters + styles).flatMap { it.sourceIds }.toSet()
        return catalog.copy(
            sources = catalog.sources + extra.sources.filterKeys { it in used },
            malts = catalog.malts + malts,
            hops = catalog.hops + hops,
            yeasts = catalog.yeasts + yeasts,
            additives = catalog.additives + additives,
            waterProfiles = catalog.waterProfiles + waters,
            styles = catalog.styles + styles,
        )
    }
}
