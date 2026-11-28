package dev.thotaupiqueur.brewos.catalog

import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogException
import dev.thotaupiqueur.brewos.domain.catalog.CatalogOrigin
import dev.thotaupiqueur.brewos.domain.catalog.CatalogSyncResult
import dev.thotaupiqueur.brewos.domain.catalog.LoadedCatalog
import dev.thotaupiqueur.brewos.domain.catalog.SyncableCatalogRepository
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogStoreTest {
    private val bundled = LoadedCatalog(Catalog.EMPTY.copy(catalogVersion = "1"), CatalogOrigin.BUNDLED)
    private val downloaded =
        LoadedCatalog(Catalog.EMPTY.copy(catalogVersion = "2"), CatalogOrigin.DOWNLOADED, hasDownload = true)

    private class FakeRepository(var current: LoadedCatalog) : SyncableCatalogRepository {
        var loadFailure: CatalogException? = null
        var result: () -> CatalogSyncResult = { CatalogSyncResult.NotNewer("1") }
        var removal: () -> LoadedCatalog = { current }
        var url: String? = null
        var synchronizations = 0

        override fun load() = loadFailure?.let { throw it } ?: current

        override fun synchronize(url: String): CatalogSyncResult {
            synchronizations++
            this.url = url
            return result()
        }

        override fun removeDownload() = removal()

        override fun syncUrl() = url
    }

    private val repository = FakeRepository(bundled)

    private fun TestScope.store() =
        CatalogStore(repository, this, StandardTestDispatcher(testScheduler)).also { advanceUntilIdle() }

    private fun CatalogStore.ready() = state.value as CatalogState.Ready

    @Test
    fun loadsOfflineWithoutAnySynchronisation() = runTest {
        val store = store()

        assertEquals(bundled, store.ready().loaded)
        assertEquals(SyncStatus.Idle, store.ready().sync)
        assertEquals(0, repository.synchronizations)
    }

    @Test
    fun aLoadFailureShowsTheReasonAndNoSubstituteCatalogue() = runTest {
        repository.loadFailure = CatalogException.ResourceMissing("catalog.json")
        val store = store()
        assertTrue((store.state.value as CatalogState.Failed).reason.contains("catalog.json"))

        repository.loadFailure = null
        store.load()
        advanceUntilIdle()
        assertEquals(bundled, store.ready().loaded)
    }

    @Test
    fun anUpdateReplacesTheCatalogue() = runTest {
        val store = store()
        repository.result = { CatalogSyncResult.Updated(downloaded) }

        store.synchronize("https://example.org/c.json")
        advanceUntilIdle()

        assertEquals(downloaded, store.ready().loaded)
        assertEquals(SyncStatus.Updated("2"), store.ready().sync)
        assertEquals("https://example.org/c.json", store.ready().syncUrl)
    }

    @Test
    fun otherResultsKeepTheCatalogueAndReportTheOutcome() = runTest {
        val store = store()

        store.synchronize("https://a")
        advanceUntilIdle()
        assertEquals(SyncStatus.NotNewer("1"), store.ready().sync)

        repository.result = { CatalogSyncResult.Failed("hors ligne") }
        store.synchronize("https://a")
        advanceUntilIdle()
        assertEquals(SyncStatus.Failed("hors ligne"), store.ready().sync)
        assertEquals(bundled, store.ready().loaded)
    }

    @Test
    fun anUnexpectedErrorDoesNotLeaveTheSynchronisationRunning() = runTest {
        val store = store()
        repository.result = { throw IllegalStateException("inattendu") }

        store.synchronize("https://a")
        advanceUntilIdle()

        assertTrue(store.ready().sync is SyncStatus.Failed)
        assertEquals(bundled, store.ready().loaded)
    }

    @Test
    fun theDownloadCanBeRemovedAndAFailureIsReported() = runTest {
        repository.current = downloaded
        val store = store()
        repository.removal = { throw IOException("verrouillé") }
        store.removeDownload()
        advanceUntilIdle()
        assertTrue(store.ready().sync is SyncStatus.Failed)
        assertEquals(downloaded, store.ready().loaded)

        repository.removal = { bundled }
        store.removeDownload()
        advanceUntilIdle()
        assertEquals(bundled, store.ready().loaded)
        assertEquals(SyncStatus.Removed, store.ready().sync)
    }
}
