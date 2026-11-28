package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.measurement.ReadingKind
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.MassUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GrainBillCalculatorTest {
    private val calculator = GrainBillCalculator()

    private fun line(id: String, kilograms: Double?) =
        GrainBillLine(id, id, kilograms?.let { Mass.kilograms(it) })

    /** Grain bill of the "Yuzu Haze" reference recipe, rice hulls excluded by the caller. */
    private val yuzuHaze = listOf(
        line("Pilsner", 3.69),
        line("Munich", 0.432),
        line("Blé", 0.768),
        line("Avoine", 0.6),
    )

    private fun computed(input: GrainBillInput): CalculationResult.Computed<GrainBillSummary> {
        val result = calculator.calculate(input)
        assertTrue("expected a computed result, got $result", result is CalculationResult.Computed)
        return result as CalculationResult.Computed
    }

    private fun missingKeys(input: GrainBillInput): List<String> {
        val result = calculator.calculate(input)
        assertTrue("expected a non-calculable result, got $result", result is CalculationResult.NonCalculable)
        return (result as CalculationResult.NonCalculable).missing.map { it.key }
    }

    private fun invalidFields(input: GrainBillInput): List<List<String>> {
        val error = assertThrows(InvalidInputException::class.java) { calculator.calculate(input) }
        assertTrue(error.issues.all { it.severity == ValidationSeverity.ERROR })
        return error.issues.map { it.relatedFields }
    }

    // Nominal cases

    @Test
    fun sharesAndTotal() {
        val summary = computed(GrainBillInput(listOf(line("a", 3.0), line("b", 1.0)))).value
        assertEquals(4.0, summary.totalMass.kilograms, 1e-12)
        assertEquals(75.0, summary.shares[0].percent, 1e-9)
        assertEquals(25.0, summary.shares[1].percent, 1e-9)
        assertEquals(listOf("a", "b"), summary.shares.map { it.id })
        assertNull(summary.kilogramsPerLiter)
    }

    @Test
    fun yuzuHazeReferenceValues() {
        // 3.690 + 0.432 + 0.768 + 0.600 = 5.490 kg; Pilsner = 3.690 / 5.490 = 67.213 %
        val summary = computed(GrainBillInput(yuzuHaze, Volume.liters(20.0))).value
        assertEquals(5.49, summary.totalMass.kilograms, 1e-12)
        assertEquals(67.2131, summary.shares[0].percent, 1e-3)
        assertEquals(100.0, summary.shares.sumOf { it.percent }, 1e-9)
        assertEquals(0.2745, summary.kilogramsPerLiter!!, 1e-9)
        assertEquals(0.305, computed(GrainBillInput(yuzuHaze, Volume.liters(18.0))).value.kilogramsPerLiter!!, 1e-9)
    }

    @Test
    fun aZeroLineIsKeptWhenTheTotalIsPositive() {
        val summary = computed(GrainBillInput(listOf(line("a", 2.0), line("b", 0.0)))).value
        assertEquals(0.0, summary.shares[1].percent, 0.0)
    }

    @Test
    fun explanationStepsAreFormattedInFrench() {
        val explanation = computed(GrainBillInput(yuzuHaze, Volume.liters(18.0))).explanation
        assertEquals(
            listOf(
                "Pilsner : 3,69 kg = 67,2 %",
                "Munich : 432 g = 7,9 %",
                "Blé : 768 g = 14,0 %",
                "Avoine : 600 g = 10,9 %",
                "Masse totale : 5,49 kg",
                "Pour 18 L : 0,305 kg/L",
            ),
            explanation.steps,
        )
    }

    @Test
    fun explanationDescribesTheCalculation() {
        val explanation = computed(GrainBillInput(listOf(line("a", 1.0)))).explanation
        assertEquals("Répartition des céréales", explanation.title)
        assertEquals("part d'une ligne (%) = masse de la ligne ÷ masse totale × 100", explanation.formula)
        assertEquals(listOf(ExplainedInput("a", "1 kg", kind = ReadingKind.THEORETICAL)), explanation.inputs)
        assertEquals(2, explanation.steps.size)
        assertFalse(explanation.assumptions.isEmpty())
        assertFalse(explanation.limitations.isEmpty())
        assertEquals("Répartition massique", calculator.methodName)
    }

    @Test
    fun finalVolumeIsListedAsAnInput() {
        val inputs = computed(GrainBillInput(listOf(line("a", 1.0)), Volume.liters(20.0))).explanation.inputs
        assertEquals(
            ExplainedInput("Volume final", "20 L", kind = ReadingKind.THEORETICAL),
            inputs.last(),
        )
    }

    @Test
    fun explanationFollowsTheUnitPreferences() {
        val pounds = GrainBillCalculator(QuantityFormatter(UnitPreferences(mass = MassUnit.POUNDS)))
        val result = pounds.calculate(GrainBillInput(listOf(line("a", 1.0))))
        assertEquals(
            "a : 2,2 lb = 100,0 %",
            (result as CalculationResult.Computed).explanation.steps.first(),
        )
    }

    // Incomplete cases

    @Test
    fun noLineIsNotCalculable() {
        assertEquals(listOf("grainBill.lines"), missingKeys(GrainBillInput(emptyList())))
    }

    @Test
    fun everyMissingMassIsListed() {
        val result = calculator.calculate(
            GrainBillInput(listOf(line("a", null), line("b", 1.0), line("c", null))),
        )
        assertEquals(
            listOf(
                MissingInput("grainBill.mass.a", "masse de « a »"),
                MissingInput("grainBill.mass.c", "masse de « c »"),
            ),
            (result as CalculationResult.NonCalculable).missing,
        )
    }

    @Test
    fun zeroTotalIsNotCalculable() {
        assertEquals(
            listOf("grainBill.totalMass"),
            missingKeys(GrainBillInput(listOf(line("a", 0.0), line("b", 0.0)))),
        )
    }

    @Test
    fun missingFinalVolumeDoesNotBlockTheShares() {
        assertNull(computed(GrainBillInput(yuzuHaze)).value.kilogramsPerLiter)
    }

    // Invalid cases

    @Test
    fun everyInvalidValueIsReported() {
        val input = GrainBillInput(
            listOf(line("a", -1.0), line("b", Double.NaN), line("c", Double.POSITIVE_INFINITY), line("d", 1.0)),
            Volume.liters(0.0),
        )
        assertEquals(
            listOf(listOf("a"), listOf("b"), listOf("c"), listOf("finalVolume")),
            invalidFields(input),
        )
    }

    @Test
    fun negativeOrNonFiniteVolumeIsInvalid() {
        for (liters in listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(
                listOf(listOf("finalVolume")),
                invalidFields(GrainBillInput(yuzuHaze, Volume.liters(liters))),
            )
        }
    }

    @Test
    fun invalidValuesTakePrecedenceOverMissingOnes() {
        assertEquals(
            listOf(listOf("b")),
            invalidFields(GrainBillInput(listOf(line("a", null), line("b", -1.0)))),
        )
    }

    @Test
    fun invalidMessagesAreInFrench() {
        val error = assertThrows(InvalidInputException::class.java) {
            calculator.calculate(GrainBillInput(listOf(line("a", -1.0))))
        }
        assertEquals("La masse de « a » doit être un nombre positif ou nul.", error.message)
    }
}
