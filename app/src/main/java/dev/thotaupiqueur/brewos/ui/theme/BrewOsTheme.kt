package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.domain.profile.AppearancePreference

/** Whether the BrewOS theme in use is dark: fixed colours, such as badges, follow it. */
val LocalDarkTheme = staticCompositionLocalOf { false }

fun AppearancePreference.isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
    AppearancePreference.SYSTEM -> systemInDarkTheme
    AppearancePreference.LIGHT -> false
    AppearancePreference.DARK -> true
}

/**
 * BrewOS theme. With a [beerColor], the accent follows the colour of that beer; without one, it is
 * the BrewOS amber. The wallpaper-based Material You colours are deliberately not used.
 */
@Composable
fun BrewOsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    beerColor: BeerColor? = null,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(darkTheme, beerColor) { brewOsColorScheme(beerColor, darkTheme) }
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = BrewOsShapes,
            typography = BrewOsTypography,
            content = content,
        )
    }
}

@Composable
private fun ThemeSample(darkTheme: Boolean, beerColor: BeerColor?, label: String) {
    BrewOsTheme(darkTheme = darkTheme, beerColor = beerColor) {
        Surface {
            Column(Modifier.padding(Spacing.l)) {
                Text(label, color = MaterialTheme.colorScheme.primary)
                Button(onClick = {}) { Text(label) }
            }
        }
    }
}

// Android Studio previews only: none of this appears in the application.
@Preview
@Composable
private fun AmberPreview() = ThemeSample(darkTheme = false, beerColor = null, label = "Amber")

@Preview
@Composable
private fun PaleBeerPreview() = ThemeSample(darkTheme = false, beerColor = BeerColor.ebc(6.0), label = "6 EBC")

@Preview
@Composable
private fun DarkBeerPreview() = ThemeSample(darkTheme = true, beerColor = BeerColor.ebc(70.0), label = "70 EBC")
