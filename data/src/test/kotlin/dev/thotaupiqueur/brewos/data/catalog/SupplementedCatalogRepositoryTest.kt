package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogOrigin
import dev.thotaupiqueur.brewos.domain.catalog.CatalogRepository
import dev.thotaupiqueur.brewos.domain.catalog.CatalogSyncResult
import dev.thotaupiqueur.brewos.domain.catalog.HopEntry
import dev.thotaupiqueur.brewos.domain.catalog.LoadedCatalog
import dev.thotaupiqueur.brewos.domain.catalog.SyncableCatalogRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class SupplementedCatalogRepositoryTest {
    private fun source(title: String) = DataSource(title, Reliability.INDICATIVE)

    private fun catalog(version: String, vararg hops: HopEntry) = Catalog.EMPTY.copy(
        catalogVersion = version,
        sources = hops.flatMap { it.sourceIds }.associateWith { source("$version $it") },
        hops = hops.toList(),
    )

    private fun hop(id: String, name: String = id, source: String = "src.$id") =
        HopEntry(id, name, listOf(source), dataNotes = "note")

    private val base = catalog("base", hop("shared", "From the base"), hop("base-only"))
    private val supplement = catalog("extra", hop("shared", "From the supplement"), hop("extra-only"))

    private val loaded = LoadedCatalog(base, CatalogOrigin.DOWNLOADED, hasDownload = true, notice = "avis")

    private var syncResult: CatalogSyncResult = CatalogSyncResult.Updated(loaded)

    private val repository = SupplementedCatalogRepository(
        base = object : SyncableCatalogRepository {
            override fun load() = loaded
            override fun synchronize(url: String) = syncResult
            override fun removeDownload() = loaded
            override fun syncUrl() = "https://example.org/c.json"
        },
        supplement = CatalogRepository { supplement },
    )

    @Test
    fun entriesAreAddedAndTheBaseWinsOnAnIdentifier() {
        val result = repository.load()
        assertEquals(listOf("From the base", "base-only", "extra-only"), result.catalog.hops.map { it.name })
        assertEquals(setOf("src.shared", "src.base-only", "src.extra-only"), result.catalog.sources.keys)
        assertEquals("base src.shared", result.catalog.sources.getValue("src.shared").title)
    }

    @Test
    fun theVersionTheOriginAndTheNoticeRemainThoseOfTheBase() {
        val result = repository.load()
        assertEquals("base", result.catalog.catalogVersion)
        assertEquals(loaded, result.copy(catalog = base))
        assertEquals("https://example.org/c.json", repository.syncUrl())
    }

    @Test
    fun anUpdatedOrRestoredCatalogueIsSupplementedToo() {
        val updated = repository.synchronize("x") as CatalogSyncResult.Updated
        assertEquals(3, updated.loaded.catalog.hops.size)
        assertEquals(3, repository.removeDownload().catalog.hops.size)
    }

    @Test
    fun otherSynchronisationResultsAreUnchanged() {
        syncResult = CatalogSyncResult.NotNewer("v")
        assertEquals(syncResult, repository.synchronize("x"))
    }

    /** A source of the supplement must never describe an entry of the base, and the reverse. */
    @Test
    fun aSourceIdentifierUsedByBothIsKeptApart() {
        val clash = SupplementedCatalogRepository(
            base = object : SyncableCatalogRepository {
                override fun load() = LoadedCatalog(catalog("base", hop("a", source = "s")), CatalogOrigin.BUNDLED)
                override fun synchronize(url: String) = syncResult
                override fun removeDownload() = load()
                override fun syncUrl(): String? = null
            },
            supplement = CatalogRepository { catalog("extra", hop("b", source = "s")) },
        )
        // The added entry is left out rather than shown with another entry's source.
        assertEquals(listOf("a"), clash.load().catalog.hops.map { it.id })
    }
}
