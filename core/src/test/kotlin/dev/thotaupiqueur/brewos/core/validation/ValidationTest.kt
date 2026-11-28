package dev.thotaupiqueur.brewos.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {
    private val issue = ValidationIssue(
        code = "water.volume.exceedsCapacity",
        severity = ValidationSeverity.ERROR,
        message = "Volume trop grand",
        relatedFields = listOf("volume", "capacity"),
    )

    @Test
    fun identityCombinesCodeAndFields() {
        assertEquals("water.volume.exceedsCapacity|volume,capacity", issue.id)
    }

    @Test
    fun severitiesAreOrdered() {
        assertTrue(ValidationSeverity.INFO < ValidationSeverity.WARNING)
        assertTrue(ValidationSeverity.WARNING < ValidationSeverity.ERROR)
    }

    @Test
    fun invalidInputCarriesEveryIssue() {
        val other = issue.copy(code = "other", message = "Autre problème", relatedFields = emptyList())
        val error = InvalidInputException(listOf(issue, other))
        assertEquals(listOf(issue, other), error.issues)
        assertEquals("Volume trop grand ; Autre problème", error.message)
    }

    @Test
    fun invalidInputRequiresAtLeastOneIssue() {
        assertThrows(IllegalArgumentException::class.java) { InvalidInputException(emptyList()) }
    }

    @Test
    fun validatorReturnsIssues() {
        val validator = Validator<Int> { if (it < 0) listOf(issue) else emptyList() }
        assertEquals(listOf(issue), validator.validate(-1))
        assertTrue(validator.validate(1).isEmpty())
    }
}
