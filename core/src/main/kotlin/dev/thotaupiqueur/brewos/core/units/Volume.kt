package dev.thotaupiqueur.brewos.core.units

/** Volume, stored in litres. */
@ConsistentCopyVisibility
data class Volume private constructor(val liters: Double) : Comparable<Volume> {
    val milliliters: Double get() = liters * 1000
    val gallonsUs: Double get() = liters / LITERS_PER_US_GALLON

    operator fun plus(other: Volume) = Volume(liters + other.liters)
    operator fun minus(other: Volume) = Volume(liters - other.liters)
    operator fun times(factor: Double) = Volume(liters * factor)
    operator fun div(divisor: Double) = Volume(liters / divisor)

    /** Dimensionless ratio of two volumes. */
    operator fun div(other: Volume): Double = liters / other.liters

    override fun compareTo(other: Volume): Int = liters.compareTo(other.liters)

    companion object {
        /** Exact definition of the US gallon: 231 cubic inches. */
        const val LITERS_PER_US_GALLON = 3.785411784

        val ZERO = Volume(0.0)

        fun liters(value: Double) = Volume(value)
        fun milliliters(value: Double) = Volume(value / 1000)
        fun gallonsUs(value: Double) = Volume(value * LITERS_PER_US_GALLON)
    }
}
