package dev.thotaupiqueur.brewos.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.beer.BeerGlassOnDark
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.ErrorBanner
import dev.thotaupiqueur.brewos.ui.longDate
import dev.thotaupiqueur.brewos.ui.recipes.RecipeCard
import dev.thotaupiqueur.brewos.ui.recipes.RecipeRow
import dev.thotaupiqueur.brewos.ui.recipes.RecipeTile
import dev.thotaupiqueur.brewos.ui.recipes.RecipeVitals
import dev.thotaupiqueur.brewos.ui.recipes.VitalsRow
import dev.thotaupiqueur.brewos.ui.recipes.glassDescription
import dev.thotaupiqueur.brewos.ui.recipes.vitalCells
import dev.thotaupiqueur.brewos.ui.settings.badgeTitle
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import java.time.Instant
import java.time.ZoneId

/** A brew in progress, ready to be drawn. [vitals] are those of its recipe copy: only the colour is used. */
data class HomeBrew(val session: BrewSession, val vitals: RecipeVitals, val fill: Float, val next: NextAction)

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
    /** The recipe being worked on; shown in the hero when no brew runs. */
    val bench: RecipeWithVitals?,
    val recent: List<RecipeWithVitals>,
    val favorites: List<RecipeWithVitals>,
    val activity: List<ActivityItem>,
)

/**
 * The brewer's dashboard: what is brewing and what to do next first, then quick actions, the
 * recipes at hand and the latest activity. Everything comes from stored data.
 */
@Composable
fun HomeScreen(content: HomeContent, errorMessage: String?, onDismissError: () -> Unit, actions: HomeActions) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.xl),
    ) {
        Header(content.profile, actions.openProfile)
        if (errorMessage != null) ErrorBanner(errorMessage, onDismissError)
        Hero(content, actions)
        QuickActions(actions)

        if (content.brew != null && content.bench != null) {
            HomeSection(stringResource(R.string.home_on_the_bench))
            val bench = content.bench
            RecipeCard(
                row = bench.recipe.asRow(),
                vitals = bench.vitals,
                onOpen = { actions.openRecipe(bench.recipe.id) },
            )
        }
        Shelf(stringResource(R.string.home_recent), content.recent, actions.openRecipe)
        Shelf(stringResource(R.string.home_favorites), content.favorites, actions.openRecipe)

        HomeSection(stringResource(R.string.home_activity))
        ActivityList(content.activity)
    }
}

private fun Recipe.asRow() = RecipeRow(
    id = id,
    name = name,
    styleLabel = styleLabel,
    volume = null,
    isFavorite = isFavorite,
    isBuiltIn = isBuiltIn,
    ingredientCount = ingredients.size,
)

@Composable
private fun Header(profile: UserProfile, onOpenProfile: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l, end = Spacing.s, top = Spacing.m, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_greeting, profile.displayName),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (profile.breweryName.isNotEmpty()) {
                Text(
                    profile.breweryName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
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

@Composable
private fun Hero(content: HomeContent, actions: HomeActions) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = BrewPalette.MaltDeep,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Column(
            Modifier
                .background(BrewPalette.maltGradient)
                .padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            val brew = content.brew
            val bench = content.bench
            when {
                brew != null -> BrewHero(brew, content.otherActiveBrews) { actions.openSession(brew.session.id) }
                bench != null -> BenchHero(bench, actions)
                else -> {
                    Overline(stringResource(R.string.home_no_brew))
                    Text(stringResource(R.string.home_no_recipe), style = MaterialTheme.typography.titleMedium, color = BrewPalette.Foam)
                    HeroButton(stringResource(R.string.home_create_first), actions.createRecipe)
                }
            }
        }
    }
}

@Composable
private fun Overline(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = BrewPalette.CopperLight)
}

@Composable
private fun HeroButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = BrewPalette.CopperLight, contentColor = BrewPalette.MaltDeep),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) { Text(label, style = MaterialTheme.typography.titleSmall) }
}

@Composable
private fun BrewHero(brew: HomeBrew, others: Int, onResume: () -> Unit) {
    val session = brew.session
    Overline(stringResource(R.string.home_in_progress))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
        val stage = stringResource(R.string.home_stage_fill, session.status.ordinal + 1, session.status.label)
        BeerGlassOnDark(
            brew.vitals.color,
            fill = brew.fill,
            height = 140.dp,
            description = "${glassDescription(brew.vitals)}. $stage",
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                session.recipe.name,
                style = MaterialTheme.typography.headlineSmall,
                color = BrewPalette.Foam,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.home_started_on, longDate(session.startedAt.atZone(ZoneId.systemDefault()).toLocalDate())),
                style = MaterialTheme.typography.bodySmall,
                color = BrewPalette.FoamMuted,
            )
            StageTrack(session.status)
        }
    }
    Text(nextActionText(brew.next), style = MaterialTheme.typography.bodyLarge, color = BrewPalette.Foam)
    HeroButton(stringResource(R.string.home_resume), onResume)
    if (others > 0) {
        Text(stringResource(R.string.home_other_active, others), style = MaterialTheme.typography.bodySmall, color = BrewPalette.FoamMuted)
    }
}

/** The four stages of a brew, the current one marked; its name is also written, not only coloured. */
@Composable
private fun StageTrack(current: BrewStatus) {
    Column(
        Modifier.clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BrewStatus.entries.forEach { status ->
            val passed = status.ordinal < current.ordinal
            val now = status == current
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Box(
                    Modifier
                        .size(if (now) 10.dp else 8.dp)
                        .background(
                            when {
                                now -> BrewPalette.CopperLight
                                passed -> BrewPalette.Hop
                                else -> BrewPalette.FoamMuted.copy(alpha = 0.3f)
                            },
                            CircleShape,
                        ),
                )
                Text(
                    status.label,
                    style = if (now) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                    color = if (now) BrewPalette.Foam else BrewPalette.FoamMuted.copy(alpha = if (passed) 0.9f else 0.6f),
                )
            }
        }
    }
}

@Composable
private fun BenchHero(bench: RecipeWithVitals, actions: HomeActions) {
    Overline(stringResource(R.string.home_no_brew))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
        BeerGlassOnDark(bench.vitals.color, height = 124.dp, description = glassDescription(bench.vitals))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                stringResource(R.string.home_on_the_bench),
                style = MaterialTheme.typography.labelMedium,
                color = BrewPalette.FoamMuted,
            )
            Text(
                bench.recipe.name,
                style = MaterialTheme.typography.headlineSmall,
                color = BrewPalette.Foam,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (bench.recipe.styleLabel.isNotBlank()) {
                Text(bench.recipe.styleLabel, style = MaterialTheme.typography.bodyMedium, color = BrewPalette.FoamMuted)
            }
        }
    }
    VitalsRow(vitalCells(bench.vitals, withVolume = false), onDark = true)
    HeroButton(stringResource(R.string.home_prepare_brew)) { actions.openCalculations(bench.recipe.id) }
    TextButton(onClick = { actions.openRecipe(bench.recipe.id) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.home_open_recipe), color = BrewPalette.Foam)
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

@Composable
private fun QuickActions(actions: HomeActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        QuickTile(R.drawable.ic_add, stringResource(R.string.home_quick_new), actions.createRecipe, Modifier.weight(1f))
        QuickTile(R.drawable.ic_brew, stringResource(R.string.home_quick_brews), actions.openBrewing, Modifier.weight(1f))
        QuickTile(R.drawable.ic_catalog, stringResource(R.string.home_quick_catalog), actions.openCatalog, Modifier.weight(1f))
    }
}

@Composable
private fun QuickTile(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier,
    ) {
        Column(
            Modifier
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 88.dp)
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.xs)
            .semantics { heading() },
    )
}

@Composable
private fun Shelf(title: String, recipes: List<RecipeWithVitals>, onOpen: (String) -> Unit) {
    if (recipes.isEmpty()) return
    HomeSection(title)
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.xs),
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
        Text(
            stringResource(R.string.home_activity_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
        )
        return
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Column(Modifier.padding(vertical = Spacing.s)) {
            items.forEach { ActivityRow(it) }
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
    val accent = when (item.kind) {
        ActivityKind.BADGE -> BrewPalette.Copper
        ActivityKind.RECIPE_CREATED, ActivityKind.RECIPE_UPDATED -> MaterialTheme.colorScheme.primary
        else -> BrewPalette.Hop
    }
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .background(accent, CircleShape),
        )
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(day(item.at), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
