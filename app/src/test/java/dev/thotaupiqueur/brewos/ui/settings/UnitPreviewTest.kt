package dev.thotaupiqueur.brewos.ui.settings

import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class UnitPreviewTest {
    private fun value(preferences: UnitPreferences, label: Int) =
        unitPreviewRows(preferences).single { it.label == label }.value

    @Test
    fun previewUsesTheMetricUnits() {
        assertEquals("66,5 °C", value(UnitPreferences.METRIC, R.string.unit_temperature))
        assertEquals("1.055", value(UnitPreferences.METRIC, R.string.unit_gravity))
        assertEquals("3,69 kg", value(UnitPreferences.METRIC, R.string.preview_grain_mass))
        assertEquals("0,75 bar (manométrique)", value(UnitPreferences.METRIC, R.string.unit_pressure))
    }

    /** Reference vector of the iOS formatter: 66.5 degrees Celsius is 151.7 degrees Fahrenheit. */
    @Test
    fun previewFollowsTheChosenUnits() {
        val preferences = UnitPreferences(volume = VolumeUnit.GALLONS_US, temperature = TemperatureUnit.FAHRENHEIT)

        assertEquals("151,7 °F", value(preferences, R.string.unit_temperature))
        assertEquals("5,3 gal", value(preferences, R.string.unit_volume))
    }
}
