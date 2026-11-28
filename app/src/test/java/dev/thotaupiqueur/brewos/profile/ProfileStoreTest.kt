package dev.thotaupiqueur.brewos.profile

import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileStoreTest {
    private val repository = FakeUserProfileRepository()
    private val errors = mutableListOf<Exception>()

    private fun TestScope.store() = ProfileStore(repository, this, errors::add)

    private fun ProfileStore.ready() = state.value as ProfileState.Ready

    @Test
    fun loadsOrCreatesTheProfile() = runTest {
        val store = store()
        assertEquals(ProfileState.Loading, store.state.value)

        advanceUntilIdle()

        assertEquals(UserProfile.DEFAULT_NAME, store.ready().profile.displayName)
        assertEquals(repository.stored, store.ready().profile)
    }

    @Test
    fun aLoadFailureIsReportedWithoutAnyDefaultProfileAndCanBeRetried() = runTest {
        repository.failOnLoad = true
        val store = store()
        advanceUntilIdle()

        assertEquals(ProfileState.LoadFailed, store.state.value)
        assertEquals(1, errors.size)
        val update = store.update { it.copy(displayName = "Thomas") }
        advanceUntilIdle()
        assertFalse(update.await())
        assertEquals(0, repository.saveCount)

        repository.failOnLoad = false
        store.load()
        advanceUntilIdle()
        assertEquals(UserProfile.DEFAULT_NAME, store.ready().profile.displayName)
    }

    @Test
    fun anUpdateIsStoredThenPublished() = runTest {
        val store = store()
        val update = store.update { it.copy(displayName = "Thomas") }
        advanceUntilIdle()

        assertTrue(update.await())
        assertEquals("Thomas", store.ready().profile.displayName)
        assertEquals("Thomas", repository.stored?.displayName)
        assertEquals(1, repository.saveCount)
    }

    @Test
    fun anUpdateWithoutChangeIsNotStored() = runTest {
        val store = store()
        val update = store.update { it }
        advanceUntilIdle()

        assertTrue(update.await())
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun aFailedSaveKeepsThePreviousProfileAndReportsTheError() = runTest {
        val store = store()
        advanceUntilIdle()
        repository.failOnSave = true

        val update = store.update { it.copy(displayName = "Thomas") }
        advanceUntilIdle()

        assertFalse(update.await())
        assertEquals(UserProfile.DEFAULT_NAME, store.ready().profile.displayName)
        assertTrue(store.ready().saveFailed)
        assertEquals(1, errors.size)

        store.dismissSaveError()
        assertFalse(store.ready().saveFailed)
    }

    @Test
    fun theNextSuccessfulSaveClearsTheError() = runTest {
        val store = store()
        advanceUntilIdle()
        repository.failOnSave = true
        store.update { it.copy(displayName = "A") }
        advanceUntilIdle()

        repository.failOnSave = false
        store.update { it.copy(displayName = "B") }
        advanceUntilIdle()

        assertFalse(store.ready().saveFailed)
    }

    @Test
    fun quickSuccessiveUpdatesDoNotOverwriteEachOther() = runTest {
        repository.saveDelayMillis = 100
        val store = store()

        store.update { it.copy(appearance = AppearancePreference.DARK) }
        store.update { it.copy(units = it.units.copy(temperature = TemperatureUnit.FAHRENHEIT)) }
        advanceUntilIdle()

        assertEquals(AppearancePreference.DARK, repository.stored?.appearance)
        assertEquals(TemperatureUnit.FAHRENHEIT, repository.stored?.units?.temperature)
        assertEquals(repository.stored, store.ready().profile)
    }
}
