package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitPreferencesTest {
    @Test
    fun defaultsAreMetric() {
        val preferences = UnitPreferences.METRIC
        assertEquals(VolumeUnit.LITERS, preferences.volume)
        assertEquals(MassUnit.METRIC, preferences.mass)
        assertEquals(TemperatureUnit.CELSIUS, preferences.temperature)
        assertEquals(GravityUnit.SPECIFIC_GRAVITY, preferences.gravity)
        assertEquals(ColorUnit.EBC, preferences.color)
        assertEquals(PressureUnit.BAR, preferences.pressure)
        assertEquals(UnitPreferences(), preferences)
    }
}
