package dev.thotaupiqueur.brewos.ui.catalog

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.ColorUnit
import dev.thotaupiqueur.brewos.core.units.GravityUnit
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.ui.TestCatalog
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.ui.reliabilityBadge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Expected values are those of the catalogue file, as in the iOS specification. */
class CatalogPresentationTest {
    private val catalog = TestCatalog.catalog
    private val nb = " "

    private fun builder(preferences: UnitPreferences = UnitPreferences.METRIC) =
        CatalogDetailBuilder(catalog, QuantityFormatter(preferences))

    private fun EntryDetail.fact(label: String) = facts.find { it.label == label }?.value

    private fun detail(category: CatalogCategory, id: String) = checkNotNull(builder().entry(category, id))

    @Test
    fun aMaltShowsItsValuesBoundsAndSources() {
        val detail = detail(CatalogCategory.MALTS, "malt.weyermann.premium-pilsner")

        assertEquals("2 à 3,5${nb}EBC", detail.fact("Couleur"))
        assertEquals("≥ 80,5$nb%", detail.fact("Extrait (sur sec)"))
        assertEquals("≤ 4,5$nb%", detail.fact("Humidité"))
        assertEquals(Reliability.MANUFACTURER, detail.provenance.reliability)
        assertEquals(1, detail.sources.size)
    }

    @Test
    fun coloursAndTemperaturesFollowTheUnits() {
        val srm = builder(UnitPreferences(color = ColorUnit.SRM))
            .entry(CatalogCategory.MALTS, "malt.weyermann.premium-pilsner")!!
        assertEquals("1 à 1,8${nb}SRM", srm.fact("Couleur"))

        val fahrenheit = builder(UnitPreferences(temperature = TemperatureUnit.FAHRENHEIT))
            .entry(CatalogCategory.YEASTS, "yeast.fermentis.safale-us-05")!!
        assertEquals("64,4 à 78,8$nb°F", fahrenheit.fact("Température de fermentation"))
        assertEquals("50 à 80${nb}g/hL", fahrenheit.fact("Dosage fabricant"))
        assertEquals(2, fahrenheit.sources.size)
        assertTrue("tolérance à l'alcool" in fahrenheit.missing)
    }

    @Test
    fun missingValuesAreListedNeverEstimated() {
        val detail = detail(CatalogCategory.MALTS, "malt.generic.wheat-malt")

        assertNull(detail.fact("Couleur"))
        assertTrue(detail.missing.containsAll(listOf("fabricant", "couleur", "pouvoir diastasique")))
        assertTrue(detail.provenance.isIndicative)
        assertEquals("Risque de colmatage", detail.fact("Repère indicatif"))
    }

    @Test
    fun theAngletWaterGetsNoAlkalinity() {
        val detail = detail(CatalogCategory.WATERS, "water.anglet.tap")

        assertEquals("42,2${nb}mg/L", detail.fact("Calcium (Ca²⁺)"))
        assertEquals("7,34${nb}mg/L", detail.fact("Magnésium (Mg²⁺)"))
        assertEquals("7,8", detail.fact("pH"))
        assertEquals("14,1$nb°f", detail.fact("Dureté totale"))
        assertEquals("0,1 à 0,17${nb}mg/L", detail.fact("Chlore résiduel"))
        assertNull(detail.fact("Alcalinité (TAC)"))
        assertNull(detail.fact("Bicarbonates (HCO₃⁻)"))
        assertTrue("alcalinité (TAC)" in detail.missing)
        assertTrue("bicarbonates (HCO₃⁻)" in detail.missing)
        assertEquals(Reliability.USER_ENTERED, detail.provenance.reliability)
    }

    @Test
    fun aHopShowsItsRangesAndAnAdditiveHasNoTechnicalData() {
        val magnum = detail(CatalogCategory.HOPS, "hop.hallertauer.magnum")
        assertEquals("11 à 16$nb%", magnum.fact("Acides alpha"))
        assertEquals("1,6 à 2,6${nb}mL/100 g", magnum.fact("Huiles totales"))
        assertEquals(2, magnum.sources.size)

        val citra = detail(CatalogCategory.HOPS, "hop.citra")
        assertTrue("descripteurs d'arôme" in citra.missing)

        assertEquals(listOf("toute donnée technique"), detail(CatalogCategory.ADDITIVES, "additive.yuzu").missing)
    }

    @Test
    fun aStyleFollowsTheGravityAndColourUnits() {
        val style = checkNotNull(builder().style("bjcp2021.21C"))
        assertEquals("1.060 à 1.085", style.fact("Densité initiale (DI)"))
        assertEquals("6 à 9$nb%", style.fact("Alcool"))
        assertEquals("25 à 60${nb}IBU", style.fact("Amertume"))
        assertEquals("BJCP 2021 · 21C · IPA", style.subtitle)
        assertEquals(Reliability.BIBLIOGRAPHIC, style.provenance.reliability)

        val plato = builder(UnitPreferences(gravity = GravityUnit.PLATO)).style("bjcp2021.21C")!!
        assertTrue(plato.fact("Densité initiale (DI)")!!.contains("°P"))
    }

    @Test
    fun anUnknownEntryHasNoDetail() {
        assertNull(builder().entry(CatalogCategory.HOPS, "inconnu"))
        assertNull(builder().style("inconnu"))
    }

    @Test
    fun theBadgeNamesTheWeakestReliabilityAndTheCheckDate() {
        val citra = reliabilityBadge(detail(CatalogCategory.HOPS, "hop.citra").provenance)
        assertEquals(R.string.badge_manufacturer, citra.label)
        assertEquals(LocalDate.of(2026, 11, 20), citra.verifiedOn)
        assertEquals(
            R.string.badge_indicative,
            reliabilityBadge(detail(CatalogCategory.ADDITIVES, "additive.yuzu").provenance).label,
        )
        assertEquals(
            R.string.badge_user,
            reliabilityBadge(detail(CatalogCategory.WATERS, "water.anglet.tap").provenance).label,
        )
    }

    @Test
    fun aCategoryIsSortedByNameAndSearchableWithoutAccents() {
        val all = categoryRows(catalog, CatalogCategory.HOPS, "")
        assertEquals(listOf("Citra", "Hallertauer Magnum", "Mosaic"), all.map { it.title })

        assertEquals(listOf("hop.mosaic"), categoryRows(catalog, CatalogCategory.HOPS, "PECHE").map { it.id })
        assertEquals(
            listOf("malt.generic.rice-hulls"),
            categoryRows(catalog, CatalogCategory.MALTS, "balles").map { it.id },
        )
        assertTrue(categoryRows(catalog, CatalogCategory.HOPS, "inconnu").isEmpty())
    }

    @Test
    fun stylesAreGroupedByCategoryInCodeOrder() {
        val groups = styleGroups(catalog)

        assertEquals(listOf("IPA", "Pale American Ale"), groups.map { it.category })
        assertEquals(listOf("21A", "21C"), groups.first().styles.map { it.code })
    }
}
