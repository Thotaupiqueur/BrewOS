package dev.thotaupiqueur.brewos.core.units

/** Mass, stored in kilograms. */
@ConsistentCopyVisibility
data class Mass private constructor(val kilograms: Double) : Comparable<Mass> {
    val grams: Double get() = kilograms * 1000
    val pounds: Double get() = kilograms / KILOGRAMS_PER_POUND
    val ounces: Double get() = kilograms * 1000 / GRAMS_PER_OUNCE

    operator fun plus(other: Mass) = Mass(kilograms + other.kilograms)
    operator fun minus(other: Mass) = Mass(kilograms - other.kilograms)
    operator fun times(factor: Double) = Mass(kilograms * factor)
    operator fun div(divisor: Double) = Mass(kilograms / divisor)

    /** Dimensionless ratio of two masses. */
    operator fun div(other: Mass): Double = kilograms / other.kilograms

    override fun compareTo(other: Mass): Int = kilograms.compareTo(other.kilograms)

    companion object {
        /** Exact definition of the avoirdupois pound. */
        const val KILOGRAMS_PER_POUND = 0.45359237

        /** Exact: one sixteenth of a pound. */
        const val GRAMS_PER_OUNCE = 28.349523125

        val ZERO = Mass(0.0)

        fun kilograms(value: Double) = Mass(value)
        fun grams(value: Double) = Mass(value / 1000)
        fun pounds(value: Double) = Mass(value * KILOGRAMS_PER_POUND)
        fun ounces(value: Double) = Mass(value * GRAMS_PER_OUNCE / 1000)
    }
}
