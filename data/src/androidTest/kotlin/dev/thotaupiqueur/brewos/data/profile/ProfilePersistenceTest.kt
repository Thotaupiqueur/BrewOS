package dev.thotaupiqueur.brewos.data.profile

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.core.units.GravityUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Each [BrewOsStorage] instance reopens the database file, as after a restart of the application. */
@RunWith(AndroidJUnit4::class)
class ProfilePersistenceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun deleteTestDatabase() {
        context.deleteDatabase(DATABASE)
    }

    private fun <T> withStorage(block: suspend (BrewOsStorage) -> T): T =
        BrewOsStorage(context, DATABASE).use { storage -> runBlocking { block(storage) } }

    @Test
    fun theDefaultProfileIsCreatedOnceAndKept() {
        val created = withStorage { it.userProfiles.loadOrCreate() }
        val reloaded = withStorage { it.userProfiles.loadOrCreate() }

        assertEquals(UserProfile.DEFAULT_NAME, created.displayName)
        assertEquals(true, created.setupPending)
        assertEquals(created, reloaded)
    }

    @Test
    fun concurrentFirstLoadsReturnTheSameProfile() {
        val profiles = withStorage { storage ->
            coroutineScope { List(8) { async { storage.userProfiles.loadOrCreate() } }.awaitAll() }
        }

        assertEquals(1, profiles.distinct().size)
    }

    @Test
    fun unitsAppearanceNameAndAvatarSurviveAReopening() {
        val saved = withStorage { storage ->
            val profile = storage.userProfiles.loadOrCreate().copy(
                displayName = "Thomas",
                avatar = Avatar(byteArrayOf(-1, -40, -1)),
                units = UnitPreferences(volume = VolumeUnit.GALLONS_US, gravity = GravityUnit.PLATO),
                appearance = AppearancePreference.DARK,
                breweryName = "Brasserie du Port",
                setupPending = false,
            )
            storage.userProfiles.save(profile)
            profile
        }

        assertEquals(saved, withStorage { it.userProfiles.loadOrCreate() })
    }

    @Test
    fun removingTheAvatarIsPersisted() {
        val saved = withStorage { storage ->
            val profile = storage.userProfiles.loadOrCreate()
            storage.userProfiles.save(profile.copy(avatar = Avatar(byteArrayOf(1))))
            storage.userProfiles.save(profile)
            profile
        }

        assertEquals(saved, withStorage { it.userProfiles.loadOrCreate() })
    }

    private companion object {
        const val DATABASE = "profile-test.db"
    }
}
