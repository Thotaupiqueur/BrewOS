package dev.thotaupiqueur.brewos.core.units

enum class VolumeUnit { LITERS, GALLONS_US }
enum class MassUnit { METRIC, POUNDS }
enum class TemperatureUnit { CELSIUS, FAHRENHEIT }
enum class GravityUnit { SPECIFIC_GRAVITY, PLATO }
enum class ColorUnit { EBC, SRM }
enum class PressureUnit { BAR, PSI }

/** Display units chosen by the user. Calculations always work on the stored units. */
data class UnitPreferences(
    val volume: VolumeUnit = VolumeUnit.LITERS,
    val mass: MassUnit = MassUnit.METRIC,
    val temperature: TemperatureUnit = TemperatureUnit.CELSIUS,
    val gravity: GravityUnit = GravityUnit.SPECIFIC_GRAVITY,
    val color: ColorUnit = ColorUnit.EBC,
    val pressure: PressureUnit = PressureUnit.BAR,
) {
    companion object {
        /** L, g/kg, degrees Celsius, SG, EBC, bar. */
        val METRIC = UnitPreferences()
    }
}
