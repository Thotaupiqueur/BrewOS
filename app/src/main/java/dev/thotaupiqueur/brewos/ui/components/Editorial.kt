package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.overline

/**
 * Small spaced capitals above a title, as on a spec sheet. Text typed by the brewer (a style, a
 * brewery name) keeps its own case with [caps] off.
 */
@Composable
fun Overline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    caps: Boolean = true,
) {
    Text(if (caps) text.uppercase() else text, style = MaterialTheme.typography.overline, color = color, modifier = modifier)
}

/** A hairline between two items of a list, instead of a card around each one. */
@Composable
fun Hairline(modifier: Modifier = Modifier, inset: Boolean = true) {
    HorizontalDivider(
        modifier = if (inset) modifier.padding(horizontal = Spacing.l) else modifier,
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
