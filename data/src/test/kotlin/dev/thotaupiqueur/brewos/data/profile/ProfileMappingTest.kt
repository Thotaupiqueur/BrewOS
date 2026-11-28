package dev.thotaupiqueur.brewos.data.profile

import dev.thotaupiqueur.brewos.core.units.ColorUnit
import dev.thotaupiqueur.brewos.core.units.GravityUnit
import dev.thotaupiqueur.brewos.core.units.MassUnit
import dev.thotaupiqueur.brewos.core.units.PressureUnit
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ProfileMappingTest {
    private val custom = UserProfile(
        displayName = "Thomas",
        createdAt = Instant.ofEpochMilli(1_800_000_000_123),
        avatar = Avatar(byteArrayOf(1, 2, 3)),
        units = UnitPreferences(
            volume = VolumeUnit.GALLONS_US,
            mass = MassUnit.POUNDS,
            temperature = TemperatureUnit.FAHRENHEIT,
            gravity = GravityUnit.PLATO,
            color = ColorUnit.SRM,
            pressure = PressureUnit.PSI,
        ),
        appearance = AppearancePreference.DARK,
        breweryName = "Brasserie du Port",
        setupPending = true,
    )

    @Test
    fun everyFieldSurvivesARoundTrip() {
        assertEquals(custom, custom.toEntity().toDomain())
    }

    @Test
    fun aMissingAvatarStaysMissing() {
        assertNull(custom.copy(avatar = null).toEntity().toDomain().avatar)
    }

    @Test
    fun theProfileAlwaysUsesTheSameRow() {
        assertEquals(UserProfileEntity.SINGLE_ROW_ID, custom.toEntity().id)
    }

    /** These strings are in users' databases: renaming an enum entry requires a migration. */
    @Test
    fun storedValuesAreStable() {
        val entity = custom.toEntity()

        assertEquals(
            listOf("GALLONS_US", "POUNDS", "FAHRENHEIT", "PLATO", "SRM", "PSI", "DARK"),
            with(entity) {
                listOf(volumeUnit, massUnit, temperatureUnit, gravityUnit, colorUnit, pressureUnit, appearance)
            },
        )
        assertEquals(listOf("LITERS", "GALLONS_US"), VolumeUnit.entries.map { it.name })
        assertEquals(listOf("METRIC", "POUNDS"), MassUnit.entries.map { it.name })
        assertEquals(listOf("CELSIUS", "FAHRENHEIT"), TemperatureUnit.entries.map { it.name })
        assertEquals(listOf("SPECIFIC_GRAVITY", "PLATO"), GravityUnit.entries.map { it.name })
        assertEquals(listOf("EBC", "SRM"), ColorUnit.entries.map { it.name })
        assertEquals(listOf("BAR", "PSI"), PressureUnit.entries.map { it.name })
        assertEquals(listOf("SYSTEM", "LIGHT", "DARK"), AppearancePreference.entries.map { it.name })
    }

    @Test
    fun anUnknownStoredValueFailsInsteadOfFallingBackToADefault() {
        val entity = custom.toEntity()
        val unknown = UserProfileEntity(
            id = entity.id,
            displayName = entity.displayName,
            createdAtEpochMillis = entity.createdAtEpochMillis,
            avatarJpeg = entity.avatarJpeg,
            volumeUnit = "HOGSHEAD",
            massUnit = entity.massUnit,
            temperatureUnit = entity.temperatureUnit,
            gravityUnit = entity.gravityUnit,
            colorUnit = entity.colorUnit,
            pressureUnit = entity.pressureUnit,
            appearance = entity.appearance,
            breweryName = entity.breweryName,
            setupPending = entity.setupPending,
        )

        assertThrows(IllegalArgumentException::class.java) { unknown.toDomain() }
    }
}
