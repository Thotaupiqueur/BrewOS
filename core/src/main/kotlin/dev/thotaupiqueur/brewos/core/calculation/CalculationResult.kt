package dev.thotaupiqueur.brewos.core.calculation

/** A required value that was not supplied. */
data class MissingInput(
    /** Stable key for tests and for locating the field to fill in. */
    val key: String,
    /** French label shown to the user. */
    val label: String,
)

/** Result of a calculation: never a bare value. */
sealed interface CalculationResult<out T> {
    data class Computed<T>(val value: T, val explanation: Explanation) : CalculationResult<T>

    /** The calculation cannot be done. [missing] lists every missing input, not only the first. */
    data class NonCalculable(val missing: List<MissingInput>) : CalculationResult<Nothing> {
        init {
            require(missing.isNotEmpty()) { "A non-calculable result must name what is missing." }
        }
    }
}
