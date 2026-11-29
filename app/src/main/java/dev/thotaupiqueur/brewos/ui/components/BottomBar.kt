package dev.thotaupiqueur.brewos.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

/** Smallest size of a tab name, before the system font scale applies. */
private val MIN_TAB_LABEL_SIZE = 9.sp

data class BottomTab<T>(val key: T, val label: String, @DrawableRes val icon: Int)

/** The Material 3 navigation bar of the sections. */
@Composable
fun <T> BottomBar(tabs: List<BottomTab<T>>, selected: T?, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(modifier) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = tab.key == selected,
                onClick = { onSelect(tab.key) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = {
                    // One line: with large fonts, the name shrinks to fit rather than breaking mid-word.
                    val style = MaterialTheme.typography.labelMedium
                    val color = LocalContentColor.current
                    BasicText(
                        tab.label,
                        style = style.copy(textAlign = TextAlign.Center),
                        color = { color },
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = MIN_TAB_LABEL_SIZE,
                            maxFontSize = style.fontSize,
                            stepSize = 0.5.sp,
                        ),
                    )
                },
            )
        }
    }
}
