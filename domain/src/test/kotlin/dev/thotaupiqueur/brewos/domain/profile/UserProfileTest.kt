package dev.thotaupiqueur.brewos.domain.profile

import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {
    @Test
    fun defaultProfileUsesMetricUnitsAndFollowsTheSystemAppearance() {
        val now = Instant.ofEpochMilli(1_800_000_000_000)
        val profile = UserProfile.default(now)

        assertEquals("Brasseur", profile.displayName)
        assertEquals(now, profile.createdAt)
        assertNull(profile.avatar)
        assertEquals(UnitPreferences.METRIC, profile.units)
        assertEquals(AppearancePreference.SYSTEM, profile.appearance)
        assertEquals("", profile.breweryName)
    }

    @Test
    fun onlyANewlyCreatedProfileStillWaitsForTheFirstLaunchSetup() {
        val now = Instant.ofEpochMilli(1_800_000_000_000)

        assertTrue(UserProfile.default(now).setupPending)
        assertFalse(UserProfile("Thomas", now).setupPending)
    }

    @Test
    fun avatarsAreComparedByContent() {
        assertEquals(Avatar(byteArrayOf(1, 2)), Avatar(byteArrayOf(1, 2)))
        assertEquals(Avatar(byteArrayOf(1, 2)).hashCode(), Avatar(byteArrayOf(1, 2)).hashCode())
        assertNotEquals(Avatar(byteArrayOf(1, 2)), Avatar(byteArrayOf(1, 3)))
    }

    @Test
    fun avatarContentCannotBeChangedFromOutside() {
        val source = byteArrayOf(1, 2)
        val avatar = Avatar(source)
        source[0] = 9
        avatar.toByteArray()[1] = 9

        assertEquals(Avatar(byteArrayOf(1, 2)), avatar)
    }
}
