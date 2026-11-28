package dev.thotaupiqueur.brewos.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.domain.catalog.CatalogOrigin
import dev.thotaupiqueur.brewos.ui.components.FactRows
import dev.thotaupiqueur.brewos.ui.components.MessageContent
import dev.thotaupiqueur.brewos.ui.components.ReliabilityBadgeView
import dev.thotaupiqueur.brewos.ui.components.ReliabilityStatement
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.reliabilityBadge
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.longDate
import dev.thotaupiqueur.brewos.ui.theme.Spacing

/** Sheet of an ingredient, water profile or style: values, missing values and sources. */
@Composable
fun EntryDetailScreen(detail: EntryDetail?, origin: CatalogOrigin, onBack: () -> Unit) {
    ScreenScaffold(title = detail?.title.orEmpty(), onBack = onBack) {
        if (detail == null) {
            MessageContent(stringResource(R.string.entry_not_found))
            return@ScreenScaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl),
        ) {
            detail.subtitle?.let { SupportingText(it) }
            ReliabilityStatement(reliabilityBadge(detail.provenance))
            CatalogReliability(origin)

            SectionHeader(stringResource(R.string.entry_facts))
            SectionCard {
                FactRows(detail.facts)
                if (detail.descriptors.isNotEmpty()) {
                    FactRows(
                        listOf(Fact(stringResource(R.string.entry_aromas), detail.descriptors.joinToString(", "))),
                    )
                }
                detail.usage?.let { SupportingText(it) }
                if (detail.missing.isNotEmpty()) {
                    SupportingText(stringResource(R.string.entry_missing, detail.missing.joinToString(", ")))
                }
            }
            detail.notes?.let {
                SectionHeader(stringResource(R.string.entry_notes))
                SupportingText(it)
            }

            SectionHeader(stringResource(R.string.entry_sources))
            detail.sources.forEach { SectionCard { SourceBlock(it) } }
        }
    }
}

@Composable
private fun SourceBlock(source: DataSource) {
    val uriHandler = LocalUriHandler.current
    var linkFailed by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val secondary = MaterialTheme.colorScheme.onSurfaceVariant
        val small = MaterialTheme.typography.bodyMedium
        Text(source.title, style = MaterialTheme.typography.titleSmall)
        ReliabilityBadgeView(reliabilityBadge(source.reliability, source.verifiedOn))
        source.reference?.let { Text(it, style = small, color = secondary) }
        source.collectedOn?.let {
            Text(stringResource(R.string.source_collected_on, longDate(it)), style = small, color = secondary)
        }
        Text(
            source.verifiedOn
                ?.let { stringResource(R.string.source_verified_on, longDate(it)) }
                ?: stringResource(R.string.source_never_verified),
            style = small,
            color = secondary,
        )
        source.url?.let { url ->
            TextButton(
                onClick = {
                    // Thrown when no application can open the link.
                    linkFailed = runCatching { uriHandler.openUri(url) }.isFailure
                },
            ) {
                Text(stringResource(R.string.source_open))
            }
        }
        if (linkFailed) Text(stringResource(R.string.link_failed), style = small)
    }
}
