package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.domain.catalog.CatalogOrigin
import dev.thotaupiqueur.brewos.domain.catalog.CatalogSyncResult
import java.io.IOException
import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineFirstCatalogRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val url = "https://example.org/catalog.json"
    private val bundledText = CatalogFile.file.readText()
    private val bundledVersion = "2026-11-20.1"

    private var response: () -> String = { error("no request expected") }
    private val requests = mutableListOf<URI>()

    private fun repository(bundled: String = bundledText) = OfflineFirstCatalogRepository(
        bundled = BundledCatalogRepository { bundled.byteInputStream() },
        directory = folder.root.resolve("catalog"),
        fetch = { requests += it; response() },
    )

    private fun versioned(version: String, text: String = bundledText): String {
        val old = "\"catalogVersion\": \"$bundledVersion\""
        check(old in text)
        return text.replace(old, "\"catalogVersion\": \"$version\"")
    }

    private val newer = versioned("2027-01-05.1")

    private fun OfflineFirstCatalogRepository.syncing(text: String): CatalogSyncResult {
        response = { text }
        return synchronize(url)
    }

    private fun assertUsesBundled(repository: OfflineFirstCatalogRepository = repository()) {
        val loaded = repository.load()
        assertEquals(CatalogOrigin.BUNDLED, loaded.origin)
        assertEquals(bundledVersion, loaded.catalog.catalogVersion)
    }

    @Test
    fun withoutADownloadTheBundledCatalogueIsUsedWithoutAnyRequest() {
        val loaded = repository().load()

        assertEquals(CatalogOrigin.BUNDLED, loaded.origin)
        assertNull(loaded.notice)
        assertNull(repository().syncUrl())
        assertTrue(requests.isEmpty())
    }

    @Test
    fun aNewerValidCatalogueIsStoredAndUsedOfflineAfterwards() {
        val result = repository().syncing(newer) as CatalogSyncResult.Updated

        assertEquals(CatalogOrigin.DOWNLOADED, result.loaded.origin)
        assertEquals("2027-01-05.1", result.loaded.catalog.catalogVersion)
        response = { error("no request expected") }
        val reloaded = repository().load()
        assertEquals(CatalogOrigin.DOWNLOADED, reloaded.origin)
        assertEquals(url, repository().syncUrl())
        assertEquals(1, requests.size)
    }

    @Test
    fun aNetworkFailureKeepsTheCurrentCatalogue() {
        response = { throw IOException("hors ligne") }

        val result = repository().synchronize(url) as CatalogSyncResult.Failed

        assertTrue(result.reason, result.reason.contains("hors ligne"))
        assertUsesBundled()
    }

    @Test
    fun aFailedSyncKeepsThePreviousDownload() {
        repository().syncing(newer)

        val result = repository().syncing("{ pas du JSON")

        assertTrue(result is CatalogSyncResult.Failed)
        assertEquals("2027-01-05.1", repository().load().catalog.catalogVersion)
    }

    @Test
    fun aFileThatIsNotACatalogueIsExplainedInFrenchWithoutQuotingIt() {
        val result = repository().syncing("<!doctype html><title>page</title>") as CatalogSyncResult.Failed

        assertEquals("Le fichier reçu n'est pas un catalogue BrewOS lisible.", result.reason)
    }

    @Test
    fun anInvalidCatalogueIsNeverStored() {
        val invalid = versioned("2027-01-05.1").replace("\"verifiedOn\": \"2026-11-20\"", "\"verifiedOn\": \"hier\"")

        assertTrue(repository().syncing(invalid) is CatalogSyncResult.Failed)
        assertUsesBundled()
    }

    @Test
    fun aCatalogueThatDropsABundledEntryIsRefusedBecauseRecipesReferToIt() {
        val dropped = Regex("\"additives\": \\[.*?],(\\s*\"waterProfiles\")", RegexOption.DOT_MATCHES_ALL)
            .replace(newer, "\"additives\": [],$1")
        check(dropped != newer)

        val result = repository().syncing(dropped) as CatalogSyncResult.Failed

        assertTrue(result.reason, result.reason.contains("additive.yuzu"))
        assertUsesBundled()
    }

    @Test
    fun theSameOrAnOlderVersionIsNotApplied() {
        listOf(bundledVersion, "2025-12-31.9").forEach { version ->
            val result = repository().syncing(versioned(version)) as CatalogSyncResult.NotNewer
            assertEquals(version, result.remoteVersion)
        }
        assertUsesBundled()
    }

    @Test
    fun aVersionNotNewerThanTheCurrentDownloadIsNotApplied() {
        repository().syncing(newer)

        val result = repository().syncing(versioned("2027-01-01.1"))

        assertTrue(result is CatalogSyncResult.NotNewer)
        assertEquals("2027-01-05.1", repository().load().catalog.catalogVersion)
    }

    @Test
    fun theNumberAfterTheDateIsComparedAsANumber() {
        repository().syncing(versioned("2027-01-05.9"))

        assertTrue(repository().syncing(versioned("2027-01-05.10")) is CatalogSyncResult.Updated)
    }

    @Test
    fun anUnreadableVersionNumberIsRefused() {
        assertTrue(repository().syncing(versioned("dernière")) is CatalogSyncResult.Failed)
        assertUsesBundled()
    }

    @Test
    fun onlyACompleteHttpsAddressIsRequested() {
        listOf("http://example.org/c.json", "example.org/c.json", "file:///etc/hosts", "https://", " ").forEach {
            assertTrue(it, repository().synchronize(it) is CatalogSyncResult.Failed)
        }
        assertTrue(requests.isEmpty())
        assertNull(repository().syncUrl())
    }

    @Test
    fun aDamagedDownloadFallsBackToTheBundledCatalogueAndSaysSo() {
        repository().syncing(newer)
        folder.root.resolve("catalog/downloaded.json").writeText("{ abîmé")

        val loaded = repository().load()

        assertUsesBundled()
        assertNotNull(loaded.notice)
        assertTrue(loaded.hasDownload)
    }

    @Test
    fun aDownloadOlderThanTheCatalogueOfAnUpdatedApplicationIsIgnored() {
        repository().syncing(newer)

        val updatedApplication = repository(bundled = versioned("2027-03-01.1"))
        val loaded = updatedApplication.load()

        assertEquals(CatalogOrigin.BUNDLED, loaded.origin)
        assertEquals("2027-03-01.1", loaded.catalog.catalogVersion)
        assertNotNull(loaded.notice)
    }

    @Test
    fun theDownloadCanBeRemoved() {
        repository().syncing(newer)

        val loaded = repository().removeDownload()

        assertEquals(CatalogOrigin.BUNDLED, loaded.origin)
        assertEquals(false, loaded.hasDownload)
        assertUsesBundled()
        assertEquals("The address is kept for a later sync.", url, repository().syncUrl())
    }
}
