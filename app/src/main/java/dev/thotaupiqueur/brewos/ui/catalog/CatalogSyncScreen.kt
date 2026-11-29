package dev.thotaupiqueur.brewos.ui.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.catalog.CatalogState
import dev.thotaupiqueur.brewos.catalog.SyncStatus
import dev.thotaupiqueur.brewos.ui.components.LoadingIndicator
import dev.thotaupiqueur.brewos.ui.components.Notice
import dev.thotaupiqueur.brewos.ui.components.PrimaryButton
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SecondaryButton
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.theme.Spacing

/** The optional update of the catalogue, from an address typed by the user. */
@Composable
fun CatalogSyncScreen(
    state: CatalogState.Ready,
    onSynchronize: (String) -> Unit,
    onRemoveDownload: () -> Unit,
    onBack: () -> Unit,
) {
    var url by rememberSaveable { mutableStateOf(state.syncUrl.orEmpty()) }
    val running = state.sync == SyncStatus.Running

    ScreenScaffold(title = stringResource(R.string.sync_title), onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl),
        ) {
            SupportingText(catalogVersionText(state.loaded))
            state.loaded.notice?.let { Notice(it) }
            SupportingText(stringResource(R.string.sync_explanation))
            SupportingText(stringResource(R.string.sync_rules))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(stringResource(R.string.sync_url)) },
                singleLine = true,
                enabled = !running,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l),
            )
            PrimaryButton(
                onClick = { onSynchronize(url) },
                enabled = !running && url.isNotBlank(),
                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            ) {
                Text(stringResource(R.string.sync_now))
            }
            if (running) {
                LoadingIndicator(
                    stringResource(R.string.sync_running),
                    Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                    size = 40.dp,
                )
            }
            val message = when (val sync = state.sync) {
                SyncStatus.Idle -> null
                SyncStatus.Running -> stringResource(R.string.sync_running)
                is SyncStatus.Updated -> stringResource(R.string.sync_updated, sync.version)
                is SyncStatus.NotNewer -> stringResource(R.string.sync_not_newer, sync.remoteVersion)
                is SyncStatus.Failed -> sync.reason
                SyncStatus.Removed -> stringResource(R.string.sync_removed)
            }
            if (message != null) {
                SupportingText(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            if (state.loaded.hasDownload) {
                SecondaryButton(
                    onClick = onRemoveDownload,
                    enabled = !running,
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                ) {
                    Text(stringResource(R.string.sync_remove))
                }
            }
        }
    }
}
