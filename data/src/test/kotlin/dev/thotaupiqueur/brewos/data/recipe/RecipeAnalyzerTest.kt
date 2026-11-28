package dev.thotaupiqueur.brewos.data.recipe

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity.ERROR
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity.INFO
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity.WARNING
import dev.thotaupiqueur.brewos.data.catalog.CatalogFile
import dev.thotaupiqueur.brewos.data.recipe.RecipeFixtures.adding
import dev.thotaupiqueur.brewos.data.recipe.RecipeFixtures.line
import dev.thotaupiqueur.brewos.data.recipe.RecipeFixtures.malt
import dev.thotaupiqueur.brewos.data.recipe.RecipeFixtures.minimalRecipe
import dev.thotaupiqueur.brewos.data.recipe.RecipeFixtures.replacing
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.MaltEntry
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit.GRAMS
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeAnalyzer
import dev.thotaupiqueur.brewos.domain.recipe.RecipeGrainBill
import dev.thotaupiqueur.brewos.domain.recipe.RecipeTargets
import dev.thotaupiqueur.brewos.domain.recipe.entryFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rules of the iOS specification, checked against the catalogue really shipped. */
class RecipeAnalyzerTest {
    private val catalog = CatalogFile.repository().loadCatalog()
    private val analyzer = RecipeAnalyzer()

    private fun analyze(recipe: Recipe, with: Catalog = catalog) = analyzer.analyze(recipe, with)

    private fun List<ValidationIssue>.find(code: String) = firstOrNull { it.code == code }

    private fun List<ValidationIssue>.codes() = map { it.code }

    private fun List<ValidationIssue>.serious() = filter { it.severity >= WARNING }.codes()

    @Test
    fun yuzuHazeHasNoErrorOrWarning() {
        assertEquals(emptyList<String>(), analyze(BuiltInRecipes.yuzuHaze(RecipeFixtures.now)).serious())
    }

    @Test
    fun yuzuHazeReportsWhatIsGenuinelyMissing() {
        val issues = analyze(BuiltInRecipes.yuzuHaze(RecipeFixtures.now))

        val missing = issues.filter { it.code == "ingredient.amount.missing" }.flatMap { it.relatedFields }
        assertEquals(setOf("SafAle US-05", "Yuzu"), missing.toSet())
        assertNotNull(issues.find("hop.alpha.missing"))
        val indicative = checkNotNull(issues.find("data.indicative"))
        assertTrue("Munich Light" in indicative.relatedFields)
        assertEquals(INFO, indicative.severity)
        assertNull(issues.find("grain.composition.notCalculable"))
    }

    @Test
    fun everyYuzuHazeLineResolvesInTheCatalogueWithTheRightKind() {
        BuiltInRecipes.yuzuHaze(RecipeFixtures.now).ingredients.forEach {
            assertNotNull(it.name, catalog.entryFor(it))
        }
    }

    @Test
    fun noMessagePromisesARoadmapPhase() {
        val recipes = listOf(
            BuiltInRecipes.yuzuHaze(RecipeFixtures.now).copy(referenceStyleId = "bjcp2021.21C"),
            Recipe("empty", "Vide", RecipeFixtures.now),
        )
        val texts = recipes.flatMap(::analyze).flatMap { listOfNotNull(it.message, it.detail, it.suggestion) }

        assertTrue(texts.none { it.contains("phase", ignoreCase = true) })
    }

    @Test
    fun issuesAreSortedBySeverityThenCode() {
        val issues = analyze(Recipe("empty", "Vide", RecipeFixtures.now))

        assertEquals(ERROR, issues.first().severity)
        assertEquals(
            issues.sortedWith(compareByDescending<ValidationIssue> { it.severity }.thenBy { it.code }),
            issues,
        )
    }

    @Test
    fun anEmptyRecipeIsReportedPrecisely() {
        val codes = analyze(Recipe("empty", "Vide", RecipeFixtures.now)).codes()

        assertTrue(codes.containsAll(listOf("ingredients.malt.none", "volume.packaged.missing", "yeast.none")))
    }

    @Test
    fun aMinimalRecipeHasNoWarning() {
        assertEquals(emptyList<String>(), analyze(minimalRecipe()).serious())
    }

    @Test
    fun aFermenterVolumeBelowThePackagedOneIsAnError() {
        val issues = analyze(minimalRecipe().copy(fermenterVolumeLiters = 15.0))

        assertEquals(ERROR, issues.find("volume.fermenter.belowPackaged")?.severity)
    }

    @Test
    fun aMissingBaseMaltIsAWarningOnlyWhenEveryLineIsIdentified() {
        val oats = minimalRecipe().replacing(0) { it.copy(catalogId = "malt.generic.flaked-oats", name = "Avoine") }
        assertEquals(WARNING, analyze(oats).find("ingredients.malt.noBase")?.severity)

        val custom = analyze(minimalRecipe().replacing(0) { it.copy(catalogId = null, name = "Mon malt") })
        assertEquals(INFO, custom.find("ingredients.malt.noBase")?.severity)
        assertNotNull(custom.find("ingredients.custom"))
    }

    @Test
    fun anUnknownCatalogueReferenceIsFlagged() {
        val recipe = minimalRecipe().adding(
            line(IngredientKind.ADDITIVE, "additive.disparu", "Épice", 5.0, GRAMS, IngredientStage.BOIL),
        )

        assertEquals(WARNING, analyze(recipe).find("ingredient.catalog.notFound")?.severity)
    }

    @Test
    fun aReferenceToAnEntryOfAnotherKindIsNotAccepted() {
        val recipe = minimalRecipe().adding(
            line(IngredientKind.HOP, "malt.generic.wheat-malt", "Faux", 5.0, GRAMS, IngredientStage.DRY_HOP),
        )

        assertNotNull(analyze(recipe).find("ingredient.catalog.notFound"))
    }

    @Test
    fun theSeverityOfAMissingAmountDependsOnTheKind() {
        val recipe = minimalRecipe()
            .replacing(1) { it.copy(amount = null) }
            .adding(malt("malt.generic.munich-light", "Munich", null))

        val missing = analyze(recipe).filter { it.code == "ingredient.amount.missing" }

        assertEquals(WARNING, missing.first { it.relatedFields == listOf("Munich") }.severity)
        assertEquals(INFO, missing.first { it.relatedFields == listOf("US-05") }.severity)
    }

    @Test
    fun hopTimingAndWhirlpoolTemperatureAreRequired() {
        val codes = analyze(
            minimalRecipe().adding(
                line(IngredientKind.HOP, "hop.citra", "Citra", 20.0, GRAMS, IngredientStage.BOIL, alpha = 12.0),
                line(
                    IngredientKind.HOP, "hop.mosaic", "Mosaic", 20.0, GRAMS, IngredientStage.WHIRLPOOL,
                    timing = 20, alpha = 12.0,
                ),
            ),
        ).codes()

        assertTrue(codes.containsAll(listOf("hop.timing.missing", "hop.whirlpool.temperatureMissing")))
    }

    @Test
    fun anAlphaOutsideTheCatalogueRangeIsOnlyInformational() {
        fun magnum(alpha: Double) = minimalRecipe().adding(
            line(
                IngredientKind.HOP, "hop.hallertauer.magnum", "Magnum", 10.0, GRAMS, IngredientStage.BOIL,
                timing = 60, alpha = alpha,
            ),
        )

        assertEquals(INFO, analyze(magnum(18.0)).find("hop.alpha.outsideCatalogRange")?.severity)
        assertNull(analyze(magnum(13.0)).find("hop.alpha.outsideCatalogRange"))

        val manufacturer = checkNotNull(analyze(magnum(18.0)).find("hop.alpha.outsideCatalogRange"))
        assertTrue("plage du fabricant" in manufacturer.detail.orEmpty())
        val indicative = catalog.copy(
            sources = catalog.sources.mapValues { it.value.copy(reliability = Reliability.INDICATIVE) },
        )
        val aggregated = checkNotNull(analyze(magnum(18.0), indicative).find("hop.alpha.outsideCatalogRange"))
        assertTrue("plage indicative du catalogue" in aggregated.detail.orEmpty())
        assertFalse("fabricant" in aggregated.detail.orEmpty())
    }

    @Test
    fun aFermentationTemperatureOutsideTheYeastRangeIsAWarning() {
        fun fermentedAt(low: Double, high: Double) = minimalRecipe().let {
            it.copy(process = it.process.copy(fermentationTemperatureMinC = low, fermentationTemperatureMaxC = high))
        }

        val issue = checkNotNull(analyze(fermentedAt(10.0, 12.0)).find("yeast.temperature.outsideRange"))
        assertEquals(WARNING, issue.severity)
        assertTrue(issue.detail!!, issue.detail!!.contains("18 à 26"))
        assertNull(analyze(fermentedAt(18.0, 19.0)).find("yeast.temperature.outsideRange"))

        val fahrenheit = RecipeAnalyzer(
            QuantityFormatter(UnitPreferences(temperature = TemperatureUnit.FAHRENHEIT)),
        ).analyze(fermentedAt(10.0, 12.0), catalog)
        val detail = checkNotNull(fahrenheit.find("yeast.temperature.outsideRange")?.detail)
        assertTrue(detail, detail.contains("64,4 à 78,8 °F") && detail.contains("50 °F"))
        assertTrue(detail, !detail.contains("°C"))
    }

    @Test
    fun severalYeastsAndAnInvertedTemperatureRangeAreReported() {
        val recipe = minimalRecipe().adding(
            line(IngredientKind.YEAST, null, "Autre", 5.0, GRAMS, IngredientStage.FERMENTATION),
        ).let {
            it.copy(process = it.process.copy(fermentationTemperatureMinC = 20.0, fermentationTemperatureMaxC = 18.0))
        }

        assertTrue(analyze(recipe).codes().containsAll(listOf("yeast.multiple", "process.fermentation.inverted")))
    }

    @Test
    fun theFiltrationRiskIsFlaggedWithoutHullsAndSaysItIsEmpirical() {
        val risky = minimalRecipe().replacing(0) { it.copy(amount = 5.0) }
            .adding(malt("malt.generic.wheat-malt", "Blé", 3.0))
        val issue = checkNotNull(analyze(risky).find("grain.filtrationRisk"))
        assertEquals(WARNING, issue.severity)
        assertTrue(issue.detail!!.contains("Règle empirique"))

        val helped = risky.adding(malt("malt.generic.rice-hulls", "Balles de riz", 0.3))
        assertNull(analyze(helped).find("grain.filtrationRisk"))
    }

    @Test
    fun theFiltrationRuleUsesTheConfiguredThreshold() {
        val recipe = minimalRecipe().replacing(0) { it.copy(amount = 5.0) }
            .adding(malt("malt.generic.wheat-malt", "Blé", 1.0)) // 16.7 %

        assertNull(analyze(recipe).find("grain.filtrationRisk"))
        val strict = RecipeAnalyzer(thresholds = RecipeAnalyzer.Thresholds(filtrationRiskMinShare = 0.10))
        assertNotNull(strict.analyze(recipe, catalog).find("grain.filtrationRisk"))
    }

    @Test
    fun theSpecialtyShareUsesTheCatalogueCategory() {
        val extended = catalog.copy(
            sources = catalog.sources + ("src.test" to DataSource("Test", Reliability.INDICATIVE)),
            malts = catalog.malts + MaltEntry(
                id = "malt.test.crystal",
                name = "Crystal test",
                category = MaltCategory.CRYSTAL,
                sourceIds = listOf("src.test"),
                dataNotes = "Entrée de test.",
            ),
        )
        fun withCrystal(kilograms: Double) = minimalRecipe().replacing(0) { it.copy(amount = 4.0) }
            .adding(malt("malt.test.crystal", "Crystal", kilograms))

        assertEquals(WARNING, analyze(withCrystal(1.5), extended).find("grain.specialtyShare")?.severity) // 27 %
        assertNull(analyze(withCrystal(0.5), extended).find("grain.specialtyShare")) // 11 %
    }

    @Test
    fun aGrainBillWithAMissingMassIsNotCalculableAndNamesEveryMissingMass() {
        // Over the empirical threshold if the lines without a mass were silently dropped (as in iOS).
        val recipe = minimalRecipe().replacing(0) { it.copy(amount = 1.0) }.adding(
            malt("malt.generic.wheat-malt", "Blé", 3.0),
            malt("malt.generic.munich-light", "Munich", null),
            malt(null, "Mystère", null),
        )

        val issues = analyze(recipe)

        assertNull(issues.find("grain.filtrationRisk"))
        val notCalculable = checkNotNull(issues.find("grain.composition.notCalculable"))
        assertEquals(INFO, notCalculable.severity)
        assertTrue(notCalculable.detail!!.contains("Munich") && notCalculable.detail!!.contains("Mystère"))
        val result = RecipeGrainBill.calculate(recipe, catalog, QuantityFormatter())
        assertEquals(2, (result as CalculationResult.NonCalculable).missing.size)
    }

    @Test
    fun aMaltEnteredAsAVolumeHasNoMass() {
        val recipe = minimalRecipe().replacing(0) { it.copy(unit = dev.thotaupiqueur.brewos.domain.recipe.AmountUnit.LITERS) }

        val result = RecipeGrainBill.calculate(recipe, catalog, QuantityFormatter())

        assertTrue(result is CalculationResult.NonCalculable)
    }

    @Test
    fun riceHullsAreNotCountedInTheYuzuHazeGrainBill() {
        val result = RecipeGrainBill.calculate(
            BuiltInRecipes.yuzuHaze(RecipeFixtures.now), catalog, QuantityFormatter(),
        ) as CalculationResult.Computed

        assertEquals(4, result.value.shares.size)
        assertEquals(5.49, result.value.totalMass.kilograms, 1e-9)
        assertEquals(67.2131, result.value.shares.first().percent, 1e-3)
        assertEquals(0.305, result.value.kilogramsPerLiter!!, 1e-9) // 5.49 kg for 18 L packaged
    }

    @Test
    fun gravityTargetsMustBeCoherent() {
        val inverted = minimalRecipe().copy(targets = RecipeTargets(1.050, 1.012, 1.010))
        assertTrue("target.fg.inverted" in analyze(inverted).codes())

        val aboveOg = minimalRecipe().copy(targets = RecipeTargets(1.050, 1.050, null))
        assertTrue("target.fg.aboveOG" in analyze(aboveOg).codes())
    }

    @Test
    fun aReferenceStyleComparesOnlyTheTypedTargets() {
        val recipe = minimalRecipe().copy(
            referenceStyleId = "bjcp2021.21C",
            targets = RecipeTargets(1.055, 1.011, 1.013),
        )
        val issues = analyze(recipe)

        assertEquals(INFO, issues.find("target.og.outsideStyle")?.severity)
        assertNull(issues.find("target.fg.outsideStyle"))
        assertNotNull(issues.find("style.comparison.pending"))
        val inside = recipe.copy(targets = recipe.targets.copy(originalGravity = 1.070))
        assertNull(analyze(inside).find("target.og.outsideStyle"))
    }

    @Test
    fun anUnknownReferenceStyleIsFlagged() {
        val issues = analyze(minimalRecipe().copy(referenceStyleId = "bjcp2021.inconnu"))

        assertEquals(WARNING, issues.find("style.reference.notFound")?.severity)
    }
}
