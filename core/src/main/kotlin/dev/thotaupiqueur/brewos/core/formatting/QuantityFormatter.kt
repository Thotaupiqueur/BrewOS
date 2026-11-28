package dev.thotaupiqueur.brewos.core.formatting

import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.core.units.ColorUnit
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.GravityUnit
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.MassUnit
import dev.thotaupiqueur.brewos.core.units.Pressure
import dev.thotaupiqueur.brewos.core.units.PressureReference
import dev.thotaupiqueur.brewos.core.units.PressureUnit
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Formats quantities in French, in the units chosen by the user.
 *
 * The French conventions are written here rather than taken from the platform locale data, which
 * differs between the JVM and Android versions: decimal comma, U+202F between groups of thousands
 * and U+00A0 before the unit. Specific gravity keeps a decimal point, as brewers write it.
 *
 * Rounding: half-up (ties away from zero), applied to the shortest decimal form of the value.
 * Non-finite values throw [IllegalArgumentException].
 */
class QuantityFormatter(val preferences: UnitPreferences = UnitPreferences.METRIC) {

    /** A number with at most [maxDecimals] decimals; trailing zeros are dropped down to [minDecimals]. */
    fun number(value: Double, minDecimals: Int = 0, maxDecimals: Int): String {
        require(minDecimals in 0..maxDecimals) { "Invalid decimal range: $minDecimals..$maxDecimals" }
        val plain = rounded(value, maxDecimals).toPlainString()
        val unsigned = plain.removePrefix("-")
        val sign = if (plain.length == unsigned.length) "" else "-"
        val integer = unsigned.substringBefore('.')
            .reversed()
            .chunked(3)
            .joinToString(GROUP_SEPARATOR)
            .reversed()
        val decimals = unsigned.substringAfter('.', "").trimEnd('0').padEnd(minDecimals, '0')
        return if (decimals.isEmpty()) sign + integer else "$sign$integer,$decimals"
    }

    /**
     * "a à b", or the single bound as "≥ a" or "≤ b": a bound is never shown as an actual value.
     * Throws [IllegalArgumentException] on an invalid range.
     */
    fun range(range: ValueRange, format: (Double) -> String): String {
        require(range.isValid) { "Invalid range: $range" }
        val low = range.min
        val high = range.max
        return when {
            low != null && high != null -> if (low == high) format(low) else "${format(low)} à ${format(high)}"
            low != null -> "≥ ${format(low)}"
            else -> "≤ ${format(checkNotNull(high))}"
        }
    }

    /** A range of plain numbers followed once by [unit]. */
    fun numberRange(range: ValueRange, unit: String, maxDecimals: Int = 2): String =
        withUnit(range(range) { number(it, maxDecimals = maxDecimals) }, unit)

    /** A single plain number followed by [unit]. */
    fun measure(value: Double, unit: String, maxDecimals: Int = 2): String =
        withUnit(number(value, maxDecimals = maxDecimals), unit)

    fun percent(value: Double): String = withUnit(number(value, 1, 1), "%")

    fun kilogramsPerLiter(value: Double): String = withUnit(number(value, 3, 3), "kg/L")

    fun volume(volume: Volume, maxDecimals: Int = 1): String = when (preferences.volume) {
        VolumeUnit.LITERS -> withUnit(number(volume.liters, maxDecimals = maxDecimals), "L")
        VolumeUnit.GALLONS_US -> withUnit(number(volume.gallonsUs, maxDecimals = maxDecimals), "gal")
    }

    /** In metric, grams below 1 kg and kilograms from there on, decided on the rounded value. */
    fun mass(mass: Mass): String = when (preferences.mass) {
        MassUnit.METRIC ->
            if (abs(rounded(mass.grams, GRAM_DECIMALS).toDouble()) < 1000) {
                withUnit(number(mass.grams, maxDecimals = GRAM_DECIMALS), "g")
            } else {
                withUnit(number(mass.kilograms, maxDecimals = 3), "kg")
            }
        MassUnit.POUNDS -> withUnit(number(mass.pounds, maxDecimals = 2), "lb")
    }

    fun temperature(temperature: Temperature, maxDecimals: Int = 1): String =
        when (preferences.temperature) {
            TemperatureUnit.CELSIUS -> withUnit(number(temperature.celsius, maxDecimals = maxDecimals), "°C")
            TemperatureUnit.FAHRENHEIT ->
                withUnit(number(temperature.fahrenheit, maxDecimals = maxDecimals), "°F")
        }

    fun gravity(gravity: Gravity): String = when (preferences.gravity) {
        GravityUnit.SPECIFIC_GRAVITY -> rounded(gravity.specificGravity, 3).toPlainString()
        GravityUnit.PLATO -> withUnit(number(gravity.plato, 1, 1), "°P")
    }

    fun color(color: BeerColor): String = when (preferences.color) {
        ColorUnit.EBC -> withUnit(number(color.ebc, maxDecimals = 1), "EBC")
        ColorUnit.SRM -> withUnit(number(color.srm, maxDecimals = 1), "SRM")
    }

    /** The pressure in its own reference; [showsReference] names that reference. */
    fun pressure(pressure: Pressure, showsReference: Boolean = false): String {
        val text = when (preferences.pressure) {
            PressureUnit.BAR -> withUnit(number(pressure.bars, maxDecimals = 2), "bar")
            PressureUnit.PSI -> withUnit(number(pressure.psi, maxDecimals = 1), "PSI")
        }
        if (!showsReference) return text
        return when (pressure.reference) {
            PressureReference.GAUGE -> "$text (manométrique)"
            PressureReference.ABSOLUTE -> "$text (absolue)"
        }
    }

    private fun rounded(value: Double, decimals: Int): BigDecimal {
        require(value.isFinite()) { "Cannot format a non-finite value: $value" }
        return BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP)
    }

    private fun withUnit(number: String, unit: String): String = number + UNIT_SEPARATOR + unit

    companion object {
        /** No-break space between a number and its unit. */
        const val UNIT_SEPARATOR = "\u00A0"

        /** Narrow no-break space between groups of thousands. */
        const val GROUP_SEPARATOR = "\u202F"

        private const val GRAM_DECIMALS = 1
    }
}
