package dev.thotaupiqueur.brewos.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.progress.Badge
import dev.thotaupiqueur.brewos.domain.progress.BadgeStatus
import dev.thotaupiqueur.brewos.domain.progress.BrewerProgress
import dev.thotaupiqueur.brewos.domain.progress.ProgressReport
import dev.thotaupiqueur.brewos.ui.brew.ScrollingColumn
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SelectField
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.components.rememberAnimationsEnabled
import dev.thotaupiqueur.brewos.ui.longDate
import dev.thotaupiqueur.brewos.ui.theme.BadgeTone
import dev.thotaupiqueur.brewos.ui.theme.LocalDarkTheme
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.badgeColors
import java.time.LocalDate

/** Title of a level: game words, not a judgement of brewing skill. */
@StringRes
fun levelTitle(level: Int): Int = when {
    level <= 2 -> R.string.level_apprentice
    level <= 4 -> R.string.level_amateur
    level <= 7 -> R.string.level_confirmed
    else -> R.string.level_master
}

private val Badge.titleRes: Int
    get() = when (this) {
        Badge.FIRST_RECIPE -> R.string.badge_first_recipe
        Badge.FIVE_RECIPES -> R.string.badge_five_recipes
        Badge.FIRST_BREW -> R.string.badge_first_brew
        Badge.FIVE_BREWS -> R.string.badge_five_brews
        Badge.FIRST_PACKAGING -> R.string.badge_first_packaging
        Badge.EQUIPMENT_SET -> R.string.badge_equipment_set
        Badge.WATER_IMPORTED -> R.string.badge_water_imported
        Badge.FERMENTATION_LOG -> R.string.badge_fermentation_log
        Badge.CAREFUL_MEASURER -> R.string.badge_careful_measurer
    }

private val Badge.ruleRes: Int
    get() = when (this) {
        Badge.FIRST_RECIPE, Badge.FIVE_RECIPES -> R.string.badge_rule_recipes
        Badge.FIRST_BREW, Badge.FIVE_BREWS -> R.string.badge_rule_brews
        Badge.FIRST_PACKAGING -> R.string.badge_rule_packaging
        Badge.EQUIPMENT_SET -> R.string.badge_rule_equipment
        Badge.WATER_IMPORTED -> R.string.badge_rule_water
        Badge.FERMENTATION_LOG -> R.string.badge_rule_fermentation
        Badge.CAREFUL_MEASURER -> R.string.badge_rule_measurements
    }

@Composable
fun ProgressScreen(
    report: ProgressReport,
    brewing: BrewingData,
    today: LocalDate,
    onProgress: ((BrewerProgress) -> BrewerProgress) -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(stringResource(R.string.progress_title), onBack) {
        ScrollingColumn {
            SectionCard {
                Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s)) {
                    Text(
                        stringResource(R.string.progress_level, report.level, stringResource(levelTitle(report.level))),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        stringResource(
                            R.string.progress_badge_count, report.statuses.count { it.earned }, report.statuses.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            SupportingText(stringResource(R.string.progress_rule))

            SectionHeader(stringResource(R.string.progress_badges))
            report.statuses.forEach { BadgeCard(it, isNew = it.obtainedOn == today) }

            SectionHeader(stringResource(R.string.progress_defaults))
            SupportingText(stringResource(R.string.progress_defaults_explanation))
            val none = stringResource(R.string.none)
            SelectField(
                label = stringResource(R.string.progress_default_equipment),
                options = listOf<Pair<String?, String>>(null to none) + brewing.equipment.map { it.id to it.name },
                selected = brewing.progress.defaultEquipmentId?.takeIf { id -> brewing.equipment.any { it.id == id } },
                onSelect = { id -> onProgress { it.copy(defaultEquipmentId = id) } },
            )
            SelectField(
                label = stringResource(R.string.progress_default_water),
                options = listOf<Pair<String?, String>>(null to none) + brewing.waterProfiles.map { it.id to it.name },
                selected = brewing.progress.defaultWaterId?.takeIf { id -> brewing.waterProfiles.any { it.id == id } },
                onSelect = { id -> onProgress { it.copy(defaultWaterId = id) } },
            )
        }
    }
}

/** A badge held today pops in once; with animations off, it is simply shown. */
@Composable
private fun BadgeCard(status: BadgeStatus, isNew: Boolean) {
    val animate = rememberAnimationsEnabled()
    val scale = remember(status.badge) { Animatable(if (isNew && animate) 0.6f else 1f) }
    LaunchedEffect(status.badge, isNew) {
        if (isNew && animate) scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    val colors = badgeColors(if (status.earned) BadgeTone.CHECKED else BadgeTone.USER, LocalDarkTheme.current)
    SectionCard(Modifier.scale(scale.value)) {
        Column(
            Modifier
                .padding(horizontal = Spacing.l, vertical = Spacing.s)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(status.badge.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(if (status.earned) R.string.progress_earned else R.string.progress_not_earned),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (status.earned) colors.content else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(status.badge.ruleRes, status.badge.target),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { status.current.toFloat() / status.badge.target },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                status.obtainedOn?.let { stringResource(R.string.progress_obtained_on, longDate(it)) }
                    ?: stringResource(R.string.progress_count, status.current, status.badge.target),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
