package dev.thotaupiqueur.brewos.ui.setup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.ui.brew.EquipmentFields
import dev.thotaupiqueur.brewos.ui.brew.PrimaryAction
import dev.thotaupiqueur.brewos.ui.brew.Problems
import dev.thotaupiqueur.brewos.ui.brew.ScrollingColumn
import dev.thotaupiqueur.brewos.ui.brew.SecondaryAction
import dev.thotaupiqueur.brewos.ui.components.NameField
import dev.thotaupiqueur.brewos.ui.components.PhotoSection
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.settings.UnitChoices
import dev.thotaupiqueur.brewos.ui.theme.Spacing

/** The steps between the welcome and the summary, which are counted in the progress. */
private val NUMBERED_STEPS = SetupStep.entries.filter { it.canBeSkipped }

private val SetupStep.title: Int
    get() = when (this) {
        SetupStep.WELCOME -> R.string.setup_welcome_title
        SetupStep.IDENTITY -> R.string.setup_identity_title
        SetupStep.UNITS -> R.string.setup_units_title
        SetupStep.WATER -> R.string.setup_water_title
        SetupStep.EQUIPMENT -> R.string.setup_equipment_title
        SetupStep.SUMMARY -> R.string.setup_summary_title
    }

/** One step of the first launch setup. The state is held by [viewModel]. */
@Composable
fun SetupScreen(viewModel: SetupViewModel, onSearchWater: () -> Unit) {
    val step = viewModel.step
    ScreenScaffold(
        title = stringResource(step.title),
        onBack = if (step == SetupStep.WELCOME) null else viewModel::back,
        errorMessage = when (viewModel.failure) {
            SetupFailure.BREWING_DATA -> stringResource(R.string.setup_brewing_failed)
            SetupFailure.PROFILE -> stringResource(R.string.setup_profile_failed)
            null -> null
        },
        onDismissError = viewModel::dismissFailure,
    ) {
        // Each step starts at its top.
        key(step) {
            ScrollingColumn {
                if (step in NUMBERED_STEPS) {
                    SupportingText(
                        stringResource(R.string.setup_progress, NUMBERED_STEPS.indexOf(step) + 1, NUMBERED_STEPS.size),
                    )
                }
                when (step) {
                    SetupStep.WELCOME -> Welcome()
                    SetupStep.IDENTITY -> Identity(viewModel)
                    SetupStep.UNITS -> {
                        SupportingText(stringResource(R.string.units_footer))
                        UnitChoices(viewModel.units, viewModel::onUnitsChange)
                    }
                    SetupStep.WATER -> Water(viewModel.water, onSearchWater, viewModel::removeWater)
                    SetupStep.EQUIPMENT -> {
                        SupportingText(stringResource(R.string.setup_equipment_text))
                        EquipmentFields(viewModel.equipment, viewModel::onEquipmentChange)
                        if (!viewModel.equipment.isBlank) Problems(viewModel.equipment.errors())
                    }
                    SetupStep.SUMMARY -> Summary(viewModel)
                }
                Actions(viewModel)
            }
        }
    }
}

@Composable
private fun Actions(viewModel: SetupViewModel) {
    val idle = !viewModel.isSaving
    when (viewModel.step) {
        SetupStep.WELCOME -> {
            PrimaryAction(stringResource(R.string.setup_start), enabled = idle, onClick = viewModel::next)
            SecondaryAction(stringResource(R.string.setup_skip_all), enabled = idle, onClick = viewModel::skipSetup)
        }
        SetupStep.SUMMARY ->
            PrimaryAction(stringResource(R.string.setup_finish), enabled = idle, onClick = viewModel::finish)
        else -> {
            PrimaryAction(
                stringResource(R.string.setup_continue),
                enabled = viewModel.canContinue,
                onClick = viewModel::next,
            )
            SecondaryAction(stringResource(R.string.setup_skip_step), onClick = viewModel::skipStep)
        }
    }
}

@Composable
private fun Welcome() {
    Text(
        text = stringResource(R.string.setup_welcome_heading),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
            .semantics { heading() },
    )
    SupportingText(stringResource(R.string.setup_welcome_text))
    SupportingText(stringResource(R.string.setup_local_only))
    SupportingText(stringResource(R.string.setup_editable_later))
}

@Composable
private fun Identity(viewModel: SetupViewModel) {
    PhotoSection(viewModel.picture, viewModel.name.ifBlank { UserProfile.DEFAULT_NAME })

    SectionHeader(stringResource(R.string.name_section))
    NameField(
        label = stringResource(R.string.name_label),
        value = viewModel.name,
        onValueChange = viewModel::onNameChange,
        error = viewModel.nameError?.let { stringResource(R.string.name_too_long, it.maxLength) },
    )
    SupportingText(stringResource(R.string.setup_name_default, UserProfile.DEFAULT_NAME))

    SectionHeader(stringResource(R.string.brewery_section))
    NameField(
        label = stringResource(R.string.brewery_label),
        value = viewModel.breweryName,
        onValueChange = viewModel::onBreweryNameChange,
        error = viewModel.breweryError?.let { stringResource(R.string.name_too_long, it.maxLength) },
        onDone = viewModel::next,
    )
}

@Composable
private fun Water(water: WaterProfile?, onSearch: () -> Unit, onRemove: () -> Unit) {
    SupportingText(stringResource(R.string.setup_water_text))
    if (water == null) {
        SecondaryAction(stringResource(R.string.setup_water_search), onClick = onSearch)
    } else {
        SectionHeader(water.name)
        val values = WaterIon.entries.mapNotNull { water.ions[it] } +
            listOfNotNull(water.alkalinityFrenchDegrees, water.totalHardnessFrenchDegrees, water.ph)
        SupportingText(stringResource(R.string.setup_water_values, values.size))
        SecondaryAction(stringResource(R.string.setup_water_replace), onClick = onSearch)
        SecondaryAction(stringResource(R.string.setup_water_remove), onClick = onRemove)
    }
}

@Composable
private fun Summary(viewModel: SetupViewModel) {
    val none = stringResource(R.string.setup_summary_none)
    // For the picture, the brewery and the water.
    val noneFeminine = stringResource(R.string.setup_summary_none_feminine)
    SummaryRow(
        stringResource(R.string.setup_summary_name),
        viewModel.name.trim().ifEmpty { UserProfile.DEFAULT_NAME },
    )
    SummaryRow(stringResource(R.string.setup_summary_brewery), viewModel.breweryName.trim().ifEmpty { noneFeminine })
    SummaryRow(
        stringResource(R.string.setup_summary_photo),
        if (viewModel.picture.avatar == null) noneFeminine else stringResource(R.string.setup_summary_photo_chosen),
    )
    SummaryRow(
        stringResource(R.string.setup_summary_units),
        stringResource(
            if (viewModel.units == UnitPreferences.METRIC) {
                R.string.setup_summary_metric
            } else {
                R.string.setup_summary_custom
            },
        ),
    )
    SummaryRow(stringResource(R.string.setup_summary_water), viewModel.water?.name ?: noneFeminine)
    SummaryRow(stringResource(R.string.setup_summary_equipment), viewModel.equipment.name.trim().ifEmpty { none })
    SupportingText(stringResource(R.string.setup_editable_later))
}

/** The value is under its label: a water name can be too long to share a line with it. */
@Composable
private fun SummaryRow(label: String, value: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
