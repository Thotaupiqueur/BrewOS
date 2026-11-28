package dev.thotaupiqueur.brewos.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameResult
import dev.thotaupiqueur.brewos.profile.AvatarImageProcessor
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SettingsScaffold
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.theme.Spacing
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

    // The system photo picker grants access to the chosen picture only: no permission is requested.
    val resolver = LocalContext.current.applicationContext.contentResolver
    val photoPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) viewModel.importAvatar { AvatarImageProcessor.fromUri(resolver, uri) }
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
        SectionHeader(stringResource(R.string.photo_section))
        Row(
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarView(viewModel.avatar, viewModel.name, size = 72.dp)
            Column {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                ) {
                    Text(stringResource(R.string.choose_photo))
                }
                if (viewModel.avatar != null) {
                    TextButton(onClick = viewModel::removeAvatar) {
                        Text(stringResource(R.string.remove_photo), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (viewModel.isImportingAvatar) CircularProgressIndicator()
        }
        if (viewModel.avatarFailed) {
            Text(
                text = stringResource(R.string.photo_unreadable),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.l),
            )
        }

        SectionHeader(stringResource(R.string.name_section))
        val nameError = when (val result = viewModel.nameResult) {
            is ProfileNameResult.Valid -> null
            ProfileNameResult.Empty -> stringResource(R.string.name_empty)
            is ProfileNameResult.TooLong -> stringResource(R.string.name_too_long, result.maxLength)
        }
        OutlinedTextField(
            value = viewModel.name,
            onValueChange = viewModel::onNameChange,
            label = { Text(stringResource(R.string.name_label)) },
            singleLine = true,
            isError = nameError != null,
            supportingText = nameError?.let { message -> { Text(message) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { viewModel.save() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l),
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
