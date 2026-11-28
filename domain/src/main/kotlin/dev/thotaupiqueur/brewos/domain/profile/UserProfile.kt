package dev.thotaupiqueur.brewos.domain.profile

import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import java.time.Instant

/** Appearance chosen by the user. */
enum class AppearancePreference { SYSTEM, LIGHT, DARK }

/** Encoded profile picture (JPEG). Immutable, and compared by content. */
class Avatar(bytes: ByteArray) {
    private val content = bytes.copyOf()

    init {
        require(content.isNotEmpty()) { "An avatar cannot be empty." }
    }

    fun toByteArray(): ByteArray = content.copyOf()

    override fun equals(other: Any?): Boolean = other is Avatar && content.contentEquals(other.content)

    override fun hashCode(): Int = content.contentHashCode()
}

/** The single local profile. There is no remote account. */
data class UserProfile(
    val displayName: String,
    val createdAt: Instant,
    val avatar: Avatar? = null,
    val units: UnitPreferences = UnitPreferences.METRIC,
    val appearance: AppearancePreference = AppearancePreference.SYSTEM,
    /** Optional: an empty text means that no brewery name was given. */
    val breweryName: String = "",
    /** True from the creation of the profile until the first launch setup is finished or skipped. */
    val setupPending: Boolean = false,
) {
    companion object {
        const val DEFAULT_NAME = "Brasseur"

        fun default(createdAt: Instant) = UserProfile(DEFAULT_NAME, createdAt, setupPending = true)
    }
}
