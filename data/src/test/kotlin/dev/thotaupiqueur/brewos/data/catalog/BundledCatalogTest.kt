package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogValidator
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the catalogue actually shipped: provenance, sourced values and no invented value. */
class BundledCatalogTest {

    private val catalog: Catalog = CatalogFile.repository().loadCatalog()

    @Test
    fun loadsAndPassesValidation() {
        assertEquals("2026-11-20.1", catalog.catalogVersion)
        assertEquals(emptyList<String>(), CatalogValidator.problems(catalog))
    }

    @Test
    fun containsTheExpectedNumberOfSourcesAndEntries() {
        assertEquals(13, catalog.sources.size)
        assertEquals(5, catalog.malts.size)
        assertEquals(3, catalog.hops.size)
        assertEquals(1, catalog.yeasts.size)
        assertEquals(1, catalog.additives.size)
        assertEquals(1, catalog.waterProfiles.size)
        assertEquals(4, catalog.styles.size)
    }

    @Test
    fun containsTheYuzuHazeIngredients() {
        assertNotNull(catalog.malt("malt.weyermann.premium-pilsner"))
        assertNotNull(catalog.malt("malt.generic.munich-light"))
        assertNotNull(catalog.malt("malt.generic.wheat-malt"))
        assertNotNull(catalog.malt("malt.generic.flaked-oats"))
        assertEquals(MaltCategory.HULLS, catalog.malt("malt.generic.rice-hulls")?.category)
        assertNotNull(catalog.hop("hop.hallertauer.magnum"))
        assertNotNull(catalog.hop("hop.citra"))
        assertNotNull(catalog.hop("hop.mosaic"))
        assertNotNull(catalog.yeast("yeast.fermentis.safale-us-05"))
        assertNotNull(catalog.additive("additive.yuzu"))
        assertNotNull(catalog.waterProfile("water.anglet.tap"))
    }

    @Test
    fun everyEntryReferencesExistingSources() {
        assertEquals(15, catalog.entries.size)
        for (entry in catalog.entries) {
            assertTrue(entry.id, entry.sourceIds.isNotEmpty())
            for (sourceId in entry.sourceIds) {
                assertNotNull("${entry.id} → $sourceId", catalog.sources[sourceId])
            }
        }
    }

    @Test
    fun manufacturerAndBibliographicSourcesAreDatedAndLinked() {
        val claimed = catalog.sources.filterValues {
            it.reliability == Reliability.MANUFACTURER || it.reliability == Reliability.BIBLIOGRAPHIC
        }
        assertEquals(11, claimed.size)
        for ((id, source) in claimed) {
            assertNotNull(id, source.verifiedOn)
            assertNotNull(id, source.url)
        }
    }

    @Test
    fun magnumMatchesTheManufacturerSheets() {
        val magnum = catalog.hop("hop.hallertauer.magnum")!!
        assertEquals(ValueRange(11.0, 16.0), magnum.alphaAcidPercent)
        assertEquals(ValueRange(5.0, 7.0), magnum.betaAcidPercent)
        assertEquals(ValueRange(1.6, 2.6), magnum.totalOilMlPer100g)
        assertEquals(Reliability.MANUFACTURER, catalog.provenanceOf(magnum).reliability)
    }

    @Test
    fun citraAndMosaicMatchTheHaasSheets() {
        val citra = catalog.hop("hop.citra")!!
        assertEquals(ValueRange(11.0, 13.0), citra.alphaAcidPercent)
        assertEquals(ValueRange(3.5, 4.5), citra.betaAcidPercent)
        val mosaic = catalog.hop("hop.mosaic")!!
        assertEquals(ValueRange(11.5, 13.5), mosaic.alphaAcidPercent)
        assertEquals(ValueRange(3.2, 3.9), mosaic.betaAcidPercent)
        assertEquals(ValueRange(1.0, 1.5), mosaic.totalOilMlPer100g)
    }

    @Test
    fun us05MatchesFermentis() {
        val yeast = catalog.yeast("yeast.fermentis.safale-us-05")!!
        assertEquals(YeastForm.DRY, yeast.form)
        assertEquals(ValueRange(50.0, 80.0), yeast.dosageGramsPerHectoliter)
        assertEquals(ValueRange(18.0, 26.0), yeast.fermentationTemperatureC)
        assertEquals(ValueRange(78.0, 82.0), yeast.apparentAttenuationPercent)
        assertNotNull("The difference between data sheet revisions must be documented.", yeast.dataNotes)
    }

    @Test
    fun premiumPilsnerMatchesTheWeyermannSpecification() {
        val malt = catalog.malt("malt.weyermann.premium-pilsner")!!
        assertEquals(ValueRange(2.0, 3.5), malt.colorEbc)
        assertEquals(ValueRange(min = 80.5), malt.extractDryBasisPercent)
        assertEquals(ValueRange(max = 4.5), malt.moisturePercent)
        assertEquals(ValueRange(37.5, 40.0), malt.kolbachIndexPercent)
        assertNull(malt.diastaticPowerWk)
    }

    @Test
    fun stylesFollowBjcp2021() {
        val hazy = catalog.style("bjcp2021.21C")!!
        assertEquals(ValueRange(1.060, 1.085), hazy.originalGravity)
        assertEquals(ValueRange(1.010, 1.015), hazy.finalGravity)
        assertEquals(ValueRange(25.0, 60.0), hazy.ibu)
        assertEquals(ValueRange(3.0, 7.0), hazy.srm)
        assertEquals(ValueRange(6.0, 9.0), hazy.abvPercent)
        val pale = catalog.style("bjcp2021.18B")!!
        assertEquals(ValueRange(1.045, 1.060), pale.originalGravity)
        assertEquals(ValueRange(4.5, 6.2), pale.abvPercent)
        assertEquals(Reliability.BIBLIOGRAPHIC, catalog.provenanceOf(hazy).reliability)
        assertEquals(3 * 1.97, hazy.ebc.min!!, 1e-9)
    }

    @Test
    fun genericIngredientsAreIndicativeAndCarryNoTechnicalValue() {
        val ids = listOf(
            "malt.generic.munich-light",
            "malt.generic.wheat-malt",
            "malt.generic.flaked-oats",
            "malt.generic.rice-hulls",
        )
        for (id in ids) {
            val malt = catalog.malt(id)!!
            assertTrue(id, catalog.provenanceOf(malt).isIndicative)
            assertFalse(id, catalog.provenanceOf(malt).isVerified)
            assertNull(id, malt.colorEbc)
            assertNull(id, malt.extractDryBasisPercent)
            assertNull(id, malt.moisturePercent)
            assertNull(id, malt.kolbachIndexPercent)
            assertNull(id, malt.diastaticPowerWk)
            assertNotNull(id, malt.dataNotes)
        }
        assertTrue(catalog.provenanceOf(catalog.additive("additive.yuzu")!!).isIndicative)
    }

    @Test
    fun angletWaterIsExactAndAlkalinityIsNotInvented() {
        val water = catalog.waterProfile("water.anglet.tap")!!
        assertEquals(42.2, water.calciumMgPerL!!, 0.0)
        assertEquals(7.34, water.magnesiumMgPerL!!, 0.0)
        assertEquals(11.4, water.sodiumMgPerL!!, 0.0)
        assertEquals(26.0, water.sulfateMgPerL!!, 0.0)
        assertEquals(14.0, water.chlorideMgPerL!!, 0.0)
        assertEquals(7.8, water.ph!!, 0.0)
        assertEquals(14.1, water.totalHardnessFrenchDegrees!!, 0.0)
        assertEquals(ValueRange(0.10, 0.17), water.residualChlorineMgPerL)
        assertNull(water.bicarbonateMgPerL)
        assertNull(water.alkalinityFrenchDegrees)
        val provenance = catalog.provenanceOf(water)
        assertEquals(Reliability.USER_ENTERED, provenance.reliability)
        assertNull(provenance.verifiedOn)
    }
}
