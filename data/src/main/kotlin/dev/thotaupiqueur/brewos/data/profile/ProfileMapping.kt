package dev.thotaupiqueur.brewos.data.profile

import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import java.time.Instant

/** The creation date is stored to the millisecond. */
internal fun UserProfile.toEntity() = UserProfileEntity(
    id = UserProfileEntity.SINGLE_ROW_ID,
    displayName = displayName,
    createdAtEpochMillis = createdAt.toEpochMilli(),
    avatarJpeg = avatar?.toByteArray(),
    volumeUnit = units.volume.name,
    massUnit = units.mass.name,
    temperatureUnit = units.temperature.name,
    gravityUnit = units.gravity.name,
    colorUnit = units.color.name,
    pressureUnit = units.pressure.name,
    appearance = appearance.name,
    breweryName = breweryName,
    setupPending = setupPending,
)

/** Throws [IllegalArgumentException] on an unknown stored value. */
internal fun UserProfileEntity.toDomain() = UserProfile(
    displayName = displayName,
    createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
    avatar = avatarJpeg?.let(::Avatar),
    units = UnitPreferences(
        volume = enumValueOf(volumeUnit),
        mass = enumValueOf(massUnit),
        temperature = enumValueOf(temperatureUnit),
        gravity = enumValueOf(gravityUnit),
        color = enumValueOf(colorUnit),
        pressure = enumValueOf(pressureUnit),
    ),
    appearance = enumValueOf(appearance),
    breweryName = breweryName,
    setupPending = setupPending,
)
