package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shipped hop supplement, made by tools/import_listehoublon.py from the listehoublon.fr data set
 * (CC BY 4.0) collected on 2026-11-28. Expected values were read in that source file.
 */
class OpenHopsTest {
    private val file = File("src/main/assets/${BundledCatalogRepository.OPEN_HOPS_ASSET_PATH}")
    private val catalog = BundledCatalogRepository { file.inputStream() }.loadCatalog()

    private fun hop(slug: String) = catalog.hop("hop.listehoublon.$slug")

    /** When the data changes on purpose: run the import again, review the differences, then update. */
    @Test
    fun theShippedFileMatchesTheReviewedFingerprint() {
        val digest = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
        assertEquals(
            "87ad9701be3dfc1cdd1a77aa0567a31cff52f46cbcd60e0c2a157f97aa612016",
            digest.joinToString("") { "%02x".format(it) })
    }

    @Test
    fun onlyHopsAreAdded() {
        // 356 varieties, less 24 doubtful names, 10 without any of the four values, 3 already there.
        assertEquals(319, catalog.hops.size)
        assertEquals(319, catalog.entries.size)
        assertEquals(319, catalog.sources.size)
    }

    @Test
    fun publishedRangesAreKeptAsTheyAre() {
        val strisselspalt = checkNotNull(hop("strisselspalt"))
        assertEquals("Strisselspalt", strisselspalt.name)
        assertEquals("France", strisselspalt.origin)
        assertEquals(ValueRange(1.8, 5.7), strisselspalt.alphaAcidPercent)
        assertEquals(ValueRange(2.5, 6.0), strisselspalt.betaAcidPercent)
        assertEquals(ValueRange(20.0, 27.0), strisselspalt.cohumulonePercentOfAlpha)
        assertEquals(ValueRange(0.6, 0.9), strisselspalt.totalOilMlPer100g)
        assertEquals(ValueRange(1.1, 1.1), checkNotNull(hop("nelson-sauvin")).totalOilMlPer100g)
    }

    @Test
    fun anUnpublishedValueStaysAbsent() {
        assertNull(checkNotNull(hop("belma")).betaAcidPercent)
        assertNull(checkNotNull(hop("amalia")).totalOilMlPer100g)
        assertEquals(13, catalog.hops.count { it.betaAcidPercent == null })
        assertEquals(27, catalog.hops.count { it.cohumulonePercentOfAlpha == null })
        assertEquals(25, catalog.hops.count { it.totalOilMlPer100g == null })
    }

    @Test
    fun doubtfulNamesAndVarietiesAlreadyInTheCatalogueAreLeftOut() {
        for (slug in listOf("agate", "equinox", "citra", "mosaic", "magnum", "coigneau")) {
            assertNull(slug, hop(slug))
        }
        assertNotNull(hop("magnum-usa"))
    }

    @Test
    fun everyEntryNamesItsPageItsLicenceAndItsCollectionDayWithoutClaimingACheck() {
        for (entry in catalog.hops) {
            val source = catalog.sourcesFor(entry).single()
            assertEquals(entry.id, Reliability.INDICATIVE, source.reliability)
            assertEquals(entry.id, LocalDate.of(2026, 11, 28), source.collectedOn)
            assertNull(entry.id, source.verifiedOn)
            val page = "https://listehoublon.fr/les-houblons/${entry.id.removePrefix("hop.listehoublon.")}/"
            assertEquals(page, source.url)
            assertTrue(entry.id, "CC BY 4.0" in checkNotNull(source.reference))
            assertTrue(entry.id, "listehoublon.fr" in source.title)
            val notes = checkNotNull(entry.dataNotes)
            assertTrue(entry.id, "indicatives" in notes && "lot" in notes)
        }
    }

    @Test
    fun theStatusGivenByTheSourceIsReported() {
        assertTrue("non renseigné" in checkNotNull(checkNotNull(hop("pulawski")).dataNotes))
        assertTrue(
            "variété officielle reconnue" in checkNotNull(checkNotNull(hop("strisselspalt")).dataNotes),
        )
    }

    @Test
    fun theSupplementShadowsNoEntryOfTheBaseCatalogue() {
        val base = CatalogFile.repository().loadCatalog()
        assertTrue(base.entries.map { it.id }.intersect(catalog.entries.map { it.id }.toSet()).isEmpty())
        assertTrue(base.sources.keys.intersect(catalog.sources.keys).isEmpty())
        val names = base.hops.map { it.name.lowercase() }.toSet()
        assertTrue(catalog.hops.none { it.name.removeSuffix("®").lowercase() in names })
    }
}
