package dev.thotaupiqueur.brewos.domain.water

import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.catalog.WaterProfileEntry
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterImportTest {
    private val sector = WaterSector("00000", "VILLE DE TEST", "Quartier nord", "000000001", "RESEAU TEST", 2026)
    private val consulted = LocalDate.of(2026, 11, 28)

    private fun sample(
        parameter: WaterParameter,
        text: String,
        date: String = "2026-09-01T09:00:00Z",
        unit: String = parameter.unitCodes.first(),
        code: String = "P1",
    ) = WaterSample(parameter.code, unit, text, date, code)

    private fun build(vararg samples: WaterSample) = WaterImportBuilder.build(sector, samples.toList(), consulted, "id-1")

    @Test
    fun theMostRecentNumericResultIsKeptWithItsOrigin() {
        val import = build(
            sample(WaterParameter.CALCIUM, "40,0", "2026-01-01T09:00:00Z", code = "OLD"),
            sample(WaterParameter.CALCIUM, "52,5", "2026-05-06T13:15:00Z", code = "NEW"),
        )
        val calcium = import.profile.ions.getValue(WaterIon.CALCIUM)
        assertEquals(52.5, calcium.value, 0.0)
        val source = checkNotNull(calcium.citedSource)
        assertTrue(source.title.contains("Hub'Eau"))
        assertTrue(checkNotNull(source.reference).contains("NEW"))
        assertTrue(checkNotNull(source.reference).contains("2026-05-06"))
        assertEquals(consulted, source.verifiedOn)
    }

    @Test
    fun aResultBelowTheDetectionThresholdIsNeverReadAsZero() {
        val import = build(sample(WaterParameter.SODIUM, "<5"))
        assertNull(import.profile.ions[WaterIon.SODIUM])
        assertTrue(import.notes.any { "Sodium" in it && "<5" in it })
    }

    @Test
    fun anOlderNumericResultIsNotUsedInsteadOfANewerThreshold() {
        val import = build(
            sample(WaterParameter.SODIUM, "11,0", "2025-01-01T09:00:00Z"),
            sample(WaterParameter.SODIUM, "<5", "2026-01-01T09:00:00Z"),
        )
        assertNull(import.profile.ions[WaterIon.SODIUM])
    }

    @Test
    fun anUnexpectedUnitIsRefused() {
        val import = build(sample(WaterParameter.CALCIUM, "1,2", unit = "999"))
        assertNull(import.profile.ions[WaterIon.CALCIUM])
        assertTrue(import.notes.any { "unité" in it })
    }

    @Test
    fun missingAlkalinityStaysMissingAndIsSaidSo() {
        val import = build(sample(WaterParameter.CALCIUM, "52,5"))
        assertNull(import.profile.alkalinityFrenchDegrees)
        assertNull(import.profile.ions[WaterIon.BICARBONATE])
        assertTrue(import.notes.any { "alcalimétrique complet" in it.lowercase() || "TAC" in it })
    }

    @Test
    fun bicarbonateIsNotDerivedFromAlkalinity() {
        val import = build(sample(WaterParameter.TOTAL_ALKALINITY, "10,2"))
        assertEquals(10.2, checkNotNull(import.profile.alkalinityFrenchDegrees).value, 0.0)
        assertNull(import.profile.ions[WaterIon.BICARBONATE])
    }

    @Test
    fun theSectorIsKeptOnTheProfile() {
        val profile = build(sample(WaterParameter.PH, "8,0")).profile
        assertEquals("VILLE DE TEST", profile.commune)
        assertEquals("Quartier nord", profile.district)
        assertEquals("000000001", profile.networkCode)
        assertEquals(8.0, checkNotNull(profile.ph).value, 0.0)
    }

    @Test
    fun aCatalogueProfileKeepsItsGaps() {
        val entry = WaterProfileEntry("water.test", "Eau de test", listOf("src"), calciumMgPerL = 42.2)
        val source = dev.thotaupiqueur.brewos.core.provenance.DataSource(
            "Source", dev.thotaupiqueur.brewos.core.provenance.Reliability.USER_ENTERED,
        )
        val catalog = Catalog.EMPTY.copy(sources = mapOf("src" to source), waterProfiles = listOf(entry))
        val profile = WaterProfile.fromCatalog(entry, catalog, "id-2")
        assertEquals(setOf(WaterIon.CALCIUM), profile.ions.keys)
        assertNull(profile.alkalinityFrenchDegrees)
        assertEquals("Source", profile.ions.getValue(WaterIon.CALCIUM).citedSource?.title)
    }
}
