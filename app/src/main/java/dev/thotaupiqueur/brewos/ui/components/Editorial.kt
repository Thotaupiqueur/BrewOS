package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.ui.art.engravedBackdrop
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.LocalDarkTheme
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.overline

/**
 * A deep slate surface for the one thing a screen is about (the brew in progress, the head of a
 * recipe, the brewer). Its engraved backdrop is decorative; text on it uses the fixed foam colours.
 */
@Composable
fun FeatureSurface(
    modifier: Modifier = Modifier,
    engraved: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = BrewPalette.Cellar,
        contentColor = BrewPalette.Foam,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Column(
            Modifier
                .background(BrewPalette.cellarGradient)
                .then(if (engraved) Modifier.engravedBackdrop(BrewPalette.CellarLine) else Modifier)
                .padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
            content = content,
        )
    }
}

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

/**
 * A section title of a dashboard screen: an overline, then a bold title, with no frame around the
 * content that follows.
 */
@Composable
fun EditorialHeader(title: String, modifier: Modifier = Modifier, overline: String? = null) {
    Column(
        modifier.padding(start = Spacing.l, end = Spacing.l, top = Spacing.xl, bottom = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        overline?.let { Overline(it) }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
    }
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

/**
 * Pill filters in one scrolling line: the chosen one is a dark pill, the others plain words. Each
 * pill is selectable, so that screen readers say which one is chosen; the words say it too.
 */
@Composable
fun <T> PillFilterRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalDarkTheme.current
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (option, label) ->
            val chosen = option == selected
            // The dark pill turns to foam in the dark theme, so that it still stands out.
            val pill = if (dark) BrewPalette.Foam else BrewPalette.Cellar
            val onPill = if (dark) BrewPalette.Cellar else BrewPalette.Foam
            val background by animateColorAsState(if (chosen) pill else Color.Transparent, label = "pill")
            val text by animateColorAsState(
                if (chosen) onPill else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "pillText",
            )
            Box(
                Modifier
                    .heightIn(min = 40.dp)
                    .background(background, CircleShape)
                    .selectable(selected = chosen, role = Role.Tab, onClick = { onSelect(option) })
                    .padding(horizontal = Spacing.l, vertical = Spacing.s),
                contentAlignment = Alignment.Center,
            ) {
                Text(label.uppercase(), style = MaterialTheme.typography.overline, color = text, maxLines = 1)
            }
        }
    }
}
