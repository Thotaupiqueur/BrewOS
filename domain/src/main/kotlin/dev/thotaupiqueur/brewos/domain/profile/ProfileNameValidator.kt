package dev.thotaupiqueur.brewos.domain.profile

sealed interface ProfileNameResult {
    /** [name] is the cleaned name, ready to be stored. */
    data class Valid(val name: String) : ProfileNameResult

    data object Empty : ProfileNameResult

    data class TooLong(val maxLength: Int) : ProfileNameResult
}

/** Rule for the displayed name of the local profile. */
object ProfileNameValidator {
    /** Counted in Unicode code points. */
    const val MAX_LENGTH = 40

    fun validate(raw: String): ProfileNameResult {
        val cleaned = raw.trim()
        return when {
            cleaned.isEmpty() -> ProfileNameResult.Empty
            cleaned.codePointCount(0, cleaned.length) > MAX_LENGTH -> ProfileNameResult.TooLong(MAX_LENGTH)
            else -> ProfileNameResult.Valid(cleaned)
        }
    }
}
