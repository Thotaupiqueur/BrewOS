package dev.thotaupiqueur.brewos.core.units

/** Reference of a pressure: relative to the atmosphere (gauge) or absolute. */
enum class PressureReference { GAUGE, ABSOLUTE }

/**
 * Pressure, always carried with its reference. [bars] is expressed in [reference].
 *
 * Regulator gauges read a gauge pressure while CO2 solubility formulas may expect an absolute one.
 * Equality compares the value and the reference; ordering compares absolute pressures, so two
 * physically identical pressures with different references compare as 0 without being equal.
 */
@ConsistentCopyVisibility
data class Pressure private constructor(val bars: Double, val reference: PressureReference) :
    Comparable<Pressure> {
    val psi: Double get() = bars / BARS_PER_PSI

    val absoluteBars: Double
        get() = if (reference == PressureReference.ABSOLUTE) bars else bars + STANDARD_ATMOSPHERE_BARS

    val gaugeBars: Double
        get() = if (reference == PressureReference.GAUGE) bars else bars - STANDARD_ATMOSPHERE_BARS

    fun convertedTo(target: PressureReference): Pressure = when (target) {
        PressureReference.GAUGE -> Pressure(gaugeBars, target)
        PressureReference.ABSOLUTE -> Pressure(absoluteBars, target)
    }

    override fun compareTo(other: Pressure): Int = absoluteBars.compareTo(other.absoluteBars)

    companion object {
        /**
         * Standard atmosphere, 101 325 Pa. The actual ambient pressure varies with altitude and
         * weather, so gauge/absolute conversion is an approximation.
         */
        const val STANDARD_ATMOSPHERE_BARS = 1.01325

        /** 1 psi = 6 894.757293168 Pa, rounded here as in the iOS reference. */
        const val BARS_PER_PSI = 0.06894757293168

        fun bars(value: Double, reference: PressureReference) = Pressure(value, reference)
        fun psi(value: Double, reference: PressureReference) = Pressure(value * BARS_PER_PSI, reference)
    }
}
