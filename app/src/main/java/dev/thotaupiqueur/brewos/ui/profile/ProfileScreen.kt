package dev.thotaupiqueur.brewos.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.progress.ProgressReport
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.CardRow
import dev.thotaupiqueur.brewos.ui.components.IconAction
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SecondaryButton
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.longDate
import dev.thotaupiqueur.brewos.ui.settings.LevelSummary
import dev.thotaupiqueur.brewos.ui.settings.badgeTitle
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
 * The brewer: who they are, three counts, their progression and what their brewery holds. Settings
 * are one tap further, behind the gear: they are not the profile.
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
    ScreenScaffold(
        title = stringResource(R.string.profile_title),
        actions = {
            IconAction(R.drawable.ic_settings, stringResource(R.string.settings_title), actions.openSettings)
        },
        errorMessage = if (saveFailed) stringResource(R.string.save_failed) else null,
        onDismissError = onDismissError,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl),
        ) {
            Identity(profile, actions.edit)
            Stats(stats)
            Progression(report, actions.openProgress)
            Brewery(stats, actions)
            SupportingText(stringResource(R.string.no_account))
        }
    }
}

@Composable
private fun Identity(profile: UserProfile, onEdit: () -> Unit) {
    SectionCard {
        Column(
            Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarView(profile.avatar, profile.displayName, size = 72.dp)
                Column(Modifier.weight(1f)) {
                    Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        profile.breweryName.ifEmpty { stringResource(R.string.local_profile) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SecondaryButton(stringResource(R.string.edit_profile), onEdit, Modifier.fillMaxWidth())
        }
    }
}

/** The brewer's counts. */
@Composable
private fun Stats(stats: ProfileStats) {
    SectionCard {
        Row(Modifier.fillMaxWidth()) {
            Stat(stats.ownRecipes, stringResource(R.string.profile_stat_recipes), Modifier.weight(1f))
            Stat(stats.brews, stringResource(R.string.profile_stat_brews), Modifier.weight(1f))
            Stat(stats.readings, stringResource(R.string.profile_stat_readings), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(value: Int, label: String, modifier: Modifier) {
    Column(
        modifier
            .semantics(mergeDescendants = true) {}
            .padding(Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = TABULAR_NUMBERS))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The level, the badges already earned and the way to every badge. */
@Composable
private fun Progression(report: ProgressReport, onOpen: () -> Unit) {
    SectionHeader(stringResource(R.string.progress_title))
    SectionCard {
        LevelSummary(report)
        val earned = report.statuses.filter { it.earned }
        if (earned.isEmpty()) {
            SupportingText(stringResource(R.string.profile_no_badge))
        } else {
            earned.forEach { status ->
                HorizontalDivider()
                CardRow(
                    title = stringResource(badgeTitle(status.badge)),
                    supporting = status.obtainedOn?.let {
                        stringResource(R.string.progress_obtained_on, longDate(it))
                    },
                    icon = R.drawable.ic_check_circle,
                )
            }
        }
        TextButton(onClick = onOpen, modifier = Modifier.padding(horizontal = Spacing.s)) {
            Text(stringResource(R.string.profile_all_badges))
        }
    }
}

/** What the brewery holds, each line saying what it is for. */
@Composable
private fun Brewery(stats: ProfileStats, actions: ProfileActions) {
    SectionHeader(stringResource(R.string.profile_brewery))
    SectionCard {
        CardRow(
            title = stringResource(R.string.equipment_title),
            supporting = stringResource(R.string.profile_equipment_count, stats.equipment) + "\n" +
                stringResource(R.string.profile_equipment_summary),
            onClick = actions.openEquipment,
        )
        HorizontalDivider()
        CardRow(
            title = stringResource(R.string.water_title),
            supporting = stringResource(R.string.profile_water_count, stats.waters) + "\n" +
                stringResource(R.string.profile_water_summary),
            onClick = actions.openWater,
        )
    }
}
