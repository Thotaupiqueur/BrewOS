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
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Expected strings spell out the no-break space (U+00A0) and the grouping separator (U+202F). */
class QuantityFormatterTest {
    private val metric = QuantityFormatter()

    private fun formatter(preferences: UnitPreferences) = QuantityFormatter(preferences)

    @Test
    fun volume() {
        assertEquals("20,1\u00A0L", metric.volume(Volume.liters(20.1)))
        assertEquals("18\u00A0L", metric.volume(Volume.liters(18.0)))
        val us = formatter(UnitPreferences(volume = VolumeUnit.GALLONS_US))
        assertEquals("5,3\u00A0gal", us.volume(Volume.liters(20.0)))
        assertEquals("4,8\u00A0gal", us.volume(Volume.liters(18.0)))
    }

    @Test
    fun massSwitchesBetweenGramsAndKilograms() {
        assertEquals("432\u00A0g", metric.mass(Mass.grams(432.0)))
        assertEquals("10,8\u00A0g", metric.mass(Mass.grams(10.8)))
        assertEquals("3,69\u00A0kg", metric.mass(Mass.kilograms(3.69)))
        assertEquals("1\u00A0kg", metric.mass(Mass.kilograms(1.0)))
        assertEquals("0\u00A0g", metric.mass(Mass.ZERO))
        val pounds = formatter(UnitPreferences(mass = MassUnit.POUNDS))
        assertEquals("2,2\u00A0lb", pounds.mass(Mass.kilograms(1.0)))
    }

    @Test
    fun massUnitIsChosenAfterRounding() {
        assertEquals("999,9\u00A0g", metric.mass(Mass.grams(999.94)))
        assertEquals("1\u00A0kg", metric.mass(Mass.grams(999.96)))
    }

    @Test
    fun temperature() {
        assertEquals("66,5\u00A0°C", metric.temperature(Temperature.celsius(66.5)))
        val fahrenheit = formatter(UnitPreferences(temperature = TemperatureUnit.FAHRENHEIT))
        assertEquals("151,7\u00A0°F", fahrenheit.temperature(Temperature.celsius(66.5)))
    }

    @Test
    fun specificGravityKeepsADot() {
        assertEquals("1.055", metric.gravity(Gravity.specificGravity(1.055)))
        assertEquals("1.050", metric.gravity(Gravity.specificGravity(1.05)))
        val plato = formatter(UnitPreferences(gravity = GravityUnit.PLATO))
        assertEquals("12,0\u00A0°P", plato.gravity(Gravity.plato(12.0)))
    }

    @Test
    fun color() {
        assertEquals("8,6\u00A0EBC", metric.color(BeerColor.ebc(8.6)))
        val srm = formatter(UnitPreferences(color = ColorUnit.SRM))
        assertEquals("10\u00A0SRM", srm.color(BeerColor.srm(10.0)))
    }

    @Test
    fun pressureShowsReferenceWhenAsked() {
        val gauge = Pressure.bars(0.75, PressureReference.GAUGE)
        assertEquals("0,75\u00A0bar", metric.pressure(gauge))
        assertEquals("0,75\u00A0bar (manométrique)", metric.pressure(gauge, showsReference = true))
        assertEquals(
            "1,2\u00A0bar (absolue)",
            metric.pressure(Pressure.bars(1.2, PressureReference.ABSOLUTE), showsReference = true),
        )
        val psi = formatter(UnitPreferences(pressure = PressureUnit.PSI))
        assertEquals("10,9\u00A0PSI", psi.pressure(gauge))
    }

    @Test
    fun percentAndGrainPerLiterUseAComma() {
        assertEquals("67,2\u00A0%", metric.percent(67.2131))
        assertEquals("75,0\u00A0%", metric.percent(75.0))
        assertEquals("0,305\u00A0kg/L", metric.kilogramsPerLiter(0.305))
    }

    @Test
    fun tiesRoundAwayFromZeroOnTheDecimalValue() {
        assertEquals("2,68", metric.number(2.675, maxDecimals = 2))
        assertEquals("0,13", metric.number(0.125, maxDecimals = 2))
        assertEquals("-0,13", metric.number(-0.125, maxDecimals = 2))
        assertEquals("3", metric.number(2.5, maxDecimals = 0))
    }

    @Test
    fun trailingZerosAreRemovedDownToTheMinimum() {
        assertEquals("2", metric.number(2.0, maxDecimals = 3))
        assertEquals("2,0", metric.number(2.0, minDecimals = 1, maxDecimals = 3))
        assertEquals("100", metric.number(100.0, maxDecimals = 0))
    }

    @Test
    fun thereIsNoNegativeZero() {
        assertEquals("0", metric.number(-0.04, maxDecimals = 1))
        assertEquals("0,0", metric.number(-0.04, minDecimals = 1, maxDecimals = 1))
    }

    @Test
    fun thousandsAreGroupedWithANarrowNoBreakSpace() {
        assertEquals("1\u202F234,5\u00A0L", metric.volume(Volume.liters(1234.5)))
        assertEquals("-1\u202F234\u202F567", metric.number(-1_234_567.0, maxDecimals = 0))
    }

    @Test
    fun outputDoesNotDependOnTheDeviceLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("1\u202F234,5\u00A0L", metric.volume(Volume.liters(1234.5)))
            assertEquals("1.055", metric.gravity(Gravity.specificGravity(1.055)))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun nonFiniteValuesAreNeverDisplayed() {
        assertThrows(IllegalArgumentException::class.java) { metric.number(Double.NaN, maxDecimals = 1) }
        assertThrows(IllegalArgumentException::class.java) {
            metric.volume(Volume.liters(Double.POSITIVE_INFINITY))
        }
        assertThrows(IllegalArgumentException::class.java) { metric.mass(Mass.kilograms(Double.NaN)) }
        assertThrows(IllegalArgumentException::class.java) {
            metric.gravity(Gravity.specificGravity(Double.NaN))
        }
    }
}
