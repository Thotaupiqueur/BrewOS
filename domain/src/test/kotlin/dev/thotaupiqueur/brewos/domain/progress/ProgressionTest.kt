package dev.thotaupiqueur.brewos.domain.progress

import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.brew.Conditioning
import dev.thotaupiqueur.brewos.domain.brew.FermentationEntry
import dev.thotaupiqueur.brewos.domain.brew.Measurement
import dev.thotaupiqueur.brewos.domain.brew.MeasurementKind
import dev.thotaupiqueur.brewos.domain.brew.PackagingMethod
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.water.WaterImportRecord
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private val now = Instant.parse("2026-11-28T12:00:00Z")
    private val today = LocalDate.of(2026, 11, 28)
    private val yuzu = BuiltInRecipes.yuzuHaze(now)
    private fun mine(id: String) = Recipe(id, "Recette $id", now)

    private fun session(id: String, packaged: Boolean = false, readings: Int = 0) = BrewSession(
        id = id, recipe = yuzu, equipment = null, startedAt = now, updatedAt = now,
        fermentation = (1..readings).map { FermentationEntry("f$id$it", now, 1.02, 19.0, "") },
        measurements = listOf(Measurement("m$id", MeasurementKind.ORIGINAL_GRAVITY, 1.05, now, "")),
        conditioning = if (packaged) Conditioning(PackagingMethod.BOTTLE_PRIMING, now, null, null, "") else null,
    )

    @Test
    fun aBuiltInRecipeIsNotTheBrewersOwnWork() {
        val stats = Progression.stats(listOf(yuzu, mine("a")), BrewingData())

        assertEquals(1, stats.getValue(BadgeStat.OWN_RECIPES))
    }

    @Test
    fun theStatisticsComeOnlyFromStoredData() {
        val imported = WaterProfile(
            "w", "Eau", importRecord = WaterImportRecord(
                DataSource("Hub'Eau", Reliability.BIBLIOGRAPHIC), today, 2026, null, emptyList(),
            ),
        )
        val brewing = BrewingData(
            equipment = listOf(EquipmentProfile("e", "Cuve", updatedAt = now)),
            waterProfiles = listOf(imported, WaterProfile("typed", "Saisie")),
            sessions = listOf(session("1", packaged = true, readings = 3), session("2", readings = 2)),
        )

        val stats = Progression.stats(emptyList(), brewing)

        assertEquals(2, stats.getValue(BadgeStat.SESSIONS))
        assertEquals(1, stats.getValue(BadgeStat.PACKAGED_SESSIONS))
        assertEquals(1, stats.getValue(BadgeStat.EQUIPMENT))
        assertEquals(1, stats.getValue(BadgeStat.IMPORTED_WATERS))
        assertEquals(5, stats.getValue(BadgeStat.FERMENTATION_READINGS))
        assertEquals(2, stats.getValue(BadgeStat.MEASUREMENTS))
    }

    @Test
    fun aBadgeIsEarnedAtItsTargetAndItsDateIsRecordedOnce() {
        val stats = Progression.stats(listOf(mine("a")), BrewingData())

        val first = Progression.report(stats, emptyList(), today)
        val status = first.statuses.first { it.badge == Badge.FIRST_RECIPE }
        assertTrue(status.earned)
        assertEquals(today, status.obtainedOn)
        assertEquals(listOf(Badge.FIRST_RECIPE), first.newlyEarned)
        assertEquals(listOf(BadgeRecord(Badge.FIRST_RECIPE, today)), first.records)

        val later = Progression.report(stats, first.records, today.plusDays(10))
        assertEquals(today, later.statuses.first { it.badge == Badge.FIRST_RECIPE }.obtainedOn)
        assertTrue(later.newlyEarned.isEmpty())
        assertEquals(first.records, later.records)
    }

    @Test
    fun deletingTheDataRemovesTheBadgeButKeepsTheFirstDateForLater() {
        val stored = listOf(BadgeRecord(Badge.FIRST_RECIPE, today))

        val report = Progression.report(Progression.stats(emptyList(), BrewingData()), stored, today.plusDays(1))
        val status = report.statuses.first { it.badge == Badge.FIRST_RECIPE }

        assertFalse(status.earned)
        assertNull("A badge not held shows no date.", status.obtainedOn)
        assertEquals(stored, report.records)
    }

    @Test
    fun progressTowardsABadgeIsCappedAtItsTarget() {
        val stats = Progression.stats(listOf("a", "b", "c", "d", "e", "f", "g").map(::mine), BrewingData())

        val statuses = Progression.report(stats, emptyList(), today).statuses
        assertEquals(5, statuses.first { it.badge == Badge.FIVE_RECIPES }.current)
        assertEquals(0, statuses.first { it.badge == Badge.FIRST_BREW }.current)
    }

    @Test
    fun theLevelGrowsWithTheBadgesHeld() {
        assertEquals(1, Progression.report(Progression.stats(emptyList(), BrewingData()), emptyList(), today).level)
        val two = Progression.stats(listOf(mine("a")), BrewingData(equipment = listOf(EquipmentProfile("e", "Cuve", updatedAt = now))))
        assertEquals(3, Progression.report(two, emptyList(), today).level)
    }

    @Test
    fun theDefaultsFillOnlyARecipeWithoutSettingsAndOnlyWithExistingItems() {
        val brewing = BrewingData(
            equipment = listOf(EquipmentProfile("e", "Cuve", updatedAt = now)),
            waterProfiles = listOf(WaterProfile("w", "Eau")),
            progress = BrewerProgress(defaultEquipmentId = "e", defaultWaterId = "w"),
        )

        assertEquals(RecipeBrewSettings("r", equipmentId = "e", waterProfileId = "w"), initialSettings("r", brewing))

        val stored = RecipeBrewSettings("r", equipmentId = null)
        assertEquals(stored, initialSettings("r", brewing.copy(recipeSettings = listOf(stored))))

        val deleted = brewing.copy(equipment = emptyList())
        assertNull(initialSettings("r", deleted).equipmentId)
    }
}
