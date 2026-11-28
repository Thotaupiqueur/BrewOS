package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The open-brewing-data supplement (ODbL 1.0, commit 6d2f76b). Each entry was cross-checked by BrewOS
 * on 2026-11-28 against the manufacturer document it cites: the expected values below were read in
 * those documents (Weyermann specifications, crop 2026; Fermentis product pages), not in the data set.
 */
class OpenBrewingDataTest {
    private val file = File("src/main/assets/${BundledCatalogRepository.OPEN_BREWING_DATA_ASSET_PATH}")
    private val catalog = BundledCatalogRepository { file.inputStream() }.loadCatalog()

    @Test
    fun onlyTheCrossCheckedEntriesAreShipped() {
        assertEquals(
            listOf("malt.obd.weyermann.caramunich-type-3", "malt.obd.weyermann.munich-malt-type-1"),
            catalog.malts.map { it.id },
        )
        assertEquals(
            listOf("yeast.obd.fermentis.safale-s-04", "yeast.obd.fermentis.saflager-w-34-70"),
            catalog.yeasts.map { it.id },
        )
        assertEquals(4, catalog.entries.size)
    }

    @Test
    fun everyEntryIsIndicativeWithItsLicenceSourceAndCollectionDate() {
        catalog.entries.forEach { entry ->
            val sources = catalog.sourcesFor(entry)
            assertTrue(entry.id, sources.isNotEmpty())
            sources.forEach { source ->
                assertEquals(entry.id, Reliability.INDICATIVE, source.reliability)
                assertEquals(entry.id, LocalDate.of(2026, 11, 28), source.collectedOn)
                assertNull("Copying is not checking: no verification date is claimed.", source.verifiedOn)
                assertTrue(entry.id, source.url!!.startsWith("https://"))
                assertTrue(entry.id, "ODbL" in source.reference!!)
                assertTrue(entry.id, "open-brewing-data" in source.reference!!)
            }
            assertTrue(entry.id, "recoupé par BrewOS le 2026-11-28" in entry.dataNotes!!)
        }
    }

    @Test
    fun maltValuesAreThoseOfTheWeyermannSpecifications() {
        val caramunich = checkNotNull(catalog.malt("malt.obd.weyermann.caramunich-type-3"))
        assertEquals(MaltCategory.CRYSTAL, caramunich.category)
        assertEquals(ValueRange(140.0, 160.0), caramunich.colorEbc)
        assertEquals(ValueRange(73.0, null), caramunich.extractDryBasisPercent)
        assertEquals(ValueRange(null, 8.0), caramunich.moisturePercent)

        val munich = checkNotNull(catalog.malt("malt.obd.weyermann.munich-malt-type-1"))
        assertEquals(MaltCategory.BASE, munich.category)
        assertEquals(ValueRange(12.0, 18.0), munich.colorEbc)
        assertEquals(ValueRange(78.0, null), munich.extractDryBasisPercent)
        assertEquals(ValueRange(null, 4.5), munich.moisturePercent)
        assertEquals(ValueRange(37.0, 46.0), munich.kolbachIndexPercent)
        assertNull("Not published on the sheet: never estimated.", munich.diastaticPowerWk)
    }

    @Test
    fun yeastValuesAreThoseOfTheFermentisProductPages() {
        val s04 = checkNotNull(catalog.yeast("yeast.obd.fermentis.safale-s-04"))
        assertEquals(YeastForm.DRY, s04.form)
        assertEquals(ValueRange(74.0, 82.0), s04.apparentAttenuationPercent)
        assertEquals(ValueRange(18.0, 26.0), s04.fermentationTemperatureC)
        assertEquals(ValueRange(50.0, 80.0), s04.dosageGramsPerHectoliter)

        val w3470 = checkNotNull(catalog.yeast("yeast.obd.fermentis.saflager-w-34-70"))
        assertEquals(ValueRange(80.0, 84.0), w3470.apparentAttenuationPercent)
        assertEquals(ValueRange(12.0, 18.0), w3470.fermentationTemperatureC)
        assertEquals(ValueRange(80.0, 120.0), w3470.dosageGramsPerHectoliter)
    }
}
