package dev.thotaupiqueur.brewos.domain.exchange

import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.equipment.BrewTechnique
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExchangeMergerTest {
    private val now = Instant.parse("2026-11-28T12:00:00Z")
    private var ids = 0
    private val newId = { "new-${ids++}" }

    private val yuzu = BuiltInRecipes.yuzuHaze(now).copy(isFavorite = true)
    private val equipment = EquipmentProfile("eq", "Cuve", BrewTechnique.BIAB, emptyMap(), now)
    private val water = WaterProfile(id = "w", name = "Eau")
    private val session = BrewSession(
        id = "s", recipe = yuzu, equipment = null, startedAt = now, updatedAt = now, status = BrewStatus.BREWING,
    )

    private fun incoming(profile: UserProfile? = null) = ExchangeData(
        createdAt = now,
        modules = ExchangeModule.entries.toSet(),
        profile = profile,
        recipes = listOf(yuzu),
        equipment = listOf(equipment),
        waterProfiles = listOf(water),
        sessions = listOf(session),
    )

    @Test
    fun withoutConflictEverythingKeepsItsIdentifiers() {
        val plan = ExchangeMerger.plan(incoming(), ExistingIds(), newId, now)

        assertEquals(listOf(yuzu.id), plan.recipes.map { it.id })
        assertEquals(yuzu.ingredients.map { it.id }, plan.recipes.single().ingredients.map { it.id })
        assertEquals(yuzu.name, plan.recipes.single().name)
        assertEquals(listOf("eq"), plan.equipment.map { it.id })
        assertEquals(listOf("s"), plan.sessions.map { it.id })
        assertEquals(0, plan.copies)
    }

    @Test
    fun anImportedRecipeIsTheUsersOwnNeverABuiltInOne() {
        val plan = ExchangeMerger.plan(incoming(), ExistingIds(), newId, now)

        assertFalse(plan.recipes.single().isBuiltIn)
    }

    @Test
    fun aConflictingRecipeIsAddedAsACopyWithNewLineIdentifiers() {
        val existing = ExistingIds(recipes = setOf(yuzu.id), ingredientLines = yuzu.ingredients.map { it.id }.toSet())

        val copy = ExchangeMerger.plan(incoming(), existing, newId, now).recipes.single()

        assertTrue(copy.id.startsWith("new-"))
        assertEquals("${yuzu.name} (importée)", copy.name)
        assertTrue(copy.ingredients.none { it.id in existing.ingredientLines })
        assertEquals(yuzu.ingredients.map { it.name }, copy.ingredients.map { it.name })
        assertFalse(copy.isFavorite)
        assertEquals(now, copy.updatedAt)
    }

    @Test
    fun aLineIdentifierAlreadyUsedElsewhereIsReplacedEvenWithoutARecipeConflict() {
        val taken = yuzu.ingredients.first().id

        val recipe = ExchangeMerger.plan(incoming(), ExistingIds(ingredientLines = setOf(taken)), newId, now)
            .recipes.single()

        assertEquals(yuzu.id, recipe.id)
        assertFalse(recipe.ingredients.any { it.id == taken })
        assertEquals(yuzu.ingredients.drop(1).map { it.id }, recipe.ingredients.drop(1).map { it.id })
    }

    @Test
    fun conflictingEquipmentWaterAndSessionsAreCopiesToo() {
        val existing = ExistingIds(equipment = setOf("eq"), waterProfiles = setOf("w"), sessions = setOf("s"))

        val plan = ExchangeMerger.plan(incoming(), existing, newId, now)

        assertEquals("Cuve (importé)", plan.equipment.single().name)
        assertEquals("Eau (importée)", plan.waterProfiles.single().name)
        assertTrue(plan.sessions.single().id.startsWith("new-"))
        assertEquals(3, plan.copies)
    }

    @Test
    fun theProfileIsTakenOnlyWhenAskedAndNeverAsksForTheSetupAgain() {
        val profile = UserProfile.default(now).copy(displayName = "Autre", setupPending = true)

        assertNull(ExchangeMerger.plan(incoming(profile), ExistingIds(), newId, now).profile)
        val taken = ExchangeMerger.plan(incoming(profile), ExistingIds(), newId, now, includeProfile = true).profile
        assertEquals("Autre", taken?.displayName)
        assertEquals(false, taken?.setupPending)
    }

    @Test
    fun theSummaryCountsWhatWillBeAdded() {
        val plan = ExchangeMerger.plan(incoming(), ExistingIds(recipes = setOf(yuzu.id)), newId, now)

        assertEquals(ImportCounts(recipes = 1, equipment = 1, waterProfiles = 1, sessions = 1), plan.counts)
        assertEquals(1, plan.copies)
    }
}
