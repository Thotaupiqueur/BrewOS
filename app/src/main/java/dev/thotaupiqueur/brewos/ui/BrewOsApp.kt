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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thotaupiqueur.brewos.brew.BrewingServices
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.share.SharedImportStore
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
    sharedImport: SharedImportStore,
    sounds: SoundPlayer = SoundPlayer.None,
) {
    val state by profileStore.state.collectAsStateWithLifecycle()
    val appearance = (state as? ProfileState.Ready)?.profile?.appearance ?: AppearancePreference.SYSTEM
    val darkTheme = appearance.isDark(isSystemInDarkTheme())
    SystemBarsEffect(darkTheme)

    BrewOsTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalSounds provides sounds) {
        Surface {
            when (val current = state) {
                ProfileState.Loading -> LaunchScreen()
                ProfileState.LoadFailed -> LaunchScreen(onRetry = { profileStore.load() })
                is ProfileState.Ready -> if (current.profile.setupPending) {
                    SetupFlow(profileStore, brewing)
                } else {
                    BrewOsNavHost(profileStore, current, recipeStore, catalogStore, brewing, sharedImport)
                }
            }
        }
        }
    }
}

/** Keeps the system bar icons readable when the chosen appearance differs from the system one. */
@Composable
private fun SystemBarsEffect(darkTheme: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    SideEffect {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
