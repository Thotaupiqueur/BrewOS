package dev.thotaupiqueur.brewos.data.catalog

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.domain.catalog.AdditiveEntry
import dev.thotaupiqueur.brewos.domain.catalog.BeerStyle
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogException
import dev.thotaupiqueur.brewos.domain.catalog.HopEntry
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.MaltEntry
import dev.thotaupiqueur.brewos.domain.catalog.WaterProfileEntry
import dev.thotaupiqueur.brewos.domain.catalog.YeastEntry
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reading, decoding and refusal of a catalogue document. All values here are fictitious. */
class CatalogLoadingTest {

    private val verified =
        """{"title":"Fiche","url":"https://example.org","verifiedOn":"2026-01-01","reliability":"manufacturer"}"""
    private val plainMalt = """{"id":"m1","name":"Malt","category":"base","tags":[],"sourceIds":["s.ok"]}"""

    private fun document(
        schemaVersion: String = "1",
        sources: String = """{"s.ok":$verified,"s.ind":{"title":"Indicatif","reliability":"indicative"}}""",
        malts: String = "[$plainMalt]",
    ) = """
        {"schemaVersion":$schemaVersion,"catalogVersion":"test","sources":$sources,"malts":$malts,
         "hops":[],"yeasts":[],"additives":[],"waterProfiles":[],"styles":[]}
    """

    private fun load(json: String): Catalog =
        BundledCatalogRepository { json.byteInputStream() }.loadCatalog()

    private fun problems(json: String): List<String> =
        assertThrows(CatalogException.Invalid::class.java) { load(json) }.problems

    private fun assertUnreadable(json: String) {
        assertThrows(CatalogException.Unreadable::class.java) { load(json) }
    }

    private fun assertProblem(fragment: String, json: String) {
        val found = problems(json)
        assertTrue(found.toString(), found.any { fragment in it })
    }

    private fun malt(extra: String, sourceIds: String = """["s.ok"]""") =
        """[{"id":"m1","name":"Malt","category":"base","tags":[],"sourceIds":$sourceIds$extra}]"""

    @Test
    fun minimalDocumentIsValid() {
        assertEquals("test", load(document()).catalogVersion)
    }

    @Test
    fun mapsEveryFieldOfTheFormat() {
        val json = """
        {
          "schemaVersion": 1,
          "catalogVersion": "v",
          "sources": {
            "s": {"title":"T","reference":"R","url":"https://example.org/a","verifiedOn":"2026-02-03",
                  "reliability":"bibliographic"},
            "u": {"title":"U","reliability":"userEntered"}
          },
          "malts": [{"id":"m","name":"M","maker":"Mk","category":"crystal","colorEBC":{"min":1,"max":2},
            "extractDryBasisPercent":{"min":3},"moisturePercent":{"max":4},
            "kolbachIndexPercent":{"min":5,"max":6},"diastaticPowerWK":{"min":7,"max":8},
            "usageNotes":"un","tags":["t"],"sourceIds":["s"],"dataNotes":"mn"}],
          "hops": [{"id":"h","name":"H","origin":"o","alphaAcidPercent":{"min":9},
            "betaAcidPercent":{"min":10},"cohumulonePercentOfAlpha":{"min":11},
            "totalOilMlPer100g":{"min":12},"aromaDescriptors":["a"],"sourceIds":["s"],"dataNotes":"hn"}],
          "yeasts": [{"id":"y","name":"Y","maker":"ym","type":"ty","form":"liquid",
            "fermentationTemperatureC":{"min":13},"apparentAttenuationPercent":{"min":14},
            "flocculation":"f","dosageGramsPerHectoliter":{"min":15},"sourceIds":["s"],"dataNotes":"yn"}],
          "additives": [{"id":"a","name":"A","category":"ac","usageNotes":"au","sourceIds":["u"],
            "dataNotes":"an"}],
          "waterProfiles": [{"id":"w","name":"W","calciumMgPerL":1.5,"magnesiumMgPerL":2.5,
            "sodiumMgPerL":3.5,"sulfateMgPerL":4.5,"chlorideMgPerL":5.5,"bicarbonateMgPerL":6.5,"ph":7.5,
            "totalHardnessFrenchDegrees":8.5,"alkalinityFrenchDegrees":9.5,
            "residualChlorineMgPerL":{"max":10.5},"sourceIds":["s"],"dataNotes":"wn"}],
          "styles": [{"id":"st","code":"c","name":"S","category":"sc","originalGravity":{"min":16},
            "finalGravity":{"min":17},"ibu":{"min":18},"srm":{"min":19},"abvPercent":{"min":20},
            "sourceIds":["s"]}]
        }
        """
        val expected = Catalog(
            catalogVersion = "v",
            sources = mapOf(
                "s" to DataSource(
                    title = "T",
                    reliability = Reliability.BIBLIOGRAPHIC,
                    reference = "R",
                    url = "https://example.org/a",
                    verifiedOn = LocalDate.of(2026, 2, 3),
                ),
                "u" to DataSource(title = "U", reliability = Reliability.USER_ENTERED),
            ),
            malts = listOf(
                MaltEntry(
                    id = "m", name = "M", category = MaltCategory.CRYSTAL, sourceIds = listOf("s"), maker = "Mk",
                    colorEbc = ValueRange(1.0, 2.0), extractDryBasisPercent = ValueRange(min = 3.0),
                    moisturePercent = ValueRange(max = 4.0), kolbachIndexPercent = ValueRange(5.0, 6.0),
                    diastaticPowerWk = ValueRange(7.0, 8.0), usageNotes = "un", tags = listOf("t"), dataNotes = "mn",
                ),
            ),
            hops = listOf(
                HopEntry(
                    id = "h", name = "H", sourceIds = listOf("s"), origin = "o",
                    alphaAcidPercent = ValueRange(min = 9.0), betaAcidPercent = ValueRange(min = 10.0),
                    cohumulonePercentOfAlpha = ValueRange(min = 11.0), totalOilMlPer100g = ValueRange(min = 12.0),
                    aromaDescriptors = listOf("a"), dataNotes = "hn",
                ),
            ),
            yeasts = listOf(
                YeastEntry(
                    id = "y", name = "Y", type = "ty", form = YeastForm.LIQUID, sourceIds = listOf("s"),
                    maker = "ym", fermentationTemperatureC = ValueRange(min = 13.0),
                    apparentAttenuationPercent = ValueRange(min = 14.0), flocculation = "f",
                    dosageGramsPerHectoliter = ValueRange(min = 15.0), dataNotes = "yn",
                ),
            ),
            additives = listOf(
                AdditiveEntry(
                    id = "a", name = "A", category = "ac", sourceIds = listOf("u"), usageNotes = "au",
                    dataNotes = "an",
                ),
            ),
            waterProfiles = listOf(
                WaterProfileEntry(
                    id = "w", name = "W", sourceIds = listOf("s"), calciumMgPerL = 1.5, magnesiumMgPerL = 2.5,
                    sodiumMgPerL = 3.5, sulfateMgPerL = 4.5, chlorideMgPerL = 5.5, bicarbonateMgPerL = 6.5,
                    ph = 7.5, totalHardnessFrenchDegrees = 8.5, alkalinityFrenchDegrees = 9.5,
                    residualChlorineMgPerL = ValueRange(max = 10.5), dataNotes = "wn",
                ),
            ),
            styles = listOf(
                BeerStyle(
                    id = "st", code = "c", name = "S", category = "sc",
                    originalGravity = ValueRange(min = 16.0), finalGravity = ValueRange(min = 17.0),
                    ibu = ValueRange(min = 18.0), srm = ValueRange(min = 19.0), abvPercent = ValueRange(min = 20.0),
                    sourceIds = listOf("s"),
                ),
            ),
        )
        assertEquals(expected, load(json))
    }

    @Test
    fun rejectsEntryWithoutSource() {
        assertProblem("aucune source", document(malts = malt("", sourceIds = "[]")))
    }

    @Test
    fun rejectsUnknownSource() {
        assertProblem("source inconnue", document(malts = malt("", sourceIds = """["nope"]""")))
    }

    @Test
    fun rejectsDuplicateIdentifiers() {
        assertProblem("Identifiant en double", document(malts = "[$plainMalt,$plainMalt]"))
    }

    @Test
    fun rejectsInvalidRange() {
        assertProblem("plage invalide", document(malts = malt(""","colorEBC":{"min":5,"max":1}""")))
    }

    @Test
    fun rejectsNegativeValue() {
        assertProblem("négatif", document(malts = malt(""","colorEBC":{"min":-1}""")))
    }

    @Test
    fun rejectsVerifiedSourceWithoutDateOrUrl() {
        val json = document(sources = """{"s.ok":{"title":"Fiche","reliability":"manufacturer"}}""")
        assertProblem("sans date de vérification", json)
        assertProblem("sans URL", json)
    }

    @Test
    fun rejectsIndicativeEntryWithoutExplanatoryNote() {
        val indicative = """["s.ind"]"""
        assertProblem("sans note", document(malts = malt("", sourceIds = indicative)))
        load(document(malts = malt(""","dataNotes":"Origine expliquée."""", sourceIds = indicative)))
    }

    @Test
    fun rejectsUnreadableVerificationDate() {
        for (date in listOf("hier", "2026-13-01", "2026-02-30", "01/02/2026")) {
            val json = document(sources = """{"s.ok":${verified.replace("2026-01-01", date)}}""")
            assertProblem("date de vérification illisible ($date)", json)
        }
    }

    @Test
    fun rejectsUnreadableUrl() {
        for (url in listOf("", "pas une adresse", "example.org", "ftp://example.org", "https://")) {
            val json = document(sources = """{"s.ok":${verified.replace("https://example.org", url)}}""")
            assertProblem("URL illisible ($url)", json)
        }
    }

    @Test
    fun rejectsUnsupportedSchemaVersionEvenWhenTheRestHasAnotherShape() {
        assertEquals(
            listOf("Version de schéma non prise en charge : 99."),
            problems(document(schemaVersion = "99")),
        )
        assertEquals(
            listOf("Version de schéma non prise en charge : 2."),
            problems("""{"schemaVersion":2,"unknown":[]}"""),
        )
    }

    @Test
    fun reportsUnreadableDocuments() {
        assertUnreadable("pas du json")
        assertUnreadable("[]")
        assertUnreadable("{}")
        assertUnreadable(document(schemaVersion = "\"un\""))
        assertUnreadable("""{"schemaVersion":1}""")
    }

    @Test
    fun refusesAnUnknownKeyInsteadOfSilentlyDroppingAValue() {
        assertUnreadable(document(malts = malt(""","colorEbc":{"min":1}""")))
        assertUnreadable(document(malts = malt(""","colorEBC":{"minimum":1}""")))
    }

    @Test
    fun refusesAMissingRequiredFieldAndAnUnknownEnumValue() {
        assertUnreadable(document(malts = """[{"id":"m1","name":"Malt","category":"base","tags":[]}]"""))
        assertUnreadable(document(malts = malt("").replace("\"base\"", "\"unknown\"")))
        assertUnreadable(document(sources = """{"s.ok":${verified.replace("manufacturer", "rumor")}}"""))
    }

    @Test
    fun reportsAMissingResource() {
        val repository = BundledCatalogRepository { throw FileNotFoundException("absent") }
        val error = assertThrows(CatalogException.ResourceMissing::class.java) { repository.loadCatalog() }
        assertEquals("catalog/catalog.json", error.resourceName)
    }

    @Test
    fun reportsAReadFailureAndClosesTheStream() {
        var closed = false
        val failing = object : InputStream() {
            override fun read(): Int = throw IOException("disque")
            override fun close() {
                closed = true
            }
        }
        assertThrows(CatalogException.Unreadable::class.java) {
            BundledCatalogRepository { failing }.loadCatalog()
        }
        assertTrue(closed)
    }
}
