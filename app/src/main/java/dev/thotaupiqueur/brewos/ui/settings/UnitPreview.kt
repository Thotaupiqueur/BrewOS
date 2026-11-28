package dev.thotaupiqueur.brewos.ui.settings

import androidx.annotation.StringRes
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Pressure
import dev.thotaupiqueur.brewos.core.units.PressureReference
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.Volume

data class UnitPreviewRow(@StringRes val label: Int, val value: String)

/**
 * Sample quantities converted to the chosen units, as in the iOS reference. They only illustrate the
 * conversions: they are not brewing data.
 */
fun unitPreviewRows(preferences: UnitPreferences): List<UnitPreviewRow> {
    val formatter = QuantityFormatter(preferences)
    return listOf(
        UnitPreviewRow(R.string.unit_volume, formatter.volume(Volume.liters(20.1))),
        UnitPreviewRow(R.string.preview_grain_mass, formatter.mass(Mass.kilograms(3.69))),
        UnitPreviewRow(R.string.preview_hop_mass, formatter.mass(Mass.grams(10.8))),
        UnitPreviewRow(R.string.unit_temperature, formatter.temperature(Temperature.celsius(66.5))),
        UnitPreviewRow(R.string.unit_gravity, formatter.gravity(Gravity.specificGravity(1.055))),
        UnitPreviewRow(R.string.unit_color, formatter.color(BeerColor.ebc(8.6))),
        UnitPreviewRow(
            R.string.unit_pressure,
            formatter.pressure(Pressure.bars(0.75, PressureReference.GAUGE), showsReference = true),
        ),
    )
}
