package dev.thotaupiqueur.brewos.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.SlateUnderStatusBar
import dev.thotaupiqueur.brewos.ui.art.EngravedHop
import dev.thotaupiqueur.brewos.ui.beer.BeerGlassOnDark
import dev.thotaupiqueur.brewos.ui.beer.BeerGlassOnParchment
import dev.thotaupiqueur.brewos.ui.brew.BrewStageRail
import dev.thotaupiqueur.brewos.ui.brew.STAGE_MARKS
import dev.thotaupiqueur.brewos.ui.components.AvatarView
import dev.thotaupiqueur.brewos.ui.components.EngravedHeading
import dev.thotaupiqueur.brewos.ui.components.ErrorBanner
import dev.thotaupiqueur.brewos.ui.components.HeroBlock
import dev.thotaupiqueur.brewos.ui.components.LabelFrame
import dev.thotaupiqueur.brewos.ui.components.LabelInk
import dev.thotaupiqueur.brewos.ui.components.Overline
import dev.thotaupiqueur.brewos.ui.components.TicketButton
import dev.thotaupiqueur.brewos.ui.longDate
import dev.thotaupiqueur.brewos.ui.recipes.RecipeTile
import dev.thotaupiqueur.brewos.ui.recipes.RecipeVitals
import dev.thotaupiqueur.brewos.ui.recipes.glassDescription
import dev.thotaupiqueur.brewos.ui.settings.badgeTitle
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
import dev.thotaupiqueur.brewos.ui.theme.ticket
import java.time.Instant
import java.time.ZoneId

/** The glass of the compact header: present, without taking over the screen. */
private val HOME_GLASS_HEIGHT = 104.dp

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
 * The brewer's dashboard. A compact slate header says what is brewing, or the recipe being worked
 * on, with one main action; below its edge, a three-step guide while nothing brews, the three ways
 * in, the recipes at hand and the latest activity. Everything comes from stored data.
 */
@Composable
fun HomeScreen(content: HomeContent, errorMessage: String?, onDismissError: () -> Unit, actions: HomeActions) {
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
            if (errorMessage != null) ErrorBanner(errorMessage, onDismissError)
            Hero(content, actions)
            if (content.brew == null) BrewingGuide()
            QuickActions(actions)

            if (content.brew != null && content.bench != null) {
                HomeSection(stringResource(R.string.home_on_the_bench))
                BenchBanner(content.bench) { actions.openRecipe(content.bench.recipe.id) }
            }
            Shelf(stringResource(R.string.home_recent), content.recent, actions.openRecipe)
            Shelf(stringResource(R.string.home_favorites), content.favorites, actions.openRecipe)

            HomeSection(stringResource(R.string.home_activity))
            ActivityList(content.activity)
        }
    }
}

@Composable
private fun Header(profile: UserProfile, onOpenProfile: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (profile.breweryName.isNotEmpty()) {
                Overline(profile.breweryName, color = BrewPalette.CopperLight, caps = false)
            }
            Text(
                stringResource(R.string.home_greeting, profile.displayName),
                style = MaterialTheme.typography.headlineSmall,
                color = BrewPalette.Foam,
                maxLines = 3,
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
    val brew = content.brew
    val bench = content.bench
    HeroBlock {
        Header(content.profile, actions.openProfile)
        when {
            brew != null -> BrewHero(brew, content.otherActiveBrews) { actions.openSession(brew.session.id) }
            bench != null -> BenchHero(bench, actions)
            else -> EmptyHero(actions.createRecipe)
        }
    }
}

/** What the header is about: words on the left, one drawing on the right. */
@Composable
private fun HeroSubject(
    overline: String,
    title: String,
    emblem: @Composable () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Overline(overline, color = BrewPalette.CopperLight)
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge,
                color = BrewPalette.Foam,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            details()
        }
        emblem()
    }
}

@Composable
private fun HeroDetail(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = BrewPalette.FoamMuted)

@Composable
private fun EmptyHero(onCreate: () -> Unit) {
    HeroSubject(
        overline = stringResource(R.string.home_no_brew),
        title = stringResource(R.string.home_start_title),
        emblem = { EngravedHop(BrewPalette.EngravingOnDark, size = 64.dp, weight = 1.6f) },
    ) {
        HeroDetail(stringResource(R.string.home_no_recipe))
    }
    TicketButton(stringResource(R.string.home_create_first), onCreate, Modifier.fillMaxWidth(), onDark = true)
}

@Composable
private fun BrewHero(brew: HomeBrew, others: Int, onResume: () -> Unit) {
    val session = brew.session
    val stage = stringResource(R.string.home_stage_fill, session.status.ordinal + 1, session.status.label)
    HeroSubject(
        overline = stringResource(R.string.home_in_progress),
        title = session.recipe.name,
        emblem = {
            BeerGlassOnDark(
                brew.vitals.color,
                fill = brew.fill,
                height = HOME_GLASS_HEIGHT,
                description = "${glassDescription(brew.vitals)}. $stage",
                marks = STAGE_MARKS,
            )
        },
    ) {
        HeroDetail(
            stringResource(
                R.string.home_started_on,
                longDate(session.startedAt.atZone(ZoneId.systemDefault()).toLocalDate()),
            ),
        )
    }
    BrewStageRail(session, onDark = true)
    Text(nextActionText(brew.next), style = MaterialTheme.typography.titleLarge, color = BrewPalette.Foam)
    TicketButton(stringResource(R.string.home_resume), onResume, Modifier.fillMaxWidth(), onDark = true)
    if (others > 0) HeroDetail(stringResource(R.string.home_other_active, others))
}

@Composable
private fun BenchHero(bench: RecipeWithVitals, actions: HomeActions) {
    HeroSubject(
        overline = stringResource(R.string.home_no_brew),
        title = bench.recipe.name,
        emblem = {
            BeerGlassOnDark(bench.vitals.color, height = HOME_GLASS_HEIGHT, description = glassDescription(bench.vitals))
        },
    ) {
        HeroDetail(
            listOfNotNull(stringResource(R.string.home_on_the_bench), bench.recipe.styleLabel.ifBlank { null })
                .joinToString(" · "),
        )
        // A quiet way to the recipe itself: the ticket below stays the one main action.
        TextButton(onClick = { actions.openRecipe(bench.recipe.id) }, contentPadding = PaddingValues(0.dp)) {
            Text(
                stringResource(R.string.home_open_recipe),
                style = MaterialTheme.typography.labelLarge,
                color = BrewPalette.CopperLight,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
    TicketButton(
        stringResource(R.string.home_prepare_brew),
        { actions.openCalculations(bench.recipe.id) },
        Modifier.fillMaxWidth(),
        onDark = true,
    )
}

/** Below this width per unit of font scale, the steps of the guide are listed one under the other. */
private val GUIDE_ROW_MIN_WIDTH = 300.dp

/** How BrewOS is used, in three steps, while nothing brews. Read as one sentence. */
@Composable
private fun BrewingGuide() {
    val ink = LabelInk.OnParchment
    val steps = listOf(
        stringResource(R.string.home_guide_choose),
        stringResource(R.string.home_guide_brew),
        stringResource(R.string.home_guide_ferment),
    )
    val spoken = stringResource(R.string.home_guide_description, steps[0], steps[1], steps[2])
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.m)
            .background(BrewPalette.Parchment, MaterialTheme.shapes.extraSmall)
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = Spacing.s, vertical = Spacing.s),
    ) {
        if (maxWidth / fontScale < GUIDE_ROW_MIN_WIDTH) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                steps.forEachIndexed { index, step ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GuideNumber(index + 1, ink)
                        Text(step, style = MaterialTheme.typography.bodyMedium, color = ink.strong)
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                steps.forEachIndexed { index, step ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        GuideNumber(index + 1, ink)
                        Text(
                            step,
                            style = MaterialTheme.typography.labelMedium,
                            color = ink.strong,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideNumber(number: Int, ink: LabelInk) =
    Text(number.toString(), style = MaterialTheme.typography.titleLarge, color = ink.accent)

/** The recipe being worked on while a brew runs: a parchment label under the header. */
@Composable
private fun BenchBanner(bench: RecipeWithVitals, onOpen: () -> Unit) {
    val ink = LabelInk.OnParchment
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s)
            .background(BrewPalette.Parchment, MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BeerGlassOnParchment(bench.vitals.color, height = 64.dp, description = glassDescription(bench.vitals))
        Column(Modifier.weight(1f)) {
            if (bench.recipe.styleLabel.isNotBlank()) {
                Overline(bench.recipe.styleLabel, color = ink.accent, caps = false)
            }
            Text(
                bench.recipe.name,
                style = MaterialTheme.typography.headlineSmall,
                color = ink.strong,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
    val ink = LabelInk.onCanvas
    LabelFrame(ink, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m)) {
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = ink.rule)
            QuickRow(item, ink)
        }
    }
}

@Composable
private fun QuickRow(action: QuickAction, ink: LabelInk) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = action.onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(action.icon), contentDescription = null, tint = ink.accent)
        Column(Modifier.weight(1f)) {
            Text(action.label, style = MaterialTheme.typography.ticket, color = ink.strong)
            Text(action.explanation, style = MaterialTheme.typography.bodySmall, color = ink.soft)
        }
    }
}

@Composable
private fun HomeSection(title: String) = EngravedHeading(title, Modifier.padding(top = Spacing.l))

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
