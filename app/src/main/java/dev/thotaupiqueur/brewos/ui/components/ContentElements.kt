package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.search.TextNormalizer
import dev.thotaupiqueur.brewos.domain.catalog.ProvenanceSummary
import dev.thotaupiqueur.brewos.ui.catalog.Fact
import dev.thotaupiqueur.brewos.ui.provenanceText
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.measurement

/** From this number of options on, a choice is searched rather than scrolled. */
private const val SEARCHABLE_FROM = 25

/** Above this length, a value is written under its label so that neither is squeezed. */
private const val INLINE_VALUE_LENGTH = 22

@Composable
fun FactRows(facts: List<Fact>) {
    facts.forEach { fact ->
        if (fact.value.length <= INLINE_VALUE_LENGTH) {
            MeasureRow(fact.label, fact.value)
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = Spacing.l, vertical = Spacing.s),
            ) {
                Text(fact.label, style = MaterialTheme.typography.bodyLarge)
                Text(fact.value, style = MaterialTheme.typography.measurement)
            }
        }
    }
}

/** The provenance in words: an indicative value is never told apart by its colour alone. */
@Composable
fun ProvenanceLabel(summary: ProvenanceSummary, modifier: Modifier = Modifier) {
    Text(
        text = provenanceText(summary),
        style = MaterialTheme.typography.labelMedium,
        color = if (summary.reliability == Reliability.INDICATIVE) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier,
    )
}

/** A standing warning about the reliability of the shown values. */
@Composable
fun Notice(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(Spacing.m))
    }
}

@Composable
fun LinkRow(title: String, supporting: String? = null, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting?.let { { Text(it) } },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}

/** A choice among [options], shown as a button opening a menu. */
@Composable
fun <T> SelectField(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = options.find { it.first == selected }?.second ?: selected?.toString().orEmpty()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) {
        OutlinedButton(
            onClick = { open = true },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(current, style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (options.size > SEARCHABLE_FROM) {
            if (open) {
                SearchableOptions(label, options, selected, onSelect = onSelect, onClose = { open = false })
            }
            return@Box
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (option, text) ->
                DropdownMenuItem(
                    text = { Text(text, fontWeight = if (option == selected) FontWeight.Bold else null) },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

/** A long list is searched in a dialog: a menu would build every line at once. */
@Composable
private fun <T> SearchableOptions(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onClose: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(options, query) { matchingOptions(options, query) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(label) },
        text = {
            Column {
                SearchField(stringResource(R.string.option_search_label), query) { query = it }
                if (shown.isEmpty()) Text(stringResource(R.string.search_no_result))
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(shown) { (option, text) ->
                        Text(
                            text,
                            fontWeight = if (option == selected) FontWeight.Bold else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    onClose()
                                    onSelect(option)
                                }
                                .padding(vertical = Spacing.m),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Options whose text holds every word of [query], accents and case ignored. */
internal fun <T> matchingOptions(options: List<Pair<T, String>>, query: String): List<Pair<T, String>> {
    val words = TextNormalizer.tokens(query)
    return options.filter { (_, text) ->
        val folded = TextNormalizer.fold(text)
        words.all { it in folded }
    }
}

@Composable
fun SearchField(label: String, query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(label) },
        singleLine = true,
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            { TextButton(onClick = { onQueryChange("") }) { Text(stringResource(R.string.search_clear)) } }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    )
}
