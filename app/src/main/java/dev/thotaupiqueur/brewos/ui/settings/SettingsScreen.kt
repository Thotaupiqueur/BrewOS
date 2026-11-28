package dev.thotaupiqueur.brewos.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thotaupiqueur.brewos.sound.LocalSounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SettingsScaffold
import dev.thotaupiqueur.brewos.ui.components.SupportingText

@Composable
fun SettingsScreen(
    profile: UserProfile,
    saveFailed: Boolean,
    onDismissError: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenUnits: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenWater: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenExchange: () -> Unit,
    onOpenProgress: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_title),
        saveFailed = saveFailed,
        onDismissError = onDismissError,
    ) {
        ListItem(
            headlineContent = { Text(profile.displayName, style = MaterialTheme.typography.titleMedium) },
            supportingContent = {
                Text(profile.breweryName.ifEmpty { stringResource(R.string.local_profile) })
            },
            leadingContent = { AvatarView(profile.avatar, profile.displayName, size = 56.dp) },
            modifier = Modifier.clickable(
                onClickLabel = stringResource(R.string.edit_profile),
                role = Role.Button,
                onClick = onOpenProfile,
            ),
        )
        NavigationRow(stringResource(R.string.progress_title), onOpenProgress)
        HorizontalDivider()
        SectionHeader(stringResource(R.string.brewing_setup_section))
        NavigationRow(stringResource(R.string.equipment_title), onOpenEquipment)
        NavigationRow(stringResource(R.string.water_title), onOpenWater)
        HorizontalDivider()
        SectionHeader(stringResource(R.string.display_section))
        NavigationRow(stringResource(R.string.units_title), onOpenUnits)
        NavigationRow(stringResource(R.string.appearance_title), onOpenAppearance)
        SoundRow()
        HorizontalDivider()
        SectionHeader(stringResource(R.string.data_section))
        NavigationRow(stringResource(R.string.exchange_title), onOpenExchange)
        NavigationRow(stringResource(R.string.backup_title), onOpenBackup)
        HorizontalDivider()
        SupportingText(stringResource(R.string.no_account))
    }
}

/** The brewer's choice; the device silent mode, Do not disturb and removed animations still win. */
@Composable
private fun SoundRow() {
    val sounds = LocalSounds.current
    val enabled by sounds.enabled.collectAsStateWithLifecycle()
    ListItem(
        headlineContent = { Text(stringResource(R.string.sounds_title)) },
        supportingContent = { Text(stringResource(R.string.sounds_explanation)) },
        trailingContent = { Switch(checked = enabled, onCheckedChange = null) },
        modifier = Modifier.toggleable(value = enabled, role = Role.Switch, onValueChange = sounds::setEnabled),
    )
}

@Composable
private fun NavigationRow(label: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}
