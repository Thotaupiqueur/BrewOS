package dev.thotaupiqueur.brewos.data.water

import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.water.PublishedResult
import dev.thotaupiqueur.brewos.domain.water.WaterSector
import dev.thotaupiqueur.brewos.domain.water.WaterSourceException
import java.io.IOException
import java.net.URI
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Responses are reduced copies of real Hub'Eau answers read on 2026-11-28 (public open data). */
class HubEauWaterQualitySourceTest {
    private val requests = mutableListOf<URI>()
    private val consulted = LocalDate.of(2026, 11, 28)

    private fun source(answer: (URI) -> String) = HubEauWaterQualitySource(currentYear = { 2026 }) { uri ->
        requests.add(uri)
        answer(uri)
    }

    private fun page(data: String, next: String = "null") =
        """{"count":1,"first":"x","last":null,"prev":null,"next":$next,"api_version":"v1","data":[$data]}"""

    private fun network(year: String, district: String = "-", code: String = "035004230") =
        """{"code_commune":"35238","nom_commune":"RENNES","nom_quartier":"$district","code_reseau":"$code",""" +
            """"nom_reseau":"CEBR_VILLEJEAN","debut_alim":"2023-01-01","annee":"$year"}"""

    private val sector = WaterSector("35238", "RENNES", null, "035004230", "CEBR_VILLEJEAN", 2026)

    private fun result(code: String, unit: String, text: String, numeric: Double = 0.0) =
        """{"code_parametre":"$code","code_unite":"$unit","resultat_alphanumerique":"$text",""" +
            """"resultat_numerique":$numeric,"date_prelevement":"2026-05-06T13:15:00Z","code_prelevement":"03500181188"}"""

    @Test
    fun sectorsAreListedOnceForTheLatestYearOfEachCommune() {
        val sectors = source {
            page(
                listOf(
                    network("2025"), network("2026"), network("2026", "Centre", "035000001"),
                    network("2019", code = "035009999"),
                ).joinToString(","),
            )
        }.searchSectors("35238")
        assertEquals(listOf(null, "Centre"), sectors.map { it.district }.sortedBy { it.orEmpty() })
        assertTrue(sectors.all { it.year == 2026 })
        assertTrue(requests.single().query.contains("code_commune=35238"))
    }

    /** On the real service, a search without a year times out or answers 502. */
    @Test
    fun everySearchIsLimitedToAYearAndFallsBackToThePreviousOne() {
        val sectors = source { uri ->
            if ("annee=2025" in uri.query) page(network("2025")) else page("")
        }.searchSectors("35238")
        assertEquals(listOf(2025), sectors.map { it.year })
        assertEquals(2, requests.size)
        assertTrue("annee=2026" in requests.first().query)
    }

    @Test
    fun nothingInEitherYearIsAnEmptyResult() {
        assertEquals(emptyList<WaterSector>(), source { page("") }.searchSectors("35238"))
        assertEquals(2, requests.size)
    }

    @Test
    fun aNameIsSearchedByNameAndEncoded() {
        source { page(network("2026")) }.searchSectors("  Saint-Jean d'Illac ")
        val raw = requests.single().rawQuery
        assertTrue(raw, raw.contains("nom_commune=Saint-Jean+d%27Illac"))
    }

    @Test
    fun aTooBroadSearchIsRefusedRatherThanTruncated() {
        val error = assertThrows(WaterSourceException::class.java) {
            source { page(network("2026"), next = "\"https://x\"") }.searchSectors("Saint")
        }
        assertTrue(checkNotNull(error.message).contains("trop large"))
    }

    @Test
    fun aVeryShortQueryMakesNoRequest() {
        assertThrows(WaterSourceException::class.java) { source { page("") }.searchSectors("a") }
        assertTrue(requests.isEmpty())
    }

    @Test
    fun theProfileKeepsPublishedValuesAndNeverReadsAThresholdAsZero() {
        val import = source { uri ->
            when {
                "code_parametre=1374" in uri.query -> page(result("1374", "162", "52,5", 52.5))
                "code_parametre=1375" in uri.query -> page(result("1375", "162", "<5"))
                else -> page("")
            }
        }.fetchProfile(sector, consulted, "id")
        assertEquals(52.5, import.profile.ions.getValue(WaterIon.CALCIUM).value, 0.0)
        assertNull(import.profile.ions[WaterIon.SODIUM])
        assertNull(import.profile.alkalinityFrenchDegrees)
        assertEquals(9, requests.size)
        assertTrue(requests.all { "code_reseau=035004230" in it.query && "code_commune=35238" in it.query })
    }

    @Test
    fun theSectorKeepsTheStartOfSupply() {
        assertEquals("2023-01-01", source { page(network("2026")) }.searchSectors("35238").single().supplySince)
    }

    /** Copy of a real answer: `resultat_numerique` is 0 for a result below a threshold. */
    @Test
    fun aCensoredResultKeepsItsThresholdDateSampleAndPlace() {
        val import = source { uri ->
            if ("code_parametre=1338" in uri.query) {
                page(
                    """{"code_parametre":"1338","code_unite":"162","resultat_alphanumerique":"<0,50",""" +
                        """"resultat_numerique":0.0,"date_prelevement":"2026-06-11T12:31:00Z",""" +
                        """"code_prelevement":"07300263550","code_lieu_analyse":"L"}""",
                )
            } else {
                page("")
            }
        }.fetchProfile(sector, consulted, "id")
        assertNull(import.profile.ions[WaterIon.SULFATE])
        val observation = checkNotNull(import.profile.importRecord).observations.single()
        assertEquals(PublishedResult.BelowThreshold(0.5), observation.result)
        assertEquals("2026-06-11T12:31:00Z", observation.sampledAt)
        assertEquals("07300263550", observation.sampleCode)
        assertEquals("L", observation.analysisPlaceCode)
        assertTrue(requests.all { "code_lieu_analyse" in it.query })
    }

    @Test
    fun anUnavailableServiceFailsTheWholeImport() {
        val error = assertThrows(WaterSourceException::class.java) {
            source { uri ->
                if ("code_parametre=1347" in uri.query) throw IOException("réponse HTTP 502 du serveur.")
                page("")
            }.fetchProfile(sector, consulted, "id")
        }
        assertTrue(checkNotNull(error.message).contains("502"))
    }

    @Test
    fun anUnreadableAnswerIsReported() {
        for (answer in listOf("<html>Proxy Error</html>", """{"count":0}""", "")) {
            assertThrows(WaterSourceException::class.java) { source { answer }.searchSectors("35238") }
        }
    }
}
