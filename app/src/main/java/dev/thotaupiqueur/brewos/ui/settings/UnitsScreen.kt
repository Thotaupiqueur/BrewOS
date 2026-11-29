package dev.thotaupiqueur.brewos.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.units.ColorUnit
import dev.thotaupiqueur.brewos.core.units.GravityUnit
import dev.thotaupiqueur.brewos.core.units.MassUnit
import dev.thotaupiqueur.brewos.core.units.PressureUnit
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.units.VolumeUnit
import dev.thotaupiqueur.brewos.ui.components.MeasureRow
import dev.thotaupiqueur.brewos.ui.components.RadioGroup
import dev.thotaupiqueur.brewos.ui.components.SecondaryButton
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SettingsScaffold
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.theme.Spacing

/**
 * [onUnitsChange] receives a change to apply to the latest stored units, rather than new units: two
 * quick choices cannot then overwrite each other.
 */
@Composable
fun UnitsScreen(
    units: UnitPreferences,
    onUnitsChange: ((UnitPreferences) -> UnitPreferences) -> Unit,
    saveFailed: Boolean,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.units_title),
        saveFailed = saveFailed,
        onDismissError = onDismissError,
        onBack = onBack,
    ) {
        SupportingText(stringResource(R.string.units_footer))

        UnitChoices(units, onUnitsChange)

        HorizontalDivider(Modifier.padding(top = Spacing.s))
        SectionHeader(stringResource(R.string.preview_section))
        remember(units) { unitPreviewRows(units) }.forEach { row ->
            MeasureRow(stringResource(row.label), row.value)
        }
        SupportingText(stringResource(R.string.preview_footer))

        SecondaryButton(
            onClick = { onUnitsChange { UnitPreferences.METRIC } },
            enabled = units != UnitPreferences.METRIC,
            modifier = Modifier.padding(horizontal = Spacing.l),
        ) {
            Text(stringResource(R.string.reset_metric))
        }
    }
}

/** One group of choices per quantity. [onUnitsChange] receives a change, as in [UnitsScreen]. */
@Composable
internal fun UnitChoices(
    units: UnitPreferences,
    onUnitsChange: ((UnitPreferences) -> UnitPreferences) -> Unit,
) {
    UnitGroup(
        title = R.string.unit_volume,
        options = listOf(VolumeUnit.LITERS to R.string.liters, VolumeUnit.GALLONS_US to R.string.gallons_us),
        selected = units.volume,
    ) { choice -> onUnitsChange { it.copy(volume = choice) } }
    UnitGroup(
        title = R.string.unit_mass,
        options = listOf(MassUnit.METRIC to R.string.grams_kilograms, MassUnit.POUNDS to R.string.pounds),
        selected = units.mass,
    ) { choice -> onUnitsChange { it.copy(mass = choice) } }
    UnitGroup(
        title = R.string.unit_temperature,
        options = listOf(
            TemperatureUnit.CELSIUS to R.string.celsius,
            TemperatureUnit.FAHRENHEIT to R.string.fahrenheit,
        ),
        selected = units.temperature,
    ) { choice -> onUnitsChange { it.copy(temperature = choice) } }
    UnitGroup(
        title = R.string.unit_gravity,
        options = listOf(
            GravityUnit.SPECIFIC_GRAVITY to R.string.specific_gravity,
            GravityUnit.PLATO to R.string.plato,
        ),
        selected = units.gravity,
    ) { choice -> onUnitsChange { it.copy(gravity = choice) } }
    UnitGroup(
        title = R.string.unit_color,
        options = listOf(ColorUnit.EBC to R.string.ebc, ColorUnit.SRM to R.string.srm),
        selected = units.color,
    ) { choice -> onUnitsChange { it.copy(color = choice) } }
    UnitGroup(
        title = R.string.unit_pressure,
        options = listOf(PressureUnit.BAR to R.string.bar, PressureUnit.PSI to R.string.psi),
        selected = units.pressure,
    ) { choice -> onUnitsChange { it.copy(pressure = choice) } }
}

@Composable
private fun <T> UnitGroup(
    @StringRes title: Int,
    options: List<Pair<T, Int>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    SectionHeader(stringResource(title))
    RadioGroup(options.map { (option, label) -> option to stringResource(label) }, selected, onSelect)
}
