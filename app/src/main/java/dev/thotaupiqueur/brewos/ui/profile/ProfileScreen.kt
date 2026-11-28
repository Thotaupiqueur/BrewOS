package dev.thotaupiqueur.brewos.ui.profile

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
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import dev.thotaupiqueur.brewos.ui.art.engravedBackdrop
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
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS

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
 * The brewer: identity, level and badges, and what their brewery holds. Settings are one tap
 * further, behind the gear: they are not the profile.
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
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.xl),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, end = Spacing.xs, top = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.profile_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            IconAction(R.drawable.ic_settings, stringResource(R.string.settings_title), actions.openSettings)
        }
        if (saveFailed) ErrorBanner(stringResource(R.string.save_failed), onDismissError)

        Identity(profile, actions.edit)
        StatsRow(stats)

        Surface(
            onClick = actions.openProgress,
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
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

        Text(
            stringResource(R.string.profile_brewery),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(start = Spacing.l, top = Spacing.l, bottom = Spacing.xs)
                .semantics { heading() },
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
        ) {
            Column {
                BreweryRow(stringResource(R.string.equipment_title), stringResource(R.string.profile_equipment_count, stats.equipment), actions.openEquipment)
                BreweryRow(stringResource(R.string.water_title), stringResource(R.string.profile_water_count, stats.waters), actions.openWater)
            }
        }
        SupportingText(stringResource(R.string.no_account))
    }
}

@Composable
private fun Identity(profile: UserProfile, onEdit: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = BrewPalette.Cellar,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Column(
            Modifier
                .background(BrewPalette.cellarGradient)
                .engravedBackdrop(BrewPalette.CellarLine)
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            AvatarView(profile.avatar, profile.displayName, size = 96.dp)
            Text(
                profile.displayName,
                style = MaterialTheme.typography.headlineMedium,
                color = BrewPalette.Foam,
                textAlign = TextAlign.Center,
            )
            Text(
                profile.breweryName.ifEmpty { stringResource(R.string.local_profile) },
                style = MaterialTheme.typography.titleSmall,
                color = BrewPalette.CopperLight,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(onClick = onEdit, shape = MaterialTheme.shapes.medium) {
                Text(stringResource(R.string.edit_profile), color = BrewPalette.Foam)
            }
        }
    }
}

/** The brewer's counters, set in one ruled strip like the spec plate of a label. */
@Composable
private fun StatsRow(stats: ProfileStats) {
    val rule = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        HorizontalDivider(thickness = 1.dp, color = rule)
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            StatTile(stats.ownRecipes, stringResource(R.string.profile_stat_recipes), Modifier.weight(1f))
            VerticalDivider(thickness = 1.dp, color = rule, modifier = Modifier.padding(vertical = Spacing.m))
            StatTile(stats.brews, stringResource(R.string.profile_stat_brews), Modifier.weight(1f))
            VerticalDivider(thickness = 1.dp, color = rule, modifier = Modifier.padding(vertical = Spacing.m))
            StatTile(stats.readings, stringResource(R.string.profile_stat_readings), Modifier.weight(1f))
        }
        // No closing rule: the rank section below opens with its own hairline.
    }
}

@Composable
private fun StatTile(value: Int, label: String, modifier: Modifier) {
    Column(
        modifier
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Spacing.m, horizontal = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(label.uppercase(), style = MaterialTheme.typography.overline, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BreweryRow(title: String, supporting: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(supporting) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    )
}
