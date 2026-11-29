package dev.thotaupiqueur.brewos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Counts the slate surfaces lying under the system bars, so that their icons turn light. It is
 * counted rather than switched: during a transition, the screen that leaves is disposed after the
 * next one appears, and must not take the light icons away from it.
 */
@Stable
class SlateBars {
    private var underStatus by mutableIntStateOf(0)
    private var underNavigation by mutableIntStateOf(0)

    val statusBar: Boolean get() = underStatus > 0
    val navigationBar: Boolean get() = underNavigation > 0

    fun coverStatusBar(): () -> Unit {
        underStatus++
        return { underStatus-- }
    }

    fun coverNavigationBar(): () -> Unit {
        underNavigation++
        return { underNavigation-- }
    }
}

/** Without a provider, as in a component test, covering a bar changes nothing. */
val LocalSlateBars = staticCompositionLocalOf { SlateBars() }

/** To call from a screen that keeps a slate surface under the status bar. */
@Composable
fun SlateUnderStatusBar() {
    val bars = LocalSlateBars.current
    DisposableEffect(bars) {
        val uncover = bars.coverStatusBar()
        onDispose { uncover() }
    }
}

/** To call from a component that keeps a slate surface under the navigation bar. */
@Composable
fun SlateUnderNavigationBar() {
    val bars = LocalSlateBars.current
    DisposableEffect(bars) {
        val uncover = bars.coverNavigationBar()
        onDispose { uncover() }
    }
}
