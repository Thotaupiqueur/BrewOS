package dev.thotaupiqueur.brewos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.thotaupiqueur.brewos.ui.BrewOsApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as BrewOsApplication).container
        setContent {
            BrewOsApp(
                container.profileStore,
                container.recipeStore,
                container.catalogStore,
                container.brewing,
            )
        }
    }
}
