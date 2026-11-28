package dev.thotaupiqueur.brewos.ui.settings

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameResult
import dev.thotaupiqueur.brewos.ui.components.NameField
import dev.thotaupiqueur.brewos.ui.components.PhotoSection
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SettingsScaffold
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun ProfileEditScreen(
    viewModel: ProfileEditViewModel,
    saveFailed: Boolean,
    onDismissError: () -> Unit,
    onClose: () -> Unit,
) {
    LaunchedEffect(viewModel.isSaved) {
        if (viewModel.isSaved) onClose()
    }

    SettingsScaffold(
        title = stringResource(R.string.profile_title),
        saveFailed = saveFailed,
        onDismissError = onDismissError,
        onBack = onClose,
        actions = {
            TextButton(onClick = viewModel::save, enabled = viewModel.canSave) {
                Text(stringResource(R.string.save))
            }
        },
    ) {
        PhotoSection(viewModel.picture, viewModel.name)

        SectionHeader(stringResource(R.string.name_section))
        val nameError = when (val result = viewModel.nameResult) {
            is ProfileNameResult.Valid -> null
            ProfileNameResult.Empty -> stringResource(R.string.name_empty)
            is ProfileNameResult.TooLong -> stringResource(R.string.name_too_long, result.maxLength)
        }
        NameField(
            label = stringResource(R.string.name_label),
            value = viewModel.name,
            onValueChange = viewModel::onNameChange,
            error = nameError,
        )

        SectionHeader(stringResource(R.string.brewery_section))
        NameField(
            label = stringResource(R.string.brewery_label),
            value = viewModel.breweryName,
            onValueChange = viewModel::onBreweryNameChange,
            error = (viewModel.breweryResult as? ProfileNameResult.TooLong)
                ?.let { stringResource(R.string.name_too_long, it.maxLength) },
            onDone = viewModel::save,
        )

        val createdOn = remember(viewModel.createdAt) {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
                .withLocale(Locale.FRANCE)
                .withZone(ZoneId.systemDefault())
                .format(viewModel.createdAt)
        }
        SupportingText(stringResource(R.string.profile_created_on, createdOn))
        SupportingText(stringResource(R.string.no_account))
    }
}
