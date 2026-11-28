package dev.thotaupiqueur.brewos.core.units

/**
 * Temperature, stored in degrees Celsius.
 *
 * Temperatures are not additive: only differences, in degrees Celsius (equal to kelvins), can be
 * computed or applied.
 */
@ConsistentCopyVisibility
data class Temperature private constructor(val celsius: Double) : Comparable<Temperature> {
    val fahrenheit: Double get() = celsius * 9 / 5 + 32

    /** Difference between two temperatures, in degrees Celsius. */
    operator fun minus(other: Temperature): Double = celsius - other.celsius

    fun addingDegrees(degrees: Double) = Temperature(celsius + degrees)

    override fun compareTo(other: Temperature): Int = celsius.compareTo(other.celsius)

    companion object {
        fun celsius(value: Double) = Temperature(value)
        fun fahrenheit(value: Double) = Temperature((value - 32) * 5 / 9)
    }
}
