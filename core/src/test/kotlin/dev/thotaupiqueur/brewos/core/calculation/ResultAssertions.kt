package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedRange
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue

val testSource = DataSource("Source de test", Reliability.USER_ENTERED)

fun sourced(value: Double) = SourcedValue(value, testSource)

fun unsourced(value: Double) = SourcedValue(value, null)

fun sourcedRange(min: Double?, max: Double?) = SourcedRange(ValueRange(min, max), testSource)

fun <T> CalculationResult<T>.computed(): CalculationResult.Computed<T> {
    assertTrue("expected a computed result, got $this", this is CalculationResult.Computed)
    return this as CalculationResult.Computed<T>
}

fun CalculationResult<*>.missingKeys(): List<String> {
    assertTrue("expected a non-calculable result, got $this", this is CalculationResult.NonCalculable)
    return (this as CalculationResult.NonCalculable).missing.map { it.key }
}

/** Runs [block], which must reject its input, and returns the invalid fields. */
fun invalidFields(block: () -> Unit): List<String> =
    assertThrows(InvalidInputException::class.java) { block() }.issues.flatMap { it.relatedFields }
