package dev.thotaupiqueur.brewos.ui.settings

import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameResult
import dev.thotaupiqueur.brewos.profile.FakeUserProfileRepository
import dev.thotaupiqueur.brewos.profile.ProfileStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class ProfileEditViewModelTest {
    private val repository = FakeUserProfileRepository()
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun editTest(block: suspend TestScope.(ProfileStore, ProfileEditViewModel) -> Unit) =
        runTest(dispatcher) {
            val store = ProfileStore(repository, backgroundScope)
            block(store, ProfileEditViewModel(store))
        }

    @Test
    fun nothingCanBeSavedWithoutAChange() = editTest { _, viewModel ->
        assertFalse(viewModel.canSave)
        viewModel.onNameChange("  ${viewModel.name}  ")
        assertFalse(viewModel.canSave)
    }

    @Test
    fun anInvalidNameBlocksTheSave() = editTest { _, viewModel ->
        viewModel.onNameChange("   ")
        viewModel.save()

        assertEquals(ProfileNameResult.Empty, viewModel.nameResult)
        assertFalse(viewModel.canSave)
        assertFalse(viewModel.isSaved)
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun savingTrimsAndStoresTheName() = editTest { _, viewModel ->
        viewModel.onNameChange("  Thomas  ")
        assertTrue(viewModel.canSave)

        viewModel.save()

        assertTrue(viewModel.isSaved)
        assertEquals("Thomas", viewModel.name)
        assertEquals("Thomas", repository.stored?.displayName)
    }

    @Test
    fun savingKeepsSettingsChangedSinceTheDraftWasOpened() = editTest { store, viewModel ->
        store.update { it.copy(units = it.units.copy(volume = VolumeUnit.GALLONS_US)) }

        viewModel.onNameChange("Thomas")
        viewModel.save()

        assertEquals(VolumeUnit.GALLONS_US, repository.stored?.units?.volume)
    }

    @Test
    fun aFailedSaveKeepsTheScreenOpenAndTheDraft() = editTest { _, viewModel ->
        repository.failOnSave = true
        viewModel.onNameChange("Thomas")

        viewModel.save()

        assertFalse(viewModel.isSaved)
        assertEquals("Thomas", viewModel.name)
        assertTrue(viewModel.canSave)
    }

    @Test
    fun anAvatarIsStoredOnSaveAndCanBeRemoved() = editTest { _, viewModel ->
        viewModel.importAvatar { Avatar(byteArrayOf(1)) }
        assertNull(repository.stored?.avatar)
        viewModel.save()
        assertEquals(Avatar(byteArrayOf(1)), repository.stored?.avatar)

        viewModel.removeAvatar()
        assertTrue(viewModel.canSave)
        viewModel.save()
        assertNull(repository.stored?.avatar)
    }

    @Test
    fun anUnreadableImageIsReportedAndChangesNothing() = editTest { _, viewModel ->
        viewModel.importAvatar { null }

        assertTrue(viewModel.avatarFailed)
        assertNull(viewModel.avatar)
        assertFalse(viewModel.canSave)
    }

    @Test
    fun saveWaitsForTheImportAndRemovingCancelsIt() = editTest { _, viewModel ->
        val pending = CompletableDeferred<Avatar?>()
        viewModel.onNameChange("Thomas")
        viewModel.importAvatar { pending.await() }
        assertTrue(viewModel.isImportingAvatar)
        assertFalse(viewModel.canSave)

        viewModel.removeAvatar()
        pending.complete(Avatar(byteArrayOf(1)))

        assertFalse(viewModel.isImportingAvatar)
        assertNull(viewModel.avatar)
        assertTrue(viewModel.canSave)
    }

    @Test
    fun theBreweryNameIsTrimmedStoredAndCanBeCleared() = editTest { _, viewModel ->
        viewModel.onBreweryNameChange("  Brasserie du Port ")
        assertTrue(viewModel.canSave)
        viewModel.save()
        assertEquals("Brasserie du Port", repository.stored?.breweryName)
        assertEquals("Brasserie du Port", viewModel.breweryName)

        viewModel.onBreweryNameChange("")
        assertTrue(viewModel.canSave)
        viewModel.save()
        assertEquals("", repository.stored?.breweryName)
    }

    @Test
    fun aTooLongBreweryNameBlocksTheSave() = editTest { _, viewModel ->
        viewModel.onBreweryNameChange("a".repeat(61))
        viewModel.save()

        assertEquals(ProfileNameResult.TooLong(60), viewModel.breweryResult)
        assertFalse(viewModel.canSave)
        assertEquals(0, repository.saveCount)
    }
}
