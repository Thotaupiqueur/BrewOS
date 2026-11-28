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
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogValidatorTest {

    private fun problems(catalog: Catalog) = CatalogValidator.problems(catalog)

    @Test
    fun acceptsOneConsistentEntryOfEachKind() {
        val catalog = catalog(
            malts = listOf(malt()),
            hops = listOf(hop()),
            yeasts = listOf(yeast()),
            additives = listOf(additive()),
            waterProfiles = listOf(water()),
            styles = listOf(style()),
        )
        assertEquals(emptyList<String>(), problems(catalog))
    }

    @Test
    fun rejectsBlankSourceTitle() {
        val sources = mapOf("s" to DataSource(title = "  ", reliability = Reliability.USER_ENTERED))
        assertEquals(listOf("Source s : titre vide."), problems(catalog(sources = sources)))
    }

    @Test
    fun requiresDateAndUrlForManufacturerAndBibliographicSourcesInSourceOrder() {
        val sources = mapOf(
            "b" to DataSource(title = "Norme", reliability = Reliability.BIBLIOGRAPHIC),
            "a" to DataSource(title = "Fiche", reliability = Reliability.MANUFACTURER, url = " "),
        )
        assertEquals(
            listOf(
                "Source a : fiabilité « Données du fabricant » sans date de vérification.",
                "Source a : fiabilité « Données du fabricant » sans URL.",
                "Source b : fiabilité « Source bibliographique » sans date de vérification.",
                "Source b : fiabilité « Source bibliographique » sans URL.",
            ),
            problems(catalog(sources = sources)),
        )
    }

    @Test
    fun rejectsIdentifierSharedBetweenTwoKinds() {
        val catalog = catalog(malts = listOf(malt(id = "x")), hops = listOf(hop(id = "x")))
        assertEquals(listOf("Identifiant en double : x."), problems(catalog))
    }

    @Test
    fun rejectsBlankEntryName() {
        assertEquals(listOf("m1 : nom vide."), problems(catalog(malts = listOf(malt(name = " \n")))))
    }

    @Test
    fun indicativeEntryNeedsANoteThatIsNotBlank() {
        val blank = catalog(additives = listOf(additive(sourceIds = listOf("s.ind"), dataNotes = " \n ")))
        assertEquals(listOf("a1 : entrée indicative sans note expliquant l'origine des données."), problems(blank))
    }

    @Test
    fun stylesNeedKnownSources() {
        val catalog = catalog(
            styles = listOf(style(id = "none", sourceIds = emptyList()), style(id = "bad", sourceIds = listOf("nope"))),
        )
        assertEquals(listOf("none : aucune source.", "bad : source inconnue « nope »."), problems(catalog))
    }

    @Test
    fun checksEveryRangeOfEveryKind() {
        val inverted = ValueRange(2.0, 1.0)
        val catalog = catalog(
            malts = listOf(
                malt().copy(
                    colorEbc = inverted,
                    extractDryBasisPercent = inverted,
                    moisturePercent = inverted,
                    kolbachIndexPercent = inverted,
                    diastaticPowerWk = inverted,
                ),
            ),
            hops = listOf(
                hop().copy(
                    alphaAcidPercent = inverted,
                    betaAcidPercent = inverted,
                    cohumulonePercentOfAlpha = inverted,
                    totalOilMlPer100g = inverted,
                ),
            ),
            yeasts = listOf(
                yeast().copy(
                    apparentAttenuationPercent = inverted,
                    dosageGramsPerHectoliter = inverted,
                    fermentationTemperatureC = inverted,
                ),
            ),
            waterProfiles = listOf(water().copy(residualChlorineMgPerL = inverted)),
            styles = listOf(
                style().copy(
                    originalGravity = inverted,
                    finalGravity = inverted,
                    ibu = inverted,
                    srm = inverted,
                    abvPercent = inverted,
                ),
            ),
        )
        assertEquals(
            listOf(
                "m1 : plage invalide pour « couleur EBC ».",
                "m1 : plage invalide pour « extrait ».",
                "m1 : plage invalide pour « humidité ».",
                "m1 : plage invalide pour « indice de Kolbach ».",
                "m1 : plage invalide pour « pouvoir diastasique ».",
                "h1 : plage invalide pour « acides alpha ».",
                "h1 : plage invalide pour « acides bêta ».",
                "h1 : plage invalide pour « cohumulone ».",
                "h1 : plage invalide pour « huiles totales ».",
                "y1 : plage invalide pour « atténuation ».",
                "y1 : plage invalide pour « dosage ».",
                "y1 : plage invalide pour « température de fermentation ».",
                "w1 : plage invalide pour « chlore résiduel ».",
                "st1 : plage invalide pour « DI ».",
                "st1 : plage invalide pour « DF ».",
                "st1 : plage invalide pour « IBU ».",
                "st1 : plage invalide pour « SRM ».",
                "st1 : plage invalide pour « ABV ».",
            ),
            problems(catalog),
        )
    }

    @Test
    fun rejectsRangeWithoutAnyBoundOrWithANonFiniteBound() {
        val catalog = catalog(
            hops = listOf(
                hop().copy(
                    alphaAcidPercent = ValueRange(),
                    betaAcidPercent = ValueRange(max = Double.POSITIVE_INFINITY),
                ),
            ),
        )
        assertEquals(
            listOf("h1 : plage invalide pour « acides alpha ».", "h1 : plage invalide pour « acides bêta »."),
            problems(catalog),
        )
    }

    @Test
    fun rejectsNegativeBoundsIncludingALoneMaximum() {
        val catalog = catalog(
            malts = listOf(malt().copy(colorEbc = ValueRange(max = -1.0))),
            styles = listOf(style().copy(ibu = ValueRange(-5.0, 10.0))),
        )
        assertEquals(
            listOf("m1 : « couleur EBC » négatif.", "st1 : « IBU » négatif."),
            problems(catalog),
        )
    }

    @Test
    fun fermentationTemperatureMayBeNegative() {
        val catalog = catalog(yeasts = listOf(yeast().copy(fermentationTemperatureC = ValueRange(-2.0, 12.0))))
        assertEquals(emptyList<String>(), problems(catalog))
    }

    @Test
    fun rejectsNegativeOrNonFiniteWaterValues() {
        val catalog = catalog(
            waterProfiles = listOf(
                water().copy(
                    calciumMgPerL = -1.0,
                    magnesiumMgPerL = Double.NaN,
                    sodiumMgPerL = -1.0,
                    sulfateMgPerL = -1.0,
                    chlorideMgPerL = -1.0,
                    bicarbonateMgPerL = -1.0,
                    ph = -1.0,
                    totalHardnessFrenchDegrees = -1.0,
                    alkalinityFrenchDegrees = Double.POSITIVE_INFINITY,
                ),
            ),
        )
        assertEquals(
            listOf(
                "w1 : « calcium » négatif.",
                "w1 : valeur non finie pour « magnésium ».",
                "w1 : « sodium » négatif.",
                "w1 : « sulfates » négatif.",
                "w1 : « chlorures » négatif.",
                "w1 : « bicarbonates » négatif.",
                "w1 : « pH » négatif.",
                "w1 : « dureté totale » négatif.",
                "w1 : valeur non finie pour « alcalinité ».",
            ),
            problems(catalog),
        )
    }

    @Test
    fun zeroIsAnAcceptedWaterValue() {
        val catalog = catalog(waterProfiles = listOf(water().copy(sodiumMgPerL = 0.0)))
        assertEquals(emptyList<String>(), problems(catalog))
    }
}
