package dev.thotaupiqueur.brewos.domain.catalog

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.catalog.CatalogFixtures.additive
import dev.thotaupiqueur.brewos.domain.catalog.CatalogFixtures.catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogFixtures.hop
import dev.thotaupiqueur.brewos.domain.catalog.CatalogFixtures.malt
import dev.thotaupiqueur.brewos.domain.catalog.CatalogFixtures.style
import dev.thotaupiqueur.brewos.domain.catalog.CatalogFixtures.water
import dev.thotaupiqueur.brewos.domain.catalog.CatalogFixtures.yeast
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {

    private fun source(reliability: Reliability, verifiedOn: LocalDate? = null) =
        DataSource(title = reliability.name, reliability = reliability, verifiedOn = verifiedOn)

    private fun provenanceOf(vararg sources: DataSource): ProvenanceSummary {
        val byId = sources.mapIndexed { index, source -> "s$index" to source }.toMap()
        return catalog(sources = byId).provenanceOf(additive(sourceIds = byId.keys.toList()))
    }

    @Test
    fun findsEachKindOfEntryById() {
        val catalog = catalog(
            malts = listOf(malt()),
            hops = listOf(hop()),
            yeasts = listOf(yeast()),
            additives = listOf(additive()),
            waterProfiles = listOf(water()),
            styles = listOf(style()),
        )
        assertEquals(malt(), catalog.malt("m1"))
        assertEquals(hop(), catalog.hop("h1"))
        assertEquals(yeast(), catalog.yeast("y1"))
        assertEquals(additive(), catalog.additive("a1"))
        assertEquals(water(), catalog.waterProfile("w1"))
        assertEquals(style(), catalog.style("st1"))
        assertNull(catalog.malt("h1"))
        assertEquals(6, catalog.entries.size)
    }

    @Test
    fun sourcesFollowTheEntryOrderAndSkipUnknownIds() {
        val catalog = catalog()
        val found = catalog.sourcesFor(additive(sourceIds = listOf("s.ind", "nope", "s.ok")))
        assertEquals(listOf(CatalogFixtures.indicativeSource, CatalogFixtures.verifiedSource), found)
    }

    @Test
    fun provenanceKeepsTheWeakestReliability() {
        val order = listOf(
            Reliability.MANUFACTURER,
            Reliability.BIBLIOGRAPHIC,
            Reliability.USER_ENTERED,
            Reliability.INDICATIVE,
        )
        for ((index, weaker) in order.withIndex()) {
            for (stronger in order.take(index)) {
                assertEquals(weaker, provenanceOf(source(stronger), source(weaker)).reliability)
                assertEquals(weaker, provenanceOf(source(weaker), source(stronger)).reliability)
            }
        }
    }

    @Test
    fun provenanceIsVerifiedOnlyWhenEverySourceIsDatedAndKeepsTheOldestDate() {
        val older = LocalDate.of(2025, 3, 1)
        val newer = LocalDate.of(2026, 3, 1)

        val verified = provenanceOf(
            source(Reliability.MANUFACTURER, newer),
            source(Reliability.BIBLIOGRAPHIC, older),
        )
        assertTrue(verified.isVerified)
        assertEquals(older, verified.verifiedOn)

        val partial = provenanceOf(source(Reliability.MANUFACTURER, newer), source(Reliability.INDICATIVE))
        assertFalse(partial.isVerified)
        assertTrue(partial.isIndicative)
        assertEquals(newer, partial.verifiedOn)
    }

    @Test
    fun entryWithoutAnyKnownSourceIsIndicativeAndUnverified() {
        val summary = catalog().provenanceOf(additive(sourceIds = emptyList()))
        assertEquals(ProvenanceSummary(Reliability.INDICATIVE, isVerified = false, verifiedOn = null), summary)
    }

    @Test
    fun styleColorIsConvertedFromSrmToEbcKeepingMissingBounds() {
        val ebc = style().copy(srm = ValueRange(min = 3.0)).ebc
        assertEquals(3 * 1.97, ebc.min!!, 1e-9)
        assertNull(ebc.max)
    }

    @Test
    fun emptyCatalogHasNoEntryAndNoSource() {
        assertTrue(Catalog.EMPTY.entries.isEmpty())
        assertTrue(Catalog.EMPTY.sources.isEmpty())
        assertEquals("", Catalog.EMPTY.catalogVersion)
    }
}
