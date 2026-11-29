package dev.thotaupiqueur.brewos.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.brew.BrewStageRail
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.BeerSwatch
import dev.thotaupiqueur.brewos.ui.components.CardRow
import dev.thotaupiqueur.brewos.ui.components.ErrorBanner
import dev.thotaupiqueur.brewos.ui.components.PrimaryButton
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.longDate
import dev.thotaupiqueur.brewos.ui.recipes.RecipeTile
import dev.thotaupiqueur.brewos.ui.recipes.RecipeVitals
import dev.thotaupiqueur.brewos.ui.recipes.swatchDescription
import dev.thotaupiqueur.brewos.ui.settings.badgeTitle
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
import java.time.Instant
import java.time.ZoneId

/** A brew in progress, ready to be drawn. [vitals] are those of its recipe copy: only the colour is used. */
data class HomeBrew(val session: BrewSession, val vitals: RecipeVitals, val next: NextAction)

/** A recipe with its key values. */
data class RecipeWithVitals(val recipe: Recipe, val vitals: RecipeVitals)

class HomeActions(
    val openProfile: () -> Unit,
    val openSession: (String) -> Unit,
    val openRecipe: (String) -> Unit,
    val openCalculations: (String) -> Unit,
    val createRecipe: () -> Unit,
    val openBrewing: () -> Unit,
    val openCatalog: () -> Unit,
)

class HomeContent(
    val profile: UserProfile,
    /** The brew to resume, the most recently touched one. */
    val brew: HomeBrew?,
    val otherActiveBrews: Int,
    /** The recipe being worked on; shown in the main card when no brew runs. */
    val bench: RecipeWithVitals?,
    val recent: List<RecipeWithVitals>,
    val favorites: List<RecipeWithVitals>,
    val activity: List<ActivityItem>,
)

/**
 * The brewer's dashboard: a greeting, one card saying what is brewing or the recipe being worked on,
 * with one main action, then the three ways in, the recipes at hand and the latest activity.
 * Everything comes from stored data.
 */
@Composable
fun HomeScreen(content: HomeContent, errorMessage: String?, onDismissError: () -> Unit, actions: HomeActions) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.xl),
    ) {
        if (errorMessage != null) ErrorBanner(errorMessage, onDismissError)
        Header(content.profile, actions.openProfile)
        MainCard(content, actions)
        QuickActions(actions)

        if (content.brew != null && content.bench != null) {
            SectionHeader(stringResource(R.string.home_on_the_bench))
            BenchCard(content.bench) { actions.openRecipe(content.bench.recipe.id) }
        }
        Shelf(stringResource(R.string.home_recent), content.recent, actions.openRecipe)
        Shelf(stringResource(R.string.home_favorites), content.favorites, actions.openRecipe)

        SectionHeader(stringResource(R.string.home_activity))
        ActivityList(content.activity)
    }
}

@Composable
private fun Header(profile: UserProfile, onOpenProfile: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l, end = Spacing.s, top = Spacing.l, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_greeting, profile.displayName),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (profile.breweryName.isNotEmpty()) {
                Text(
                    profile.breweryName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // The profile is one tap away from the home screen, at the place the thumb expects it.
        val label = stringResource(R.string.home_open_profile)
        Box(
            Modifier
                .size(56.dp)
                .clickable(role = Role.Button, onClick = onOpenProfile)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            AvatarView(profile.avatar, profile.displayName, size = 44.dp)
        }
    }
}

/** What to do now: the brew to resume, else the recipe being worked on, else a first recipe. */
@Composable
private fun MainCard(content: HomeContent, actions: HomeActions) {
    val brew = content.brew
    val bench = content.bench
    SectionCard {
        Column(
            Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            when {
                brew != null -> BrewSummary(brew, content.otherActiveBrews) { actions.openSession(brew.session.id) }
                bench != null -> BenchSummary(bench, actions)
                else -> NoRecipe(actions.createRecipe)
            }
        }
    }
}

/** The subject of the main card: what it is, its name, and the swatch of its beer. */
@Composable
private fun Subject(
    status: String,
    title: String,
    swatch: @Composable () -> Unit = {},
    details: @Composable ColumnScope.() -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(status, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            details()
        }
        swatch()
    }
}

@Composable
private fun Detail(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun NoRecipe(onCreate: () -> Unit) {
    Subject(stringResource(R.string.home_no_brew), stringResource(R.string.home_start_title)) {
        Detail(stringResource(R.string.home_no_recipe))
    }
    PrimaryButton(stringResource(R.string.home_create_first), onCreate, Modifier.fillMaxWidth())
}

@Composable
private fun BrewSummary(brew: HomeBrew, others: Int, onResume: () -> Unit) {
    val session = brew.session
    Subject(
        status = stringResource(R.string.home_in_progress),
        title = session.recipe.name,
        swatch = { BeerSwatch(brew.vitals.color, swatchDescription(brew.vitals), size = 48.dp) },
    ) {
        Detail(
            stringResource(
                R.string.home_started_on,
                longDate(session.startedAt.atZone(ZoneId.systemDefault()).toLocalDate()),
            ),
        )
    }
    BrewStageRail(session)
    Text(nextActionText(brew.next), style = MaterialTheme.typography.titleMedium)
    PrimaryButton(stringResource(R.string.home_resume), onResume, Modifier.fillMaxWidth())
    if (others > 0) Detail(stringResource(R.string.home_other_active, others))
}

@Composable
private fun BenchSummary(bench: RecipeWithVitals, actions: HomeActions) {
    Subject(
        status = stringResource(R.string.home_no_brew),
        title = bench.recipe.name,
        swatch = { BeerSwatch(bench.vitals.color, swatchDescription(bench.vitals), size = 48.dp) },
    ) {
        Detail(
            listOfNotNull(stringResource(R.string.home_on_the_bench), bench.recipe.styleLabel.ifBlank { null })
                .joinToString(" · "),
        )
    }
    PrimaryButton(
        stringResource(R.string.home_prepare_brew),
        { actions.openCalculations(bench.recipe.id) },
        Modifier.fillMaxWidth(),
    )
    // A quiet way to the recipe itself: the button above stays the one main action.
    TextButton(onClick = { actions.openRecipe(bench.recipe.id) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.home_open_recipe))
    }
}

/** The recipe being worked on while a brew runs. */
@Composable
private fun BenchCard(bench: RecipeWithVitals, onOpen: () -> Unit) {
    SectionCard {
        CardRow(
            title = bench.recipe.name,
            supporting = bench.recipe.styleLabel.ifBlank { null },
            leading = { BeerSwatch(bench.vitals.color, swatchDescription(bench.vitals)) },
            onClick = onOpen,
        )
    }
}

@Composable
fun nextActionText(next: NextAction): String = when (next) {
    is NextAction.Step -> stringResource(R.string.next_step, next.title)
    is NextAction.Timer -> stringResource(R.string.next_timer, next.title)
    NextAction.StepsDone -> stringResource(R.string.next_steps_done)
    NextAction.NoSteps -> stringResource(R.string.next_no_steps)
    NextAction.FirstReading -> stringResource(R.string.next_first_reading)
    is NextAction.LastReading -> stringResource(R.string.next_last_reading, day(next.at))
    is NextAction.ConditioningSince -> stringResource(R.string.next_conditioning_since, day(next.at))
    NextAction.ConditioningMissing -> stringResource(R.string.next_conditioning_missing)
    NextAction.Finished -> stringResource(R.string.next_finished)
}

private fun day(at: Instant): String = longDate(at.atZone(ZoneId.systemDefault()).toLocalDate())

private class QuickAction(
    @DrawableRes val icon: Int,
    val label: String,
    val explanation: String,
    val onClick: () -> Unit,
)

/** The three ways in, each saying in plain words where it leads. */
@Composable
private fun QuickActions(actions: HomeActions) {
    val items = listOf(
        QuickAction(
            R.drawable.ic_add,
            stringResource(R.string.home_quick_new),
            stringResource(R.string.home_quick_new_summary),
            actions.createRecipe,
        ),
        QuickAction(
            R.drawable.ic_brew,
            stringResource(R.string.home_quick_brews),
            stringResource(R.string.home_quick_brews_summary),
            actions.openBrewing,
        ),
        QuickAction(
            R.drawable.ic_catalog,
            stringResource(R.string.home_quick_catalog),
            stringResource(R.string.home_quick_catalog_summary),
            actions.openCatalog,
        ),
    )
    SectionCard {
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider()
            CardRow(item.label, item.explanation, icon = item.icon, onClick = item.onClick)
        }
    }
}

@Composable
private fun Shelf(title: String, recipes: List<RecipeWithVitals>, onOpen: (String) -> Unit) {
    if (recipes.isEmpty()) return
    SectionHeader(title)
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        items(recipes, key = { it.recipe.id }) { item ->
            RecipeTile(item.recipe.name, item.recipe.styleLabel, item.vitals, onOpen = { onOpen(item.recipe.id) })
        }
    }
}

@Composable
private fun ActivityList(items: List<ActivityItem>) {
    if (items.isEmpty()) {
        SupportingText(stringResource(R.string.home_activity_empty))
        return
    }
    SectionCard {
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider()
            ActivityRow(item)
        }
    }
}

@Composable
private fun ActivityRow(item: ActivityItem) {
    val text = when (item.kind) {
        ActivityKind.BREW_STARTED -> stringResource(R.string.activity_brew_started, item.subject)
        ActivityKind.FERMENTATION_READING -> stringResource(R.string.activity_reading, item.subject)
        ActivityKind.CONDITIONING -> stringResource(R.string.activity_conditioning, item.subject)
        ActivityKind.RECIPE_CREATED -> stringResource(R.string.activity_recipe_created, item.subject)
        ActivityKind.RECIPE_UPDATED -> stringResource(R.string.activity_recipe_updated, item.subject)
        ActivityKind.BADGE -> stringResource(R.string.activity_badge, item.badge?.let { stringResource(badgeTitle(it)) }.orEmpty())
    }
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            day(item.at),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
