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
    fun aThresholdIsKeptAsAThresholdWithItsSample() {
        val import = build(sample(WaterParameter.SULFATE, "<0,50", "2026-06-12T11:37:00Z", code = "S1"))
        assertNull(import.profile.ions[WaterIon.SULFATE])
        val observation = checkNotNull(import.profile.importRecord).observationsOf(WaterParameter.SULFATE).single()
        assertEquals(PublishedResult.BelowThreshold(0.5), observation.result)
        assertEquals("<0,50", observation.publishedText)
        assertEquals("2026-06-12T11:37:00Z", observation.sampledAt)
        assertEquals("S1", observation.sampleCode)
        assertTrue(import.notes.any { "Sulfates" in it && "seuil" in it && "<0,50" in it && "2026-06-12" in it })
    }

    @Test
    fun publishedTextsAreClassifiedWithoutGuessing() {
        fun result(text: String, unit: String = "162") =
            WaterObservation(WaterParameter.SODIUM, text, unit, "2026-01-01T00:00:00Z", "S").result
        assertEquals(PublishedResult.Measured(11.4), result("11,4"))
        assertEquals(PublishedResult.Measured(0.0), result("0"))
        assertEquals(PublishedResult.BelowThreshold(12.2), result(" < 12,2 "))
        assertEquals(PublishedResult.AboveThreshold(200.0), result(">200"))
        for (text in listOf("N.M.", "traces", "", "<", "-3", "<-1", "1e3")) {
            assertEquals(text, PublishedResult.NotUsable, result(text))
        }
        assertEquals(PublishedResult.NotUsable, result("11,4", unit = "999"))
        assertEquals(PublishedResult.NotUsable, result("<5", unit = "999"))
    }

    /** Seen on the real service: one sample publishes a field pH and a laboratory pH. */
    @Test
    fun differentResultsAtTheLatestDateLeaveTheValueAbsentAndAreBothKept() {
        val field = sample(WaterParameter.PH, "8,0").copy(analysisPlaceCode = "T")
        val laboratory = sample(WaterParameter.PH, "8,3").copy(analysisPlaceCode = "L")
        for (samples in listOf(arrayOf(field, laboratory), arrayOf(laboratory, field))) {
            val import = build(*samples)
            assertNull(import.profile.ph)
            assertEquals(
                setOf("T", "L"),
                checkNotNull(import.profile.importRecord).observationsOf(WaterParameter.PH)
                    .map { it.analysisPlaceCode }.toSet(),
            )
            assertTrue(import.notes.any { "pH" in it && "8,0" in it && "8,3" in it })
        }
    }

    @Test
    fun identicalResultsAtTheLatestDateAreOneValue() {
        val import = build(sample(WaterParameter.PH, "8,0"), sample(WaterParameter.PH, "8,0", code = "P2"))
        assertEquals(8.0, checkNotNull(import.profile.ph).value, 0.0)
    }

    @Test
    fun theImportKeepsOnlyTheLatestResultsAndNamesTheUnpublishedParameters() {
        val record = checkNotNull(
            build(
                sample(WaterParameter.CALCIUM, "40,0", "2025-01-01T09:00:00Z"),
                sample(WaterParameter.CALCIUM, "52,5", "2026-05-06T13:15:00Z"),
            ).profile.importRecord,
        )
        assertEquals(listOf("52,5"), record.observations.map { it.publishedText })
        assertEquals(WaterParameter.entries - WaterParameter.CALCIUM, record.unpublished)
    }

    @Test
    fun theProvenanceNamesTheNetworkTheCommuneTheYearAndTheConsultationDay() {
        val record = checkNotNull(
            WaterImportBuilder.build(
                sector.copy(supplySince = "2023-01-01"), emptyList(), consulted, "id-1",
            ).profile.importRecord,
        )
        assertEquals(consulted, record.consultedOn)
        assertEquals(2026, record.listedYear)
        assertEquals("2023-01-01", record.supplySince)
        val reference = checkNotNull(record.source.reference)
        for (part in listOf("000000001", "RESEAU TEST", "00000", "VILLE DE TEST", "Quartier nord", "2026")) {
            assertTrue(part, part in reference)
        }
        assertTrue(checkNotNull(record.source.url).startsWith("https://hubeau.eaufrance.fr/"))
        assertEquals(WaterParameter.entries.toList(), record.unpublished)
    }

    @Test
    fun aCopiedCatalogueWaterKeepsTheCollectionDayInItsReference() {
        val entry = WaterProfileEntry("water.test", "Eau de test", listOf("src"), calciumMgPerL = 42.2)
        val source = dev.thotaupiqueur.brewos.core.provenance.DataSource(
            "Source", dev.thotaupiqueur.brewos.core.provenance.Reliability.INDICATIVE,
            reference = "Page.", collectedOn = LocalDate.of(2026, 11, 28),
        )
        val catalog = Catalog.EMPTY.copy(sources = mapOf("src" to source), waterProfiles = listOf(entry))
        val copied = WaterProfile.fromCatalog(entry, catalog, "id-3").ions.getValue(WaterIon.CALCIUM).source
        assertEquals("Page. Collecté le 2026-11-28.", copied?.reference)
        assertNull(copied?.collectedOn)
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
