package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.validation.InvalidInputException

/** A stateless calculation, testable on its own. */
interface Calculator<in I, out O> {
    /** French name of the method, shown to the user. */
    val methodName: String

    /**
     * Returns the explained value, or every missing input.
     *
     * @throws InvalidInputException when a supplied value is invalid. This takes precedence over
     * missing inputs.
     */
    fun calculate(input: I): CalculationResult<O>
}
