package dev.thotaupiqueur.brewos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.ui.BrewOsApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as BrewOsApplication).container
        // The profile holds the chosen appearance: waiting for it avoids a flash of the wrong theme.
        // A failed loading also releases the splash screen, so that the retry button can be reached.
        splashScreen.setKeepOnScreenCondition { container.profileStore.state.value is ProfileState.Loading }
        setContent {
            BrewOsApp(
                container.profileStore,
                container.recipeStore,
                container.catalogStore,
                container.brewing,
                container.sounds,
            )
        }
    }
}
