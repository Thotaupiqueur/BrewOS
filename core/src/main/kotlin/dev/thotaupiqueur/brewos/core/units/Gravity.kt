package dev.thotaupiqueur.brewos.core.units

/** Gravity of a wort or beer, stored as specific gravity. */
@ConsistentCopyVisibility
data class Gravity private constructor(val specificGravity: Double) : Comparable<Gravity> {
    /** Gravity points: 1.055 is 55 points. */
    val points: Double get() = (specificGravity - 1) * 1000

    /**
     * Degrees Plato, ASBC polynomial approximation. It agrees with [plato] to about 0.01 degrees
     * between 5 and 20 degrees Plato.
     */
    val plato: Double
        get() {
            val sg = specificGravity
            return -616.868 + 1111.14 * sg - 630.272 * sg * sg + 135.997 * sg * sg * sg
        }

    override fun compareTo(other: Gravity): Int = specificGravity.compareTo(other.specificGravity)

    companion object {
        fun specificGravity(value: Double) = Gravity(value)
        fun points(value: Double) = Gravity(1 + value / 1000)

        /** ASBC approximation: SG = 1 + P / (258.6 - (P / 258.2) * 227.1). */
        fun plato(value: Double) = Gravity(1 + value / (258.6 - (value / 258.2) * 227.1))
    }
}
