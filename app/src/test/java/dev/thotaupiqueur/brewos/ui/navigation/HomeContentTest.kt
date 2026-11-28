package dev.thotaupiqueur.brewos.ui.navigation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.TestCatalog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeContentTest {
    private val now = Instant.ofEpochSecond(1_800_000_000)
    private val today = LocalDate.of(2027, 1, 15)
    private val profile = UserProfile("Brasseur", now)
    private val yuzu = BuiltInRecipes.yuzuHaze(now)

    private fun content(recipes: List<Recipe>, brewing: BrewingData = BrewingData()) =
        homeContent(profile, recipes, brewing, TestCatalog.catalog, QuantityFormatter(), today, ZoneOffset.UTC)

    /** A fresh installation: the built-in recipe is on the bench, shown once, with no activity made up. */
    @Test
    fun aFreshInstallationShowsTheBuiltInRecipeOnceAndNoActivity() {
        val home = content(listOf(yuzu))

        assertNull(home.brew)
        assertEquals(yuzu.id, home.bench?.recipe?.id)
        assertTrue(home.recent.isEmpty())
        assertTrue(home.favorites.isEmpty())
        assertTrue(home.activity.isEmpty())
    }

    @Test
    fun aRunningBrewLeadsAndTheBenchIsAnotherRecipe() {
        val mine = Recipe("m", "Mienne", now.plusSeconds(60))
        val brew = BrewSession("s", yuzu, null, now, now.plusSeconds(120), BrewStatus.FERMENTING)
        val finished = BrewSession("d", mine, null, now, now.plusSeconds(500), BrewStatus.DONE)

        val home = content(listOf(yuzu, mine), BrewingData(sessions = listOf(brew, finished)))

        assertEquals("s", home.brew?.session?.id)
        assertEquals(0, home.otherActiveBrews)
        assertEquals("m", home.bench?.recipe?.id)
        assertEquals(listOf(yuzu.id), home.recent.map { it.recipe.id })
    }
}
