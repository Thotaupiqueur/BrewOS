package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.ui.ReliabilityBadge
import dev.thotaupiqueur.brewos.ui.longDate
import dev.thotaupiqueur.brewos.ui.theme.LocalDarkTheme
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.badgeColors

/** A rounded group of related content, set on a container slightly apart from the background. */
@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Column(Modifier.padding(vertical = Spacing.s), content = content)
    }
}

/** The full sentence of a badge, with its check date when it has one. */
@Composable
fun badgeDescription(badge: ReliabilityBadge): String =
    badge.verifiedOn?.let { stringResource(badge.description, longDate(it)) } ?: stringResource(badge.description)

/**
 * A compact reliability badge. Its word says the reliability; screen readers get the whole
 * sentence, so that the meaning never rests on the colour.
 */
@Composable
fun ReliabilityBadgeView(badge: ReliabilityBadge, modifier: Modifier = Modifier) {
    val colors = badgeColors(badge.tone, LocalDarkTheme.current)
    val description = badgeDescription(badge)
    Surface(
        color = colors.container,
        contentColor = colors.content,
        shape = CircleShape,
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Text(
            stringResource(badge.label),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = 2.dp),
        )
    }
}

/** A badge followed by its sentence, for a sheet where there is room to say it in full. */
@Composable
fun ReliabilityStatement(badge: ReliabilityBadge, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReliabilityBadgeView(badge)
        Text(
            badgeDescription(badge),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * A card that says the essential in [summary] and keeps the long explanation one tap away,
 * instead of repeating it in full on every screen.
 */
@Composable
fun Disclosure(title: String, summary: String, details: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    val state = stringResource(if (expanded) R.string.disclosure_hide else R.string.disclosure_show)
    SectionCard(Modifier.animateContentSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = state) { expanded = !expanded }
                .semantics(mergeDescendants = true) { stateDescription = state }
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(summary, style = MaterialTheme.typography.bodyMedium)
            Text(state, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        if (expanded) details()
    }
}
