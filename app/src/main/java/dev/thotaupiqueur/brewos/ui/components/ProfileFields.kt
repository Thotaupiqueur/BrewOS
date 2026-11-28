package dev.thotaupiqueur.brewos.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.profile.AvatarDraft
import dev.thotaupiqueur.brewos.profile.AvatarImageProcessor
import dev.thotaupiqueur.brewos.ui.theme.Spacing

/** The optional profile picture: choosing and removing it. */
@Composable
fun PhotoSection(picture: AvatarDraft, name: String) {
    // The system photo picker grants access to the chosen picture only: no permission is requested.
    val resolver = LocalContext.current.applicationContext.contentResolver
    val photoPicker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) picture.import { AvatarImageProcessor.fromUri(resolver, uri) }
    }

    SectionHeader(stringResource(R.string.photo_section))
    Row(
        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarView(picture.avatar, name, size = 72.dp)
        Column {
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            ) {
                Text(stringResource(R.string.choose_photo))
            }
            if (picture.avatar != null) {
                TextButton(onClick = picture::remove) {
                    Text(stringResource(R.string.remove_photo), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (picture.isImporting) CircularProgressIndicator()
    }
    if (picture.failed) {
        Text(
            text = stringResource(R.string.photo_unreadable),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = Spacing.l),
        )
    }
}

/** A one line name. With [onDone], the keyboard action runs it; otherwise it moves to the next field. */
@Composable
fun NameField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l),
    )
}
