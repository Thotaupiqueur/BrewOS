package dev.thotaupiqueur.brewos.data.profile

import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.profile.UserProfileRepository
import java.time.Instant

internal class RoomUserProfileRepository(
    private val dao: UserProfileDao,
    private val now: () -> Instant = Instant::now,
) : UserProfileRepository {

    override suspend fun loadOrCreate(): UserProfile {
        dao.find()?.let { return it.toDomain() }
        dao.insertIfAbsent(UserProfile.default(now()).toEntity())
        // Read back, so that the returned profile is exactly the stored one.
        return checkNotNull(dao.find()) { "The profile could not be created." }.toDomain()
    }

    override suspend fun save(profile: UserProfile) {
        dao.upsert(profile.toEntity())
    }
}
