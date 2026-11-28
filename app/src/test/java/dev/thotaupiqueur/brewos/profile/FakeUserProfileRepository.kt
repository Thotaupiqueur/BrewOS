package dev.thotaupiqueur.brewos.profile

import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.profile.UserProfileRepository
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.delay

class FakeUserProfileRepository : UserProfileRepository {
    var stored: UserProfile? = null
    var failOnLoad = false
    var failOnSave = false
    var saveDelayMillis = 0L
    var saveCount = 0
        private set

    override suspend fun loadOrCreate(): UserProfile {
        if (failOnLoad) throw IOException("simulated failure")
        return stored ?: UserProfile.default(Instant.ofEpochMilli(1_800_000_000_000)).also { stored = it }
    }

    override suspend fun save(profile: UserProfile) {
        delay(saveDelayMillis)
        if (failOnSave) throw IOException("simulated failure")
        saveCount++
        stored = profile
    }
}
