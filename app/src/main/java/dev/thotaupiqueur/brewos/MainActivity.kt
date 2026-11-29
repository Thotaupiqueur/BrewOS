package dev.thotaupiqueur.brewos

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.share.IncomingFile
import dev.thotaupiqueur.brewos.share.incomingFile
import dev.thotaupiqueur.brewos.ui.BrewOsApp
import dev.thotaupiqueur.brewos.ui.brew.readText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A recreated activity must not read its first file again.
        if (savedInstanceState == null) receive(intent)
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
                container.sharedImport,
                container.sounds,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }

    /** Reads a recipe file opened or shared by another application. Nothing is imported yet. */
    private fun receive(intent: Intent) {
        // Reopened from the recent applications, an activity gets its first intent again.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val imports = (application as BrewOsApplication).container.sharedImport
        when (val file = incomingFile(intent)) {
            null -> Unit
            IncomingFile.Unsupported -> imports.reject()
            is IncomingFile.Readable -> {
                val context = applicationContext
                imports.open { withContext(Dispatchers.IO) { readText(context, file.uri) } }
            }
        }
    }
}
