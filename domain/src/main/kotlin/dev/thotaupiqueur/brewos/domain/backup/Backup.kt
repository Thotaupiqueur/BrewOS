package dev.thotaupiqueur.brewos.domain.backup

import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.time.Instant

/**
 * Everything the user created or chose. The catalogue is not included: it ships with the app or is
 * downloaded again.
 */
data class BackupData(
    val createdAt: Instant,
    val profile: UserProfile?,
    val recipes: List<Recipe>,
    val brewing: BrewingData,
    /** Built-in recipes already inserted, so that a deleted one does not come back after a restore. */
    val appliedSeeds: List<String>,
)

/** A backup that cannot be read. The message is in French and shown to the user. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

interface BackupRepository {
    /** The whole backup as text. */
    suspend fun export(now: Instant): String

    /**
     * Reads and checks a backup without changing anything.
     *
     * @throws BackupException when it cannot be read.
     */
    fun read(text: String): BackupData

    /** Replaces **all** stored data by [data], in one transaction. */
    suspend fun restore(data: BackupData)
}
