package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import java.time.LocalDate

/**
 * Sources of the formulas and constants used by the calculators. Each page was read on the date
 * given. [Reliability.INDICATIVE] marks models without a primary publication that was checked.
 */
object BrewingReferences {
    private val checked: LocalDate = LocalDate.of(2026, 11, 28)

    val PALMER_EXTRACT = DataSource(
        title = "John Palmer, How to Brew, chapitre 18 « Extraction »",
        reliability = Reliability.BIBLIOGRAPHIC,
        reference = "Saccharose : 46 points par livre et par gallon US ; extrait sur sec multiplié par 46.",
        url = "https://howtobrew.com/section-3/chapter-18/",
        verifiedOn = checked,
    )

    val TINSETH = DataSource(
        title = "Glenn Tinseth, « Glenn's Hop Utilization Numbers »",
        reliability = Reliability.BIBLIOGRAPHIC,
        reference = "Formules et tableau d'utilisation. Page d'origine fermée : copie d'archive.",
        url = "https://web.archive.org/web/2022id_/https://realbeer.com/hops/research.html",
        verifiedOn = checked,
    )

    val WHIRLPOOL_TEMPERATURE = DataSource(
        title = "Alchemy Overlord, calcul des IBU pour les ajouts tardifs et au whirlpool",
        reliability = Reliability.INDICATIVE,
        reference = "Utilisation relative = 2,39 × 10^11 × e^(−9773 / T en kelvins). Modèle de blog.",
        url = "https://alchemyoverlord.wordpress.com/2015/05/12/a-modified-ibu-measurement-especially-for-late-hopping/",
        verifiedOn = checked,
    )

    val ABV_STANDARD = DataSource(
        title = "Brewer's Friend, calculateur d'alcool",
        reliability = Reliability.INDICATIVE,
        reference = "ABV = (DI − DF) × 131,25",
        url = "https://www.brewersfriend.com/abv-calculator",
        verifiedOn = checked,
    )

    val MOREY = DataSource(
        title = "BeerSmith, « Beer Color: Understanding SRM, Lovibond and EBC » (équation de Morey)",
        reliability = Reliability.INDICATIVE,
        reference = "SRM = 1,4922 × MCU^0,6859, jusqu'à environ 50 SRM. Article de Morey non consulté.",
        url = "https://beersmith.com/blog/2008/04/29/beer-color-understanding-srm-lovibond-and-ebc/",
        verifiedOn = checked,
    )

    val FORCED_CARBONATION = DataSource(
        title = "Brew Your Own, « Balancing your draft system »",
        reliability = Reliability.INDICATIVE,
        reference = "Polynôme de pression au détendeur (PSI, °F, volumes de CO₂). Origine non citée.",
        url = "https://byo.com/articles/balancing-your-draft-system-advanced-brewing/",
        verifiedOn = checked,
    )

    val RESIDUAL_CO2 = DataSource(
        title = "Beer & Brewing, calculateur de sucre de resucrage",
        reliability = Reliability.INDICATIVE,
        reference = "CO₂ résiduel = 3,0378 − 0,050062 T + 0,00026555 T². T en °F d'après la formule de " +
            "Brew Your Own (byo.com/articles/calculating-sugar-for-carbonation).",
        url = "https://www.beerandbrewing.com/tools/priming-sugar",
        verifiedOn = checked,
    )

    val SUCROSE_STOICHIOMETRY = DataSource(
        title = "Stœchiométrie : saccharose + eau → 4 éthanol + 4 CO₂, gaz parfait à 0 °C et 1 atm",
        reliability = Reliability.BIBLIOGRAPHIC,
        reference = "342,297 g/mol ; 22,414 L/mol",
    )

    val ATOMIC_WEIGHTS = DataSource(
        title = "CIAAW, masses atomiques standard abrégées",
        reliability = Reliability.BIBLIOGRAPHIC,
        url = "https://ciaaw.org/abridged-atomic-weights.htm",
        verifiedOn = checked,
    )
}
