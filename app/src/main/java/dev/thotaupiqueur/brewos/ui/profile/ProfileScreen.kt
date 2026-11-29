package dev.thotaupiqueur.brewos.ui.profile

import dev.thotaupiqueur.brewos.ui.theme.posterFigure
import dev.thotaupiqueur.brewos.ui.theme.ticket
import dev.thotaupiqueur.brewos.ui.theme.LabelShapes
import dev.thotaupiqueur.brewos.ui.components.Overline
import dev.thotaupiqueur.brewos.ui.components.LabelInk
import dev.thotaupiqueur.brewos.ui.components.LabelFrame
import dev.thotaupiqueur.brewos.ui.components.HeroBlock
import dev.thotaupiqueur.brewos.ui.components.EngravedHeading
import dev.thotaupiqueur.brewos.ui.SlateUnderStatusBar
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import dev.thotaupiqueur.brewos.ui.theme.overline
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.progress.ProgressReport
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.ui.art.BadgeEmblem
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.ErrorBanner
import dev.thotaupiqueur.brewos.ui.components.IconAction
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.settings.RankCard
import dev.thotaupiqueur.brewos.ui.settings.badgeTitle
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.Spacing

/** Counts read from the stored data, as used by the badges. */
data class ProfileStats(val ownRecipes: Int, val brews: Int, val readings: Int, val equipment: Int, val waters: Int)

class ProfileActions(
    val edit: () -> Unit,
    val openSettings: () -> Unit,
    val openProgress: () -> Unit,
    val openEquipment: () -> Unit,
    val openWater: () -> Unit,
)

/**
 * The brewer: a compact navy identity header over a strip of three counts, then their progression
 * and what their brewery holds. Settings are one tap further, behind the gear: they are not the
 * profile.
 */
@Composable
fun ProfileScreen(
    profile: UserProfile,
    report: ProgressReport,
    stats: ProfileStats,
    saveFailed: Boolean,
    onDismissError: () -> Unit,
    actions: ProfileActions,
) {
    SlateUnderStatusBar()
    // The strip under the status bar stays slate while the page scrolls: its icons remain readable.
    Box(
        Modifier
            .fillMaxSize()
            .background(BrewPalette.CellarRaised)
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl),
        ) {
            if (saveFailed) ErrorBanner(stringResource(R.string.save_failed), onDismissError)
            Identity(profile, actions)
            StatsStrip(stats)
            Progression(report, actions.openProgress)
            Brewery(stats, actions)
            SupportingText(stringResource(R.string.no_account))
        }
    }
}

@Composable
private fun Identity(profile: UserProfile, actions: ProfileActions) {
    HeroBlock {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Overline(
                stringResource(R.string.profile_title),
                color = BrewPalette.CopperLight,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            CompositionLocalProvider(LocalContentColor provides BrewPalette.Foam) {
                IconAction(R.drawable.ic_settings, stringResource(R.string.settings_title), actions.openSettings)
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarView(profile.avatar, profile.displayName, size = 72.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    profile.displayName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrewPalette.Foam,
                )
                Text(
                    profile.breweryName.ifEmpty { stringResource(R.string.local_profile) },
                    style = MaterialTheme.typography.titleSmall,
                    color = BrewPalette.CopperLight,
                )
            }
        }
        OutlinedButton(
            onClick = actions.edit,
            shape = LabelShapes.ticket,
            border = BorderStroke(1.dp, BrewPalette.EngravingOnDark),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrewPalette.Foam),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.edit_profile), style = MaterialTheme.typography.ticket)
        }
    }
}

/** The brewer's counts, as one parchment strip right under the identity. */
@Composable
private fun StatsStrip(stats: ProfileStats) {
    val ink = LabelInk.OnParchment
    Row(
        Modifier
            .fillMaxWidth()
            .background(BrewPalette.Parchment)
            .height(IntrinsicSize.Min)
            .padding(horizontal = Spacing.s),
    ) {
        StatTile(stats.ownRecipes, stringResource(R.string.profile_stat_recipes), ink, Modifier.weight(1f))
        VerticalDivider(Modifier.padding(vertical = Spacing.m), thickness = 1.dp, color = ink.rule)
        StatTile(stats.brews, stringResource(R.string.profile_stat_brews), ink, Modifier.weight(1f))
        VerticalDivider(Modifier.padding(vertical = Spacing.m), thickness = 1.dp, color = ink.rule)
        StatTile(stats.readings, stringResource(R.string.profile_stat_readings), ink, Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(value: Int, label: String, ink: LabelInk, modifier: Modifier) {
    Column(
        modifier
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Spacing.s, horizontal = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value.toString(), style = MaterialTheme.typography.posterFigure, color = ink.strong)
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.overline,
            color = ink.accent,
            textAlign = TextAlign.Center,
        )
    }
}

/** The level, the way to every badge, and the badges already earned. */
@Composable
private fun Progression(report: ProgressReport, onOpen: () -> Unit) {
    Surface(onClick = onOpen, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(top = Spacing.s)) {
            RankCard(report)
            Text(
                stringResource(R.string.profile_all_badges),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.xs),
            )
        }
    }
    val earned = report.statuses.filter { it.earned }
    if (earned.isEmpty()) {
        SupportingText(stringResource(R.string.profile_no_badge))
    } else {
        LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            items(earned, key = { it.badge.name }) { status ->
                Column(
                    Modifier.semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BadgeEmblem(status.badge, earned = true, size = 48.dp)
                    Text(
                        stringResource(badgeTitle(status.badge)),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
            }
        }
    }
}

/** What the brewery holds, one framed block, each line saying what it is for. */
@Composable
private fun Brewery(stats: ProfileStats, actions: ProfileActions) {
    val ink = LabelInk.onCanvas
    EngravedHeading(stringResource(R.string.profile_brewery), Modifier.padding(top = Spacing.m))
    LabelFrame(ink, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs)) {
        BreweryRow(
            stringResource(R.string.equipment_title),
            stringResource(R.string.profile_equipment_count, stats.equipment),
            stringResource(R.string.profile_equipment_summary),
            ink,
            actions.openEquipment,
        )
        HorizontalDivider(color = ink.rule)
        BreweryRow(
            stringResource(R.string.water_title),
            stringResource(R.string.profile_water_count, stats.waters),
            stringResource(R.string.profile_water_summary),
            ink,
            actions.openWater,
        )
    }
}

@Composable
private fun BreweryRow(title: String, count: String, explanation: String, ink: LabelInk, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = ink.strong)
        Text(count, style = MaterialTheme.typography.bodyMedium, color = ink.strong)
        Text(explanation, style = MaterialTheme.typography.bodySmall, color = ink.soft)
    }
}
