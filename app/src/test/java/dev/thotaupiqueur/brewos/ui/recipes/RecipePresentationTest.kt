package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import dev.thotaupiqueur.brewos.ui.TestCatalog
import dev.thotaupiqueur.brewos.ui.catalog.Fact
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipePresentationTest {
    private val catalog = TestCatalog.catalog
    private val nb = " "
    private val now = Instant.ofEpochSecond(1_800_000_000)
    private val yuzu = BuiltInRecipes.yuzuHaze(now)

    private val alpha = Recipe("a", "alpha", now, updatedAt = now.plusSeconds(1), isFavorite = true)
    private val zeta = Recipe("z", "Éclair", now, updatedAt = now.plusSeconds(2))
    private val all = listOf(zeta, alpha, yuzu)

    private fun rows(filter: RecipeFilter, sort: RecipeSort) =
        recipeRows(all, filter, sort, QuantityFormatter()).map { it.name }

    private fun List<Fact>.value(label: String) = first { it.label == label }.value

    private fun detail(recipe: Recipe = yuzu, preferences: UnitPreferences = UnitPreferences.METRIC) =
        recipeDetail(recipe, catalog, QuantityFormatter(preferences))

    @Test
    fun theListCanBeFiltered() {
        assertEquals(listOf("alpha"), rows(RecipeFilter.FAVORITES, RecipeSort.RECENT))
        assertEquals(listOf("Yuzu Haze"), rows(RecipeFilter.BUILT_IN, RecipeSort.RECENT))
        assertEquals(listOf("Éclair", "alpha"), rows(RecipeFilter.MINE, RecipeSort.RECENT))
    }

    @Test
    fun theListCanBeSortedByDateOrByNameInFrenchOrder() {
        assertEquals(listOf("Éclair", "alpha", "Yuzu Haze"), rows(RecipeFilter.ALL, RecipeSort.RECENT))
        assertEquals(listOf("alpha", "Éclair", "Yuzu Haze"), rows(RecipeFilter.ALL, RecipeSort.NAME))
    }

    @Test
    fun aRowShowsTheVolumeOnlyWhenItIsDefined() {
        val rows = recipeRows(all, RecipeFilter.ALL, RecipeSort.NAME, QuantityFormatter())

        assertEquals("18${nb}L conditionnés", rows.last().volume)
        assertEquals(12, rows.last().ingredientCount)
        assertNull(rows.first().volume)
    }

    @Test
    fun undefinedValuesAreSaidToBeUndefined() {
        val empty = detail(Recipe("e", "Vide", now))

        assertEquals("Non défini", empty.general.value("Style"))
        assertEquals("Non défini", empty.general.value("Volume conditionné"))
        assertEquals("Non définie", empty.general.value("Difficulté"))
        assertEquals("Non défini", empty.process.value("Température d'empâtage"))
        assertEquals("Non définie", empty.targets.value("Densité finale visée"))
        assertTrue(empty.groups.isEmpty())
    }

    @Test
    fun factsOfTheYuzuHaze() {
        val detail = detail()

        assertEquals("18${nb}L", detail.general.value("Volume conditionné"))
        assertEquals("Hazy Pale Ale", detail.general.value("Style"))
        assertEquals("78$nb°C", detail.process.value("Mash-out"))
        assertEquals("60${nb}min", detail.process.value("Ébullition"))
        assertEquals("Non défini", detail.process.value("Durée d'empâtage"))
        assertEquals("18$nb°C à 19$nb°C", detail.process.value("Fermentation"))
        assertEquals("1.055", detail.targets.value("Densité initiale visée"))
        assertEquals("1.011 à 1.013", detail.targets.value("Densité finale visée"))
    }

    @Test
    fun aOneSidedRangeStaysABound() {
        val recipe = yuzu.copy(targets = yuzu.targets.copy(finalGravityMin = null))

        assertEquals("≤ 1.013", detail(recipe).targets.value("Densité finale visée"))
    }

    @Test
    fun factsFollowTheUnitPreferences() {
        val detail = detail(
            preferences = UnitPreferences(volume = VolumeUnit.GALLONS_US, temperature = TemperatureUnit.FAHRENHEIT),
        )

        assertEquals("4,8${nb}gal", detail.general.value("Volume conditionné"))
        assertEquals("151,7$nb°F", detail.process.value("Température d'empâtage"))
    }

    @Test
    fun ingredientsAreGroupedWithAmountsAndDetails() {
        val groups = detail().groups

        assertEquals(IngredientKind.entries.toList(), groups.map { it.kind })
        assertEquals("3,69${nb}kg", groups[0].rows[0].amount)
        assertEquals("432${nb}g", groups[0].rows[1].amount)
        assertEquals("10,8${nb}g", groups[1].rows[0].amount)
        assertEquals("Ébullition · 60${nb}min avant la fin", groups[1].rows[0].details)
        assertEquals("Whirlpool · palier de 20${nb}min · à 78$nb°C", groups[1].rows[1].details)
        assertEquals("À définir", groups[2].rows[0].amount)
    }

    @Test
    fun aYeastLineShowsHowItIsPitched() {
        val pitched = yuzu.copy(
            ingredients = yuzu.ingredients.map {
                if (it.kind != IngredientKind.YEAST) {
                    it
                } else {
                    it.copy(
                        yeastForm = YeastPitchForm.STARTER, packageCount = 2, cellsPerPackageBillions = 100.0,
                        manufacturedOn = LocalDate.of(2026, 10, 28), starterVolumeLiters = 1.5, starterGravity = 1.036,
                    )
                }
            },
        )

        assertEquals(
            "Fermentation · Starter · 2 paquets de 100${nb}milliards de cellules · fabriquée le 28 octobre 2026 · " +
                "starter de 1,5${nb}L à 1.036",
            detail(pitched).groups[2].rows[0].details,
        )
    }

    @Test
    fun eachIngredientCarriesItsProvenanceAndCatalogueLink() {
        val malts = detail().groups.first().rows

        assertEquals(CatalogCategory.MALTS, malts[0].catalogLink?.category)
        assertEquals("malt.weyermann.premium-pilsner", malts[0].catalogLink?.id)
        assertTrue(malts[1].provenance!!.isIndicative)
    }

    @Test
    fun customAndUnknownIngredientsHaveNoProvenanceAndAreToldApart() {
        fun line(id: String, catalogId: String?) = RecipeIngredient(
            id, IngredientKind.ADDITIVE, "Épice", IngredientStage.BOIL,
            catalogId = catalogId, amount = 250.0, unit = AmountUnit.MILLILITERS,
        )
        val rows = detail(yuzu.copy(ingredients = listOf(line("1", null), line("2", "additive.disparu"))))
            .groups.single().rows

        assertEquals("250${nb}mL", rows[0].amount)
        assertEquals(IngredientOrigin.CUSTOM, rows[0].origin)
        assertEquals(IngredientOrigin.NOT_IN_CATALOG, rows[1].origin)
        assertNull(rows[1].catalogLink)
    }

    @Test
    fun withoutACatalogueNoLineIsSaidToBeMissingFromIt() {
        val rows = recipeDetail(yuzu, catalog = null, QuantityFormatter()).groups.first().rows

        assertEquals(IngredientOrigin.CATALOG_UNAVAILABLE, rows.first().origin)
    }

    @Test
    fun theAnalysisOfTheYuzuHazeShowsTheGrainBill() {
        val analysis = recipeAnalysis(yuzu, catalog, QuantityFormatter())

        val grain = analysis.grain as GrainSection.Computed
        assertEquals(4, grain.shares.size)
        assertEquals(GrainShare("Pilsner", "3,69${nb}kg", "67,2$nb%"), grain.shares.first())
        assertEquals("5,49${nb}kg", grain.total)
        assertEquals("0,305${nb}kg/L", grain.perLiter)
        assertTrue(grain.explanation.limitations.isNotEmpty())
        assertTrue(analysis.issues.isNotEmpty())
        assertEquals(0, analysis.count(ValidationSeverity.WARNING))
    }

    @Test
    fun anIncompleteGrainBillListsWhatIsMissing() {
        val recipe = yuzu.copy(ingredients = yuzu.ingredients.map { it.copy(amount = null) })

        val grain = recipeAnalysis(recipe, catalog, QuantityFormatter()).grain as GrainSection.NotCalculable

        assertEquals(4, grain.missing.size)
        assertTrue(grain.missing.first().contains("Pilsner"))
    }

    @Test
    fun aRecipeWithoutCerealHasNoGrainSection() {
        assertNull(recipeAnalysis(Recipe("e", "Vide", now), catalog, QuantityFormatter()).grain)
    }
}
