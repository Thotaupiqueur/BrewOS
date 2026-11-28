package dev.thotaupiqueur.brewos.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.ui.art.BadgeEmblem
import dev.thotaupiqueur.brewos.ui.art.RankEmblem
import dev.thotaupiqueur.brewos.ui.art.levelProgress
import dev.thotaupiqueur.brewos.ui.art.rankTier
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
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import java.time.LocalDate

/** Title of a level: game words, not a judgement of brewing skill. */
@StringRes
fun levelTitle(level: Int): Int = when {
    level <= 2 -> R.string.level_apprentice
    level <= 4 -> R.string.level_amateur
    level <= 7 -> R.string.level_confirmed
    else -> R.string.level_master
}

@StringRes
fun badgeTitle(badge: Badge): Int = badge.titleRes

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
    var showRule by rememberSaveable { mutableStateOf(false) }
    ScreenScaffold(
        stringResource(R.string.progress_title),
        onBack,
        actions = {
            TextButton(onClick = { showRule = !showRule }) {
                Text(stringResource(if (showRule) R.string.progress_rule_hide else R.string.progress_rule_show))
            }
        },
    ) {
        ScrollingColumn {
            RankCard(report)
            AnimatedVisibility(showRule) { SupportingText(stringResource(R.string.progress_rule)) }

            SectionHeader(stringResource(R.string.progress_badges))
            report.statuses.chunked(2).forEach { pair ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.l, vertical = Spacing.xs)
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    pair.forEach { status ->
                        BadgeTile(status, isNew = status.obtainedOn == today, Modifier.weight(1f).fillMaxHeight())
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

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

/** The rank medal with the level, and a bar that is exactly the share of badges held. */
@Composable
internal fun RankCard(report: ProgressReport) {
    val held = report.statuses.count { it.earned }
    val total = report.statuses.size
    SectionCard {
        Row(
            Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                RankEmblem(report.level)
                Text(
                    report.level.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = rankTier(report.level).rim,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    stringResource(R.string.progress_level, report.level, stringResource(levelTitle(report.level))),
                    style = MaterialTheme.typography.titleLarge,
                )
                LinearProgressIndicator(
                    progress = { levelProgress(held, total) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    strokeCap = StrokeCap.Round,
                )
                Text(stringResource(R.string.progress_badge_count, held, total), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * A badge as a medal: vivid once earned, grey with a padlock before. Its rule is one tap away; a
 * badge held since today pops in once (not when animations are off).
 */
@Composable
private fun BadgeTile(status: BadgeStatus, isNew: Boolean, modifier: Modifier) {
    val animate = rememberAnimationsEnabled()
    val scale = remember(status.badge) { Animatable(if (isNew && animate) 0.6f else 1f) }
    LaunchedEffect(status.badge, isNew) {
        if (isNew && animate) scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    var expanded by rememberSaveable(status.badge) { mutableStateOf(false) }
    val state = stringResource(if (status.earned) R.string.progress_earned else R.string.progress_not_earned)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .scale(scale.value)
            .animateContentSize()
            .clickable(onClickLabel = stringResource(R.string.progress_rule_show)) { expanded = !expanded },
    ) {
        Column(
            Modifier
                .padding(Spacing.m)
                .semantics(mergeDescendants = true) { stateDescription = state },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            BadgeEmblem(status.badge, status.earned)
            Text(
                stringResource(status.badge.titleRes),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                status.obtainedOn?.let { stringResource(R.string.progress_obtained_on, longDate(it)) }
                    ?: stringResource(R.string.progress_count, status.current, status.badge.target),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (expanded) {
                Text(
                    stringResource(status.badge.ruleRes, status.badge.target),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
