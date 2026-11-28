package dev.thotaupiqueur.brewos.ui.setup

import dev.thotaupiqueur.brewos.brew.BrewingState
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.brew.FakeBrewRepository
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.domain.equipment.BrewTechnique
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameResult
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.profile.FakeUserProfileRepository
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SetupViewModelTest {
    private val profiles = FakeUserProfileRepository()
    private val brewing = FakeBrewRepository()
    private val dispatcher = UnconfinedTestDispatcher()
    private val now: Instant = Instant.parse("2026-11-28T10:00:00Z")
    private val water = WaterProfile("water", "Eau de la commune")

    private lateinit var profileStore: ProfileStore
    private lateinit var brewingStore: BrewingStore

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun setupTest(block: suspend TestScope.(SetupViewModel) -> Unit) = runTest(dispatcher) {
        profileStore = ProfileStore(profiles, backgroundScope)
        brewingStore = BrewingStore(brewing, backgroundScope)
        block(SetupViewModel(profileStore, brewingStore, equipmentId = "equipment", now = { now }))
    }

    private fun stored(): UserProfile = checkNotNull(profiles.stored)

    private fun SetupViewModel.goTo(target: SetupStep) {
        while (step != target) {
            val before = step
            next()
            check(step != before) { "Blocked on $before" }
        }
    }

    private fun SetupViewModel.fillEquipment() {
        onEquipmentChange(
            equipment.copy(name = "Ma cuve", technique = BrewTechnique.BIAB)
                .withValue(EquipmentField.MASH_LOSS_LITERS) { it.copy(value = "1,5", citation = "Mesure") },
        )
    }

    @Test
    fun theSetupStartsOnTheWelcomeWithAnEmptyDraft() = setupTest { viewModel ->
        assertEquals(SetupStep.WELCOME, viewModel.step)
        assertEquals("", viewModel.name)
        assertEquals("", viewModel.breweryName)
        assertNull(viewModel.picture.avatar)
        assertEquals(UnitPreferences.METRIC, viewModel.units)
        assertNull(viewModel.water)
        assertTrue(viewModel.equipment.isBlank)
    }

    @Test
    fun theStepsFollowEachOtherAndBackReturnsToThePreviousOne() = setupTest { viewModel ->
        val visited = mutableListOf(viewModel.step)
        repeat(5) {
            viewModel.next()
            visited.add(viewModel.step)
        }
        assertEquals(SetupStep.entries.toList(), visited)
        viewModel.next()
        assertEquals(SetupStep.SUMMARY, viewModel.step)

        viewModel.back()
        assertEquals(SetupStep.EQUIPMENT, viewModel.step)
        repeat(10) { viewModel.back() }
        assertEquals(SetupStep.WELCOME, viewModel.step)
    }

    @Test
    fun skippingTheWholeSetupOnlyEndsIt() = setupTest { viewModel ->
        val before = stored()

        viewModel.skipSetup()

        assertEquals(before.copy(setupPending = false), stored())
        assertEquals(0, brewing.writeCount)
    }

    @Test
    fun nothingIsStoredBeforeTheEnd() = setupTest { viewModel ->
        viewModel.next()
        viewModel.onNameChange("Camille")
        viewModel.chooseWater(water)
        viewModel.fillEquipment()
        viewModel.goTo(SetupStep.SUMMARY)

        assertEquals(0, profiles.saveCount)
        assertEquals(0, brewing.writeCount)
    }

    @Test
    fun finishingStoresTheProfileTheWaterAndTheEquipment() = setupTest { viewModel ->
        viewModel.next()
        viewModel.onNameChange("  Camille ")
        viewModel.onBreweryNameChange(" Brasserie du Port ")
        viewModel.picture.import { Avatar(byteArrayOf(1)) }
        viewModel.onUnitsChange { it.copy(temperature = TemperatureUnit.FAHRENHEIT) }
        viewModel.chooseWater(water)
        viewModel.fillEquipment()
        viewModel.goTo(SetupStep.SUMMARY)

        viewModel.finish()

        val profile = stored()
        assertEquals("Camille", profile.displayName)
        assertEquals("Brasserie du Port", profile.breweryName)
        assertEquals(Avatar(byteArrayOf(1)), profile.avatar)
        assertEquals(TemperatureUnit.FAHRENHEIT, profile.units.temperature)
        assertFalse(profile.setupPending)
        assertEquals(listOf(water), brewing.data.waterProfiles)
        val equipment = brewing.data.equipment.single()
        assertEquals("equipment", equipment.id)
        assertEquals("Ma cuve", equipment.name)
        assertEquals(setOf(EquipmentField.MASH_LOSS_LITERS), equipment.values.keys)
        assertEquals(1.5, equipment.values.getValue(EquipmentField.MASH_LOSS_LITERS).value, 0.0)
        assertEquals(now, equipment.updatedAt)
        assertNull(viewModel.failure)
    }

    @Test
    fun anEmptyDraftKeepsTheDefaultNameAndCreatesNothing() = setupTest { viewModel ->
        viewModel.goTo(SetupStep.SUMMARY)

        viewModel.finish()

        assertEquals(UserProfile.DEFAULT_NAME, stored().displayName)
        assertEquals("", stored().breweryName)
        assertFalse(stored().setupPending)
        assertEquals(0, brewing.writeCount)
    }

    @Test
    fun aTooLongNameBlocksTheIdentityStep() = setupTest { viewModel ->
        viewModel.next()
        viewModel.onNameChange("a".repeat(41))
        assertEquals(ProfileNameResult.TooLong(40), viewModel.nameError)
        assertFalse(viewModel.canContinue)
        viewModel.next()
        assertEquals(SetupStep.IDENTITY, viewModel.step)

        viewModel.onNameChange("   ")
        assertNull(viewModel.nameError)
        viewModel.onBreweryNameChange("a".repeat(61))
        assertEquals(ProfileNameResult.TooLong(60), viewModel.breweryError)
        assertFalse(viewModel.canContinue)

        viewModel.onBreweryNameChange("")
        assertNull(viewModel.breweryError)
        assertTrue(viewModel.canContinue)
    }

    @Test
    fun theIdentityStepWaitsForThePictureImport() = setupTest { viewModel ->
        viewModel.next()
        viewModel.picture.import { awaitCancellation() }
        assertFalse(viewModel.canContinue)

        viewModel.picture.remove()
        assertTrue(viewModel.canContinue)
    }

    @Test
    fun anIncompleteEquipmentBlocksUntilItIsSkipped() = setupTest { viewModel ->
        viewModel.goTo(SetupStep.EQUIPMENT)
        viewModel.onEquipmentChange(viewModel.equipment.copy(technique = BrewTechnique.BIAB))
        assertFalse(viewModel.canContinue)

        viewModel.skipStep()

        assertEquals(SetupStep.SUMMARY, viewModel.step)
        assertTrue(viewModel.equipment.isBlank)
    }

    @Test
    fun skippingAStepForgetsWhatWasEnteredOnItOnly() = setupTest { viewModel ->
        viewModel.next()
        viewModel.onNameChange("a".repeat(41))
        viewModel.picture.import { Avatar(byteArrayOf(1)) }
        viewModel.skipStep()
        assertEquals(SetupStep.UNITS, viewModel.step)
        assertEquals("", viewModel.name)
        assertNull(viewModel.picture.avatar)

        viewModel.onUnitsChange { it.copy(temperature = TemperatureUnit.FAHRENHEIT) }
        viewModel.next()
        viewModel.chooseWater(water)
        viewModel.skipStep()

        assertEquals(SetupStep.EQUIPMENT, viewModel.step)
        assertNull(viewModel.water)
        assertEquals(TemperatureUnit.FAHRENHEIT, viewModel.units.temperature)
    }

    @Test
    fun theWelcomeAndTheSummaryAreNotSkippableSteps() = setupTest { viewModel ->
        viewModel.skipStep()
        assertEquals(SetupStep.WELCOME, viewModel.step)

        viewModel.goTo(SetupStep.SUMMARY)
        viewModel.skipStep()
        assertEquals(SetupStep.SUMMARY, viewModel.step)
    }

    @Test
    fun aFailedBrewingWriteKeepsTheSetupOpenAndCanBeRetried() = setupTest { viewModel ->
        viewModel.chooseWater(water)
        viewModel.fillEquipment()
        viewModel.goTo(SetupStep.SUMMARY)
        brewing.failOnEquipment = true

        viewModel.finish()

        assertEquals(SetupFailure.BREWING_DATA, viewModel.failure)
        assertTrue(stored().setupPending)
        assertFalse(viewModel.isSaving)
        // The banner of the brewing screens must not keep an error already shown here.
        assertFalse((brewingStore.state.value as BrewingState.Ready).saveFailed)

        brewing.failOnEquipment = false
        viewModel.finish()

        assertNull(viewModel.failure)
        assertFalse(stored().setupPending)
        assertEquals(listOf(water), brewing.data.waterProfiles)
        assertEquals(1, brewing.data.equipment.size)
    }

    @Test
    fun unreadableBrewingDataDoesNotBlockAProfileAlone() = setupTest { viewModel ->
        brewing.failOnLoad = true
        brewingStore.reload()
        viewModel.goTo(SetupStep.SUMMARY)

        viewModel.finish()

        assertFalse(stored().setupPending)
    }

    @Test
    fun finishingReadsTheBrewingDataAgainAfterAFailedLoading() = setupTest { viewModel ->
        brewing.failOnLoad = true
        brewingStore.reload()
        viewModel.chooseWater(water)
        viewModel.goTo(SetupStep.SUMMARY)
        viewModel.finish()
        assertEquals(SetupFailure.BREWING_DATA, viewModel.failure)

        brewing.failOnLoad = false
        viewModel.finish()

        assertEquals(listOf(water), brewing.data.waterProfiles)
        assertFalse(stored().setupPending)
    }

    @Test
    fun aFailedProfileSaveIsReported() = setupTest { viewModel ->
        viewModel.goTo(SetupStep.SUMMARY)
        profiles.failOnSave = true

        viewModel.finish()

        assertEquals(SetupFailure.PROFILE, viewModel.failure)
        assertTrue(stored().setupPending)
        assertFalse((profileStore.state.value as ProfileState.Ready).saveFailed)
        viewModel.dismissFailure()
        assertNull(viewModel.failure)
    }

    /** What a failed attempt already stored must not stay once the user has given it up. */
    @Test
    fun givingUpAfterAFailedAttemptRemovesWhatItHadStored() = setupTest { viewModel ->
        viewModel.chooseWater(water)
        viewModel.fillEquipment()
        viewModel.goTo(SetupStep.SUMMARY)
        profiles.failOnSave = true
        viewModel.finish()
        assertEquals(1, brewing.data.waterProfiles.size)
        assertEquals(1, brewing.data.equipment.size)

        profiles.failOnSave = false
        repeat(10) { viewModel.back() }
        viewModel.skipSetup()

        assertTrue(brewing.data.waterProfiles.isEmpty())
        assertTrue(brewing.data.equipment.isEmpty())
        assertFalse(stored().setupPending)
    }

    @Test
    fun replacingTheWaterAfterAFailedAttemptLeavesOnlyTheNewOne() = setupTest { viewModel ->
        viewModel.chooseWater(water)
        viewModel.goTo(SetupStep.SUMMARY)
        profiles.failOnSave = true
        viewModel.finish()

        profiles.failOnSave = false
        val other = WaterProfile("other", "Autre eau")
        viewModel.chooseWater(other)
        viewModel.finish()

        assertEquals(listOf(other), brewing.data.waterProfiles)
    }

    @Test
    fun aSecondTapWhileSavingDoesNothing() = setupTest { viewModel ->
        viewModel.chooseWater(water)
        viewModel.goTo(SetupStep.SUMMARY)
        brewing.writeDelayMillis = 100

        viewModel.finish()
        assertTrue(viewModel.isSaving)
        viewModel.finish()
        viewModel.back()
        assertEquals(SetupStep.SUMMARY, viewModel.step)
        // The stores run in the background scope, whose delays only move with an explicit advance.
        testScheduler.advanceTimeBy(1_000)

        assertEquals(1, brewing.writeCount)
        assertEquals(1, profiles.saveCount)
        assertFalse(viewModel.isSaving)
    }
}
