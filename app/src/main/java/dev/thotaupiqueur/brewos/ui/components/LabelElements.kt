package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.ui.art.EngravedHop
import dev.thotaupiqueur.brewos.ui.recipes.VitalCellModel
import dev.thotaupiqueur.brewos.ui.recipes.cellDescription
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.LabelShapes
import dev.thotaupiqueur.brewos.ui.theme.LocalDarkTheme
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.overline
import dev.thotaupiqueur.brewos.ui.theme.posterFigure
import dev.thotaupiqueur.brewos.ui.theme.ticket

/*
 * The building blocks of a brewery label: inks that go with a surface, a double-ruled frame, a spec
 * grid, a ticket button and a section title framed by engraved hops.
 */

/** The inks that stay readable on one kind of surface. */
@Immutable
data class LabelInk(val strong: Color, val soft: Color, val accent: Color, val rule: Color) {
    companion object {
        val OnSlate = LabelInk(
            strong = BrewPalette.Foam,
            soft = BrewPalette.FoamMuted,
            accent = BrewPalette.CopperLight,
            rule = BrewPalette.EngravingOnDark,
        )

        val OnParchment = LabelInk(
            strong = BrewPalette.Ink,
            soft = BrewPalette.InkMuted,
            accent = BrewPalette.CopperInk,
            rule = BrewPalette.EngravingOnLight,
        )

        /** On the lower canvas, which is ivory in the light theme and roasted brown in the dark one. */
        val onCanvas: LabelInk
            @Composable get() = LabelInk(
                strong = MaterialTheme.colorScheme.onBackground,
                soft = MaterialTheme.colorScheme.onSurfaceVariant,
                accent = MaterialTheme.colorScheme.primary,
                rule = if (LocalDarkTheme.current) BrewPalette.EngravingOnDark else BrewPalette.EngravingOnLight,
            )
    }
}

private val HEADING_RULE_WIDTH = 24.dp

/** Below this width per unit of font scale, the spec grid has a single column. */
private val TWO_COLUMNS_MIN_WIDTH = 160.dp

/** The double rule around a label: a firm outer line and a hairline just inside it. */
fun Modifier.labelFrame(rule: Color): Modifier = border(2.dp, rule, RoundedCornerShape(4.dp))
    .padding(4.dp)
    .border(1.dp, rule, RoundedCornerShape(2.dp))

/** A framed block of a label. */
@Composable
fun LabelFrame(ink: LabelInk, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .labelFrame(ink.rule),
        content = content,
    )
}

/**
 * Key values as the spec grid of a label, two per line: a micro-label, a poster figure and, under
 * it, where the value comes from. As on the spec plate, a value not computed shows a dash and says
 * it is to be completed, and each cell is read as one sentence.
 */
@Composable
fun LabelSpecGrid(cells: List<VitalCellModel>, ink: LabelInk, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = if (maxWidth / fontScale < TWO_COLUMNS_MIN_WIDTH) 1 else 2
        LabelFrame(ink) {
            cells.chunked(columns).forEachIndexed { line, group ->
                if (line > 0) HorizontalDivider(thickness = 1.dp, color = ink.rule)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    group.forEachIndexed { column, cell ->
                        if (column > 0) VerticalDivider(thickness = 1.dp, color = ink.rule)
                        SpecCell(
                            cell,
                            ink,
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecCell(cell: VitalCellModel, ink: LabelInk, modifier: Modifier) {
    val description = cellDescription(cell)
    Column(
        modifier
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(cell.label.uppercase(), style = MaterialTheme.typography.overline, color = ink.accent, maxLines = 1)
        // One line: a range shrinks to fit its cell rather than wrapping.
        val figure = MaterialTheme.typography.posterFigure
        BasicText(
            cell.value ?: stringResource(R.string.vital_not_set),
            style = figure.copy(color = ink.strong, textAlign = TextAlign.Center),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = figure.fontSize, stepSize = 0.5.sp),
        )
        Text(
            cell.basis ?: if (cell.value == null) stringResource(R.string.vital_missing) else "",
            style = MaterialTheme.typography.labelSmall,
            color = ink.soft,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The main action, shaped as a ticket with cut corners. Its words keep their own case: they are
 * read as typed. On a light surface, a slate edge parts it from the paper.
 */
@Composable
fun TicketButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        shape = LabelShapes.ticket,
        colors = ButtonDefaults.buttonColors(containerColor = BrewPalette.CopperLight, contentColor = BrewPalette.Ink),
        border = if (onDark) null else BorderStroke(2.dp, BrewPalette.Ink),
        contentPadding = PaddingValues(horizontal = Spacing.xl, vertical = Spacing.m),
        modifier = modifier.heightIn(min = 56.dp),
        content = content,
    )
}

@Composable
fun TicketButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, onDark: Boolean = false) {
    TicketButton(onClick, modifier, onDark) {
        Text(label, style = MaterialTheme.typography.ticket, textAlign = TextAlign.Center)
    }
}

/**
 * A section title framed by two engraved hops and rules, beside the words and never under them.
 * The title keeps its own case.
 */
@Composable
fun EngravedHeading(title: String, modifier: Modifier = Modifier, ink: LabelInk = LabelInk.onCanvas) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        HorizontalDivider(Modifier.width(HEADING_RULE_WIDTH), thickness = 2.dp, color = ink.rule)
        EngravedHop(ink.rule, size = 26.dp, weight = 2.4f)
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = ink.strong,
            textAlign = TextAlign.Center,
            // The title takes all the room left by the two equal sides, so that it stays centred.
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        EngravedHop(ink.rule, size = 26.dp, weight = 2.4f)
        HorizontalDivider(Modifier.width(HEADING_RULE_WIDTH), thickness = 2.dp, color = ink.rule)
    }
}
