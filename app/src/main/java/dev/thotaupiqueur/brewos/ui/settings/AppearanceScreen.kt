package dev.thotaupiqueur.brewos.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.ui.components.RadioGroup
import dev.thotaupiqueur.brewos.ui.components.SettingsScaffold
import dev.thotaupiqueur.brewos.ui.components.SupportingText

@Composable
fun AppearanceScreen(
    appearance: AppearancePreference,
    onAppearanceChange: (AppearancePreference) -> Unit,
    saveFailed: Boolean,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.appearance_title),
        saveFailed = saveFailed,
        onDismissError = onDismissError,
        onBack = onBack,
    ) {
        RadioGroup(
            options = listOf(
                AppearancePreference.SYSTEM to stringResource(R.string.appearance_system),
                AppearancePreference.LIGHT to stringResource(R.string.appearance_light),
                AppearancePreference.DARK to stringResource(R.string.appearance_dark),
            ),
            selected = appearance,
            onSelect = onAppearanceChange,
        )
        SupportingText(stringResource(R.string.appearance_footer))
    }
}
