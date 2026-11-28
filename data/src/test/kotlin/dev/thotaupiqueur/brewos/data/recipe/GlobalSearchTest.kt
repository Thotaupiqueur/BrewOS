package dev.thotaupiqueur.brewos.data.recipe

import dev.thotaupiqueur.brewos.data.catalog.CatalogFile
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.search.GlobalSearch
import dev.thotaupiqueur.brewos.domain.search.SearchLabels
import dev.thotaupiqueur.brewos.domain.search.SearchResultKind
import dev.thotaupiqueur.brewos.domain.search.SearchTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchTest {
    private val catalog = CatalogFile.repository().loadCatalog()
    private val recipes = listOf(BuiltInRecipes.yuzuHaze(RecipeFixtures.now))
    private val labels = object : SearchLabels {
        override fun maltCategory(category: MaltCategory) = "cat-${category.name}"
        override fun yeastForm(form: YeastForm) = "forme-${form.name}"
    }
    private val search = GlobalSearch(labels)

    private fun targets(query: String) = search.search(query, recipes, catalog).map { it.target }

    private fun hop(id: String) = SearchTarget.Entry(CatalogCategory.HOPS, id)

    private val yuzuHaze = SearchTarget.Recipe(BuiltInRecipes.YUZU_HAZE_ID)

    @Test
    fun aBlankQueryFindsNothing() {
        assertTrue(targets("").isEmpty())
        assertTrue(targets("   ").isEmpty())
    }

    @Test
    fun findsAnIngredientAndTheRecipesUsingItNamePrefixFirst() {
        val found = targets("citra")

        assertEquals(hop("hop.citra"), found.first())
        assertTrue(yuzuHaze in found)
    }

    @Test
    fun ignoresCaseAccentsAndApostropheVariants() {
        assertTrue(hop("hop.mosaic") in targets("PECHE"))
        assertTrue(hop("hop.mosaic") in targets("pêche"))
        val oats = SearchTarget.Entry(CatalogCategory.MALTS, "malt.generic.flaked-oats")
        assertTrue(oats in targets("FLOCONS D’AVOINE"))
    }

    @Test
    fun findsStylesAndRecipesByStyleName() {
        val found = targets("hazy")

        assertTrue(SearchTarget.Style("bjcp2021.21C") in found)
        assertTrue(yuzuHaze in found)
    }

    @Test
    fun everyWordMustMatch() {
        assertTrue(targets("premium pilsner").isNotEmpty())
        assertTrue(targets("premium citra").isEmpty())
    }

    @Test
    fun findsTheWaterProfileAndTheAdditive() {
        assertTrue(SearchTarget.Entry(CatalogCategory.WATERS, "water.anglet.tap") in targets("anglet"))
        assertTrue(SearchTarget.Entry(CatalogCategory.ADDITIVES, "additive.yuzu") in targets("yuzu"))
    }

    @Test
    fun theLabelsOfTheCategoriesAreSearchableAndShown() {
        val results = search.search("cat-hulls", emptyList(), catalog)

        assertEquals(listOf("cat-HULLS"), results.map { it.subtitle })
    }

    @Test
    fun resultsAreLimitedPerKind() {
        val found = GlobalSearch(labels, maxResultsPerKind = 1).search("e", recipes, catalog)

        SearchResultKind.entries.forEach { kind -> assertTrue(found.count { it.kind == kind } <= 1) }
        assertTrue(found.isNotEmpty())
    }
}
