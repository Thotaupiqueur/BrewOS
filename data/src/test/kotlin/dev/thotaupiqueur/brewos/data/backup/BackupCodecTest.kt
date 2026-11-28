package dev.thotaupiqueur.brewos.data.backup

import dev.thotaupiqueur.brewos.core.calculation.SaltAddition
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.water.Salt
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.backup.BackupData
import dev.thotaupiqueur.brewos.domain.backup.BackupException
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.brew.BrewStep
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.brew.Conditioning
import dev.thotaupiqueur.brewos.domain.brew.FermentationEntry
import dev.thotaupiqueur.brewos.domain.brew.Measurement
import dev.thotaupiqueur.brewos.domain.brew.MeasurementKind
import dev.thotaupiqueur.brewos.domain.brew.PackagingMethod
import dev.thotaupiqueur.brewos.domain.equipment.BrewTechnique
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.progress.Badge
import dev.thotaupiqueur.brewos.domain.progress.BadgeRecord
import dev.thotaupiqueur.brewos.domain.progress.BrewerProgress
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeDifficulty
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import dev.thotaupiqueur.brewos.domain.water.WaterImportRecord
import dev.thotaupiqueur.brewos.domain.water.WaterObservation
import dev.thotaupiqueur.brewos.domain.water.WaterParameter
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

internal object BackupFixtures {
    private val now: Instant = Instant.parse("2026-11-28T10:00:00.123Z")
    private val source = DataSource(
        "Source", Reliability.BIBLIOGRAPHIC, "réf", "https://example.org", LocalDate.of(2026, 11, 28),
    )
    private val value = SourcedValue(3.5, source)

    val importRecord = WaterImportRecord(
        source = source,
        consultedOn = LocalDate.of(2026, 11, 28),
        listedYear = 2026,
        supplySince = "2023-01-01",
        observations = listOf(
            WaterObservation(WaterParameter.SULFATE, "<0,50", "162", "2026-06-11T12:31:00Z", "S1", "L"),
            WaterObservation(WaterParameter.PH, "8,0", "264", "2026-06-11T12:31:00Z", "S1"),
        ),
    )

    private val recipe = BuiltInRecipes.yuzuHaze(now).let { recipe ->
        recipe.copy(
            difficulty = RecipeDifficulty.ADVANCED,
            plannedDurationHours = 6.5,
            referenceStyleId = "bjcp2021.21C",
            isFavorite = true,
            ingredients = recipe.ingredients.mapIndexed { index, line ->
                if (index == 0) {
                    line.copy(
                        extractDryBasisPercent = 80.0, moisturePercent = 4.0, colorEbc = 3.0,
                        attenuationPercent = 78.0, propertiesSource = "Certificat", durationDays = 2.0,
                    )
                } else {
                    line
                }
            },
        )
    }

    private val equipment = EquipmentProfile(
        "equipment", "Cuve", BrewTechnique.BIAB,
        mapOf(EquipmentField.EFFICIENCY_PERCENT to value, EquipmentField.MASH_LOSS_LITERS to SourcedValue(0.0, null)),
        now,
    )

    private val session = BrewSession(
        id = "session", recipe = recipe, equipment = equipment, startedAt = now, updatedAt = now,
        status = BrewStatus.CONDITIONING,
        steps = listOf(BrewStep("s1", "Empâtage", "détail", 60, now, now.plusSeconds(3600))),
        planned = mapOf(MeasurementKind.FINAL_GRAVITY to ValueRange(1.010, 1.012)),
        measurements = listOf(Measurement("m1", MeasurementKind.ORIGINAL_GRAVITY, 1.05, now, "note")),
        fermentation = listOf(FermentationEntry("f1", now, 1.02, 19.0, "ok")),
        conditioning = Conditioning(PackagingMethod.BOTTLE_PRIMING, now, 2.4, 20.0, "caves"),
        notes = "Notes « accentuées »",
    )

    val data = BackupData(
        createdAt = now,
        profile = UserProfile(
            "Brasseuse", now, Avatar(byteArrayOf(1, 2, 3, -1)),
            UnitPreferences(temperature = TemperatureUnit.FAHRENHEIT), AppearancePreference.DARK,
            breweryName = "Brasserie d'essai",
        ),
        recipes = listOf(recipe),
        brewing = BrewingData(
            equipment = listOf(equipment),
            waterProfiles = listOf(
                WaterProfile(
                    "water", "Eau", "Commune", "00000", "Secteur", "1", "Réseau",
                    mapOf(WaterIon.CALCIUM to value), value, null, value, "notes",
                ),
            ),
            recipeSettings = listOf(
                RecipeBrewSettings(
                    recipe.id, "equipment", value, 2.4, 4.0, "water",
                    listOf(SaltAddition(Salt.GYPSUM, 2.0), SaltAddition(Salt.EPSOM, null)), 25.0,
                ),
            ),
            sessions = listOf(session),
        ),
        appliedSeeds = listOf(BuiltInRecipes.YUZU_HAZE_SEED_KEY),
    )
}

class BackupCodecTest {
    private val data = BackupFixtures.data
    private val text = BackupCodec.encode(data)

    private fun refused(altered: String): String {
        val error = assertThrows(BackupException::class.java) { BackupCodec.decode(altered) }
        return checkNotNull(error.message)
    }

    @Test
    fun everythingSurvivesARoundTrip() {
        assertEquals(data, BackupCodec.decode(text))
    }

    @Test
    fun aNewerVersionIsNamedAsSuch() {
        assertTrue(refused(text.withVersion(5, 6)).contains("plus récente"))
    }

    /** A version 4 file is a version 5 file without the progress section. */
    private fun versionFour() = text.withVersion(5, 4).replace(Regex(""",\s*"progress": \{[^{}]*\}"""), "")

    private val progressed = data.copy(
        brewing = data.brewing.copy(
            progress = BrewerProgress(
                "equipment", "water", listOf(BadgeRecord(Badge.FIRST_RECIPE, LocalDate.of(2026, 11, 1))),
            ),
        ),
    )

    @Test
    fun theProgressSurvivesARoundTrip() {
        assertEquals(progressed, BackupCodec.decode(BackupCodec.encode(progressed)))
    }

    @Test
    fun aVersionFourBackupIsReadWithoutProgress() {
        val old = versionFour()
        assertFalse(old.contains("\"progress\""))

        assertEquals(data, BackupCodec.decode(old))
        refused(text.withVersion(5, 4))
    }

    private fun String.withVersion(from: Int, to: Int) = replace("\"version\": $from", "\"version\": $to")

    private val yeastKeys = Regex(
        """,\s*"(yeastForm|packageCount|cellsPerPackageBillions|manufacturedOn|starterVolumeLiters|starterGravity)": null""",
    )

    /** A version 3 file is a version 4 file without the yeast details. */
    private fun versionThree() = versionFour().withVersion(4, 3).replace(yeastKeys, "")

    /** A version 2 file is a version 3 file without the water import record. */
    private fun versionTwo() = versionThree().withVersion(3, 2).replace(Regex(""",\s*"importRecord": null"""), "")

    private val yeasted = data.copy(
        recipes = data.recipes.map { recipe ->
            recipe.copy(
                ingredients = recipe.ingredients.map {
                    if (it.kind != IngredientKind.YEAST) {
                        it
                    } else {
                        it.copy(
                            yeastForm = YeastPitchForm.PACK, packageCount = 1, cellsPerPackageBillions = 100.0,
                            manufacturedOn = LocalDate.of(2026, 9, 15), starterVolumeLiters = 2.0, starterGravity = 1.04,
                        )
                    }
                },
            )
        },
    )

    @Test
    fun theYeastDetailsSurviveARoundTrip() {
        assertEquals(yeasted, BackupCodec.decode(BackupCodec.encode(yeasted)))
    }

    @Test
    fun aVersionThreeBackupIsStillRead() {
        val old = versionThree()
        assertFalse(old.contains("packageCount"))

        assertEquals(data, BackupCodec.decode(old))
    }

    @Test
    fun yeastDetailsNeedVersionFour() {
        val encoded = BackupCodec.encode(yeasted).withVersion(5, 3)
        refused(encoded.replace(Regex(""",\s*"progress": \{[^{}]*\}"""), ""))
    }

    /** A version 1 file is a version 2 file without the brewery name. */
    private fun versionOne() =
        versionTwo().withVersion(2, 1).replace(Regex(""",\s*"breweryName": "[^"]*""" + "\""), "")

    private val imported = data.copy(
        brewing = data.brewing.copy(
            waterProfiles = data.brewing.waterProfiles.map { it.copy(importRecord = BackupFixtures.importRecord) },
        ),
    )

    @Test
    fun theWaterImportRecordSurvivesARoundTrip() {
        assertEquals(imported, BackupCodec.decode(BackupCodec.encode(imported)))
    }

    @Test
    fun aVersionTwoBackupIsStillRead() {
        val old = versionTwo()
        assertFalse(old.contains("importRecord"))

        assertEquals(data, BackupCodec.decode(old))
    }

    @Test
    fun aWaterImportRecordNeedsVersionThree() {
        refused(
            BackupCodec.encode(imported).withVersion(5, 2).replace(Regex(""",\s*"progress": \{[^{}]*\}"""), ""),
        )
    }

    @Test
    fun aVersionOneBackupIsStillReadWithoutABreweryName() {
        val old = versionOne()
        assertFalse(old.contains("breweryName"))

        assertEquals(data.copy(profile = data.profile?.copy(breweryName = "")), BackupCodec.decode(old))
    }

    @Test
    fun theBreweryNameMustMatchTheVersion() {
        refused(versionTwo().withVersion(2, 1))
        refused(versionOne().withVersion(1, 2))
    }

    @Test
    fun aRestoredProfileNeverAsksForTheFirstLaunchSetupAgain() {
        val pending = data.copy(profile = data.profile?.copy(setupPending = true))

        assertEquals(false, BackupCodec.decode(BackupCodec.encode(pending)).profile?.setupPending)
    }

    @Test
    fun anotherFileIsRefused() {
        refused("{}")
        refused("pas du JSON")
        refused(text.replace("brewos-backup", "autre-chose"))
    }

    @Test
    fun anUnknownKeyOrAMissingSectionIsRefused() {
        refused(text.replaceFirst("\"recipes\"", "\"recettes\""))
        refused(text.replaceFirst("{", "{\"inconnu\": 1,"))
    }

    @Test
    fun aTruncatedFileIsRefused() {
        refused(text.dropLast(text.length / 3))
    }

    @Test
    fun anUnknownEnumerationValueIsRefused() {
        refused(text.replace("\"CONDITIONING\"", "\"PERDU\""))
    }

    @Test
    fun duplicatedIdentifiersAreRefused() {
        val twice = data.copy(recipes = data.recipes + data.recipes)
        assertTrue(refused(BackupCodec.encode(twice)).contains("double"))
    }
}
