package dev.thotaupiqueur.brewos.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileNameValidatorTest {
    @Test
    fun trimsSurroundingWhitespaceIncludingNoBreakSpaces() {
        assertEquals(ProfileNameResult.Valid("Thomas"), ProfileNameValidator.validate("  Thomas \n"))
        assertEquals(ProfileNameResult.Valid("Thomas"), ProfileNameValidator.validate(" Thomas "))
    }

    @Test
    fun rejectsEmptyAndBlankNames() {
        assertEquals(ProfileNameResult.Empty, ProfileNameValidator.validate(""))
        assertEquals(ProfileNameResult.Empty, ProfileNameValidator.validate("   "))
    }

    @Test
    fun acceptsTheMaximumLengthAndRejectsOneMore() {
        val limit = "a".repeat(40)
        assertEquals(ProfileNameResult.Valid(limit), ProfileNameValidator.validate(limit))
        assertEquals(ProfileNameResult.TooLong(40), ProfileNameValidator.validate(limit + "a"))
    }

    @Test
    fun countsCodePointsSoThatASupplementaryCharacterCountsOnce() {
        val beer = "🍺"
        assertEquals(ProfileNameResult.Valid(beer.repeat(40)), ProfileNameValidator.validate(beer.repeat(40)))
        assertEquals(ProfileNameResult.TooLong(40), ProfileNameValidator.validate(beer.repeat(41)))
    }

    @Test
    fun theBreweryNameIsOptionalAndTrimmed() {
        assertEquals(ProfileNameResult.Valid(""), ProfileNameValidator.validateBrewery("   "))
        assertEquals(
            ProfileNameResult.Valid("Brasserie du Port"),
            ProfileNameValidator.validateBrewery("  Brasserie du Port "),
        )
    }

    @Test
    fun theBreweryNameIsLimitedInCodePoints() {
        val max = ProfileNameValidator.MAX_BREWERY_LENGTH
        val beer = String(Character.toChars(0x1F37A))

        assertEquals(60, max)
        assertEquals(ProfileNameResult.Valid(beer.repeat(max)), ProfileNameValidator.validateBrewery(beer.repeat(max)))
        assertEquals(ProfileNameResult.TooLong(max), ProfileNameValidator.validateBrewery("a".repeat(max + 1)))
    }
}
