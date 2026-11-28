package dev.thotaupiqueur.brewos.domain.profile

/** Storage of the local profile. Failures are thrown: a stored profile is never silently replaced. */
interface UserProfileRepository {
    /** Returns the stored profile, creating and storing the default one on first launch. */
    suspend fun loadOrCreate(): UserProfile

    suspend fun save(profile: UserProfile)
}
