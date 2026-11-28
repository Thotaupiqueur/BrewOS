package dev.thotaupiqueur.brewos.domain.catalog

enum class CatalogOrigin {
    /** Shipped with the application. */
    BUNDLED,

    /** Downloaded from the address typed by the user, then read from the device. */
    DOWNLOADED,
}

data class LoadedCatalog(
    val catalog: Catalog,
    val origin: CatalogOrigin,
    /** A downloaded copy is stored, whether it is used or not. */
    val hasDownload: Boolean = false,
    /** In French: why the stored copy is not used. */
    val notice: String? = null,
)

sealed interface CatalogSyncResult {
    data class Updated(val loaded: LoadedCatalog) : CatalogSyncResult

    /** The remote catalogue is valid but not newer than the current one. */
    data class NotNewer(val remoteVersion: String) : CatalogSyncResult

    /** Nothing changed. [reason] is in French. */
    data class Failed(val reason: String) : CatalogSyncResult
}

/**
 * The catalogue available offline, with an optional synchronisation. No address is built in: nothing
 * is requested unless the user types one and asks for it. Whenever no usable download exists, the
 * bundled catalogue is used.
 *
 * Every function reads or writes storage or the network, so none may run on the main thread.
 */
interface SyncableCatalogRepository : CatalogRepository {
    /** Offline only. Throws [CatalogException] if even the bundled catalogue cannot be loaded. */
    fun load(): LoadedCatalog

    override fun loadCatalog(): Catalog = load().catalog

    fun synchronize(url: String): CatalogSyncResult

    /** Deletes the downloaded copy and goes back to the bundled catalogue. */
    fun removeDownload(): LoadedCatalog

    /** The address last used, or null. */
    fun syncUrl(): String?
}
