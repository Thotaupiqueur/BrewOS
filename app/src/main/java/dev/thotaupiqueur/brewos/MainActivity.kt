package dev.thotaupiqueur.brewos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.thotaupiqueur.brewos.ui.LaunchScreen
import dev.thotaupiqueur.brewos.ui.theme.BrewOsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BrewOsTheme {
                LaunchScreen()
            }
        }
    }
}
