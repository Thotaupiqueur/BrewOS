package dev.thotaupiqueur.brewos.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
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
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.beer.BeerGlassOnDark
import dev.thotaupiqueur.brewos.ui.brew.BrewStageRail
import dev.thotaupiqueur.brewos.ui.brew.STAGE_MARKS
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.EditorialHeader
import dev.thotaupiqueur.brewos.ui.components.FeatureSurface
import dev.thotaupiqueur.brewos.ui.components.Hairline
import dev.thotaupiqueur.brewos.ui.components.Overline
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
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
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
            .padding(start = Spacing.l, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (profile.breweryName.isNotEmpty()) Overline(profile.breweryName, caps = false)
            Text(
                stringResource(R.string.home_greeting, profile.displayName),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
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
    FeatureSurface {
        val brew = content.brew
        val bench = content.bench
        when {
            brew != null -> BrewHero(brew, content.otherActiveBrews) { actions.openSession(brew.session.id) }
            bench != null -> BenchHero(bench, actions)
            else -> {
                HeroOverline(stringResource(R.string.home_no_brew))
                Text(stringResource(R.string.home_no_recipe), style = MaterialTheme.typography.titleLarge, color = BrewPalette.Foam)
                HeroButton(stringResource(R.string.home_create_first), actions.createRecipe)
            }
        }
    }
}

@Composable
private fun HeroOverline(text: String) = Overline(text, color = BrewPalette.CopperLight)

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
    HeroOverline(stringResource(R.string.home_in_progress))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
        val stage = stringResource(R.string.home_stage_fill, session.status.ordinal + 1, session.status.label)
        BeerGlassOnDark(
            brew.vitals.color,
            fill = brew.fill,
            height = 140.dp,
            description = "${glassDescription(brew.vitals)}. $stage",
            marks = STAGE_MARKS,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                session.recipe.name,
                style = MaterialTheme.typography.headlineSmall,
                color = BrewPalette.Foam,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.home_started_on, longDate(session.startedAt.atZone(ZoneId.systemDefault()).toLocalDate())),
                style = MaterialTheme.typography.bodySmall,
                color = BrewPalette.FoamMuted,
            )
        }
    }
    BrewStageRail(session, onDark = true)
    Text(nextActionText(brew.next), style = MaterialTheme.typography.bodyLarge, color = BrewPalette.Foam)
    HeroButton(stringResource(R.string.home_resume), onResume)
    if (others > 0) {
        Text(stringResource(R.string.home_other_active, others), style = MaterialTheme.typography.bodySmall, color = BrewPalette.FoamMuted)
    }
}

@Composable
private fun BenchHero(bench: RecipeWithVitals, actions: HomeActions) {
    HeroOverline(stringResource(R.string.home_no_brew))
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
    Column(Modifier.padding(top = Spacing.s)) {
        Hairline()
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = Spacing.l),
        ) {
            QuickTile(R.drawable.ic_add, stringResource(R.string.home_quick_new), actions.createRecipe, Modifier.weight(1f))
            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = Spacing.m))
            QuickTile(R.drawable.ic_brew, stringResource(R.string.home_quick_brews), actions.openBrewing, Modifier.weight(1f))
            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = Spacing.m))
            QuickTile(R.drawable.ic_catalog, stringResource(R.string.home_quick_catalog), actions.openCatalog, Modifier.weight(1f))
        }
        Hairline()
    }
}

@Composable
private fun QuickTile(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 76.dp)
            .padding(vertical = Spacing.m, horizontal = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeSection(title: String) = EditorialHeader(title)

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
    Column(Modifier.padding(vertical = Spacing.xs)) {
        items.forEachIndexed { index, item -> ActivityRow(item, first = index == 0, last = index == items.lastIndex) }
    }
}

@Composable
private fun ActivityRow(item: ActivityItem, first: Boolean, last: Boolean) {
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
    val rule = MaterialTheme.colorScheme.outlineVariant
    val hole = MaterialTheme.colorScheme.background
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        // The timeline: a fine rule through every event, a ringed node for each.
        Canvas(
            Modifier
                .width(14.dp)
                .fillMaxHeight()
                .clearAndSetSemantics {},
        ) {
            val x = size.width / 2
            val y = 22.dp.toPx()
            val stroke = 1.dp.toPx()
            drawLine(rule, Offset(x, if (first) y else 0f), Offset(x, if (last) y else size.height), stroke)
            drawCircle(hole, 6.dp.toPx(), Offset(x, y))
            drawCircle(accent, 6.dp.toPx(), Offset(x, y), style = Stroke(stroke * 2))
            drawCircle(accent, 2.5.dp.toPx(), Offset(x, y))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(vertical = Spacing.s),
        ) {
            Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                day(item.at),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
