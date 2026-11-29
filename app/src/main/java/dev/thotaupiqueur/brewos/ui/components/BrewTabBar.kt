package dev.thotaupiqueur.brewos.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thotaupiqueur.brewos.ui.SlateUnderNavigationBar
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.LabelShapes
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.tabLabel

/** Smallest size of a tab name, before the system font scale applies. */
private val MIN_TAB_LABEL_SIZE = 9.sp

data class BrewTab<T>(val key: T, val label: String, @DrawableRes val icon: Int)

/**
 * The tab bar of BrewOS: a slate band with rounded shoulders, in both themes. The chosen tab is a
 * foam ticket with cut corners; it is also exposed as selected, so that it never rests on colour.
 */
@Composable
fun <T> BrewTabBar(tabs: List<BrewTab<T>>, selected: T?, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    SlateUnderNavigationBar()
    Surface(
        color = BrewPalette.Cellar,
        contentColor = BrewPalette.Foam,
        shape = LabelShapes.tabBar,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(Spacing.s)
                .height(IntrinsicSize.Min)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            tabs.forEach { tab ->
                val chosen = tab.key == selected
                val content = if (chosen) BrewPalette.Ink else BrewPalette.FoamMuted
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 60.dp)
                        .background(if (chosen) BrewPalette.Foam else Color.Transparent, LabelShapes.ticket)
                        .selectable(selected = chosen, role = Role.Tab, onClick = { onSelect(tab.key) })
                        .padding(horizontal = Spacing.xs, vertical = Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(painterResource(tab.icon), contentDescription = null, tint = content)
                    // One line: with large fonts, the name shrinks to fit rather than breaking mid-word.
                    val style = MaterialTheme.typography.tabLabel
                    BasicText(
                        tab.label,
                        style = style.copy(color = content, textAlign = TextAlign.Center),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = MIN_TAB_LABEL_SIZE,
                            maxFontSize = style.fontSize,
                            stepSize = 0.5.sp,
                        ),
                    )
                }
            }
        }
    }
}
