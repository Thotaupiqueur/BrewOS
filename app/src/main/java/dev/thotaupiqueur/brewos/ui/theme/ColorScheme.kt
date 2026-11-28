package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import dev.thotaupiqueur.brewos.core.units.BeerColor

/** Minimum contrast of normal text (WCAG 2.1, level AA). */
internal const val MIN_TEXT_CONTRAST = 4.5f

internal fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance() + 0.05f
    val b = second.luminance() + 0.05f
    return if (a > b) a / b else b / a
}

/** Amber accent of the iOS reference, used when no beer colour applies. */
private val AmberLight = Color(0xFF9A5B14)
private val AmberDark = Color(0xFFE0A04A)

/** Neutral surfaces: the accent, taken from the beer, is the only strong colour. */
private class Neutrals(
    val background: Color,
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
) {
    val all = listOf(background, containerLowest, containerLow, container, containerHigh, containerHighest)
}

private val LightNeutrals = Neutrals(
    background = Color(0xFFF7F7F9),
    containerLowest = Color(0xFFFFFFFF),
    containerLow = Color(0xFFF5F5F7),
    container = Color(0xFFF2F2F5),
    containerHigh = Color(0xFFEEEEF2),
    containerHighest = Color(0xFFEBEBF0),
    onSurface = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF48484A),
    outline = Color(0xFF6C6C70),
    outlineVariant = Color(0xFFC6C6C8),
)

private val DarkNeutrals = Neutrals(
    background = Color(0xFF111113),
    containerLowest = Color(0xFF0B0B0C),
    containerLow = Color(0xFF19191B),
    container = Color(0xFF1C1C1E),
    containerHigh = Color(0xFF252527),
    containerHighest = Color(0xFF2C2C2E),
    onSurface = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFFC7C7CC),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFF38383A),
)

/**
 * The accent of a theme. A beer colour is darkened (light theme) or lightened (dark theme) just
 * enough to stay readable as text on every surface: very pale and very dark beers move the most.
 */
internal fun accentColor(beerColor: BeerColor?, dark: Boolean): Color {
    if (beerColor == null) return if (dark) AmberDark else AmberLight
    val surfaces = (if (dark) DarkNeutrals else LightNeutrals).all
    val base = BeerColorRenderer.color(beerColor)
    val limit = if (dark) Color.White else Color.Black
    return (0..100).asSequence()
        .map { lerp(base, limit, it / 100f) }
        .first { candidate -> surfaces.all { contrastRatio(candidate, it) >= MIN_TEXT_CONTRAST } }
}

private fun onColor(color: Color): Color =
    if (contrastRatio(Color.White, color) >= contrastRatio(Color.Black, color)) Color.White else Color.Black

/** Every accent and surface role is set, so that no default Material colour shows through. */
fun brewOsColorScheme(beerColor: BeerColor?, dark: Boolean): ColorScheme {
    val neutrals = if (dark) DarkNeutrals else LightNeutrals
    val accent = accentColor(beerColor, dark)
    val onAccent = onColor(accent)
    val accentContainer = lerp(neutrals.background, accent, 0.16f)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = neutrals.onSurface,
        inversePrimary = accentColor(beerColor, !dark),
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = accentContainer,
        onSecondaryContainer = neutrals.onSurface,
        tertiary = accent,
        onTertiary = onAccent,
        tertiaryContainer = accentContainer,
        onTertiaryContainer = neutrals.onSurface,
        background = neutrals.background,
        onBackground = neutrals.onSurface,
        surface = neutrals.background,
        onSurface = neutrals.onSurface,
        surfaceVariant = neutrals.containerHighest,
        onSurfaceVariant = neutrals.onSurfaceVariant,
        surfaceTint = accent,
        inverseSurface = if (dark) LightNeutrals.background else DarkNeutrals.container,
        inverseOnSurface = if (dark) LightNeutrals.onSurface else DarkNeutrals.onSurface,
        surfaceDim = if (dark) neutrals.background else neutrals.containerHighest,
        surfaceBright = if (dark) neutrals.containerHighest else neutrals.containerLowest,
        surfaceContainerLowest = neutrals.containerLowest,
        surfaceContainerLow = neutrals.containerLow,
        surfaceContainer = neutrals.container,
        surfaceContainerHigh = neutrals.containerHigh,
        surfaceContainerHighest = neutrals.containerHighest,
        outline = neutrals.outline,
        outlineVariant = neutrals.outlineVariant,
    )
}
