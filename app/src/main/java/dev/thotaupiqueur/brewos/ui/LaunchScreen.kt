package dev.thotaupiqueur.brewos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.ui.components.LoadingIndicator
import dev.thotaupiqueur.brewos.ui.components.PrimaryButton
import dev.thotaupiqueur.brewos.ui.theme.Spacing

/** Shown while the profile loads. With [onRetry], the loading has failed and can be retried. */
@Composable
fun LaunchScreen(modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
            )
            if (onRetry == null) {
                LoadingIndicator(stringResource(R.string.loading))
            } else {
                Text(text = stringResource(R.string.profile_load_failed), textAlign = TextAlign.Center)
                PrimaryButton(stringResource(R.string.retry), onRetry)
            }
        }
    }
}
