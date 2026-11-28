package dev.thotaupiqueur.brewos.domain.profile

sealed interface ProfileNameResult {
    /** [name] is the cleaned name, ready to be stored. */
    data class Valid(val name: String) : ProfileNameResult

    data object Empty : ProfileNameResult

    data class TooLong(val maxLength: Int) : ProfileNameResult
}

/** Rules for the displayed name of the local profile and for the optional brewery name. */
object ProfileNameValidator {
    /** Counted in Unicode code points. */
    const val MAX_LENGTH = 40
    const val MAX_BREWERY_LENGTH = 60

    fun validate(raw: String): ProfileNameResult {
        val cleaned = raw.trim()
        return if (cleaned.isEmpty()) ProfileNameResult.Empty else limited(cleaned, MAX_LENGTH)
    }

    /** The brewery name may stay empty: the result is never [ProfileNameResult.Empty]. */
    fun validateBrewery(raw: String): ProfileNameResult = limited(raw.trim(), MAX_BREWERY_LENGTH)

    private fun limited(cleaned: String, maxLength: Int): ProfileNameResult =
        if (cleaned.codePointCount(0, cleaned.length) > maxLength) {
            ProfileNameResult.TooLong(maxLength)
        } else {
            ProfileNameResult.Valid(cleaned)
        }
}
