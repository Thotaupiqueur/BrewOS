package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.measurement.ReadingKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class CalculationResultTest {
    @Test
    fun computedResultCarriesValueAndExplanation() {
        val explanation = Explanation(
            title = "Exemple",
            formula = "a + b",
            inputs = listOf(ExplainedInput("a", "1", unit = "L", kind = ReadingKind.MEASURED)),
            steps = listOf("a + b = 3"),
            assumptions = listOf("Hypothèse"),
            limitations = listOf("Limite"),
        )
        val result: CalculationResult<Double> = CalculationResult.Computed(3.0, explanation)
        when (result) {
            is CalculationResult.Computed -> {
                assertEquals(3.0, result.value, 0.0)
                assertEquals(explanation, result.explanation)
            }
            is CalculationResult.NonCalculable -> throw AssertionError("expected a computed result")
        }
    }

    @Test
    fun explanationListsDefaultToEmpty() {
        val explanation = Explanation("Titre", "a")
        assertEquals(emptyList<ExplainedInput>(), explanation.inputs)
        assertNull(ExplainedInput("a", "1").kind)
    }

    @Test
    fun nonCalculableListsEveryMissingInputInOrder() {
        val missing = listOf(MissingInput("volume", "volume final"), MissingInput("extract", "extrait du malt"))
        val result: CalculationResult<Double> = CalculationResult.NonCalculable(missing)
        assertEquals(missing, (result as CalculationResult.NonCalculable).missing)
    }

    @Test
    fun nonCalculableWithoutMissingInputIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { CalculationResult.NonCalculable(emptyList()) }
    }
}
