package dev.thotaupiqueur.brewos.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thotaupiqueur.brewos.brew.BrewingServices
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.sound.LocalSounds
import dev.thotaupiqueur.brewos.sound.SoundPlayer
import dev.thotaupiqueur.brewos.ui.navigation.BrewOsNavHost
import dev.thotaupiqueur.brewos.ui.setup.SetupFlow
import dev.thotaupiqueur.brewos.ui.theme.BrewOsTheme
import dev.thotaupiqueur.brewos.ui.theme.isDark

@Composable
fun BrewOsApp(
    profileStore: ProfileStore,
    recipeStore: RecipeStore,
    catalogStore: CatalogStore,
    brewing: BrewingServices,
    sounds: SoundPlayer = SoundPlayer.None,
) {
    val state by profileStore.state.collectAsStateWithLifecycle()
    val appearance = (state as? ProfileState.Ready)?.profile?.appearance ?: AppearancePreference.SYSTEM
    val darkTheme = appearance.isDark(isSystemInDarkTheme())
    val slateBars = remember { SlateBars() }
    SystemBarsEffect(darkTheme, slateBars)

    BrewOsTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalSounds provides sounds, LocalSlateBars provides slateBars) {
        Surface {
            when (val current = state) {
                ProfileState.Loading -> LaunchScreen()
                ProfileState.LoadFailed -> LaunchScreen(onRetry = { profileStore.load() })
                is ProfileState.Ready -> if (current.profile.setupPending) {
                    SetupFlow(profileStore, brewing)
                } else {
                    BrewOsNavHost(profileStore, current, recipeStore, catalogStore, brewing)
                }
            }
        }
        }
    }
}

/**
 * Keeps the system bar icons readable when the chosen appearance differs from the system one, and
 * turns them light over a slate surface.
 */
@Composable
private fun SystemBarsEffect(darkTheme: Boolean, slate: SlateBars) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val statusOnSlate = slate.statusBar
    val navigationOnSlate = slate.navigationBar
    SideEffect {
        fun style(onSlate: Boolean) = if (onSlate) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
        }
        activity.enableEdgeToEdge(statusBarStyle = style(statusOnSlate), navigationBarStyle = style(navigationOnSlate))
    }
}
