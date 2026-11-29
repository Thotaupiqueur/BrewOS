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

/**
 * Neutral surfaces: warm stone in the light theme, dark slate in the dark one. The accent stays the
 * only strong colour. The darkest light container is bounded by the contrast of the amber.
 */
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
    background = Color(0xFFF7F5F2),
    containerLowest = Color(0xFFFFFFFF),
    containerLow = Color(0xFFFCFBF9),
    container = Color(0xFFF3F1ED),
    containerHigh = Color(0xFFF0EEE9),
    containerHighest = Color(0xFFEEEBE6),
    onSurface = Color(0xFF1C1B19),
    onSurfaceVariant = Color(0xFF4F4B45),
    outline = Color(0xFF79736B),
    outlineVariant = Color(0xFFDDD8D0),
)

private val DarkNeutrals = Neutrals(
    background = Color(0xFF111519),
    containerLowest = Color(0xFF0C0F12),
    containerLow = Color(0xFF181D23),
    container = Color(0xFF1C222A),
    containerHigh = Color(0xFF242B34),
    containerHighest = Color(0xFF2C343F),
    onSurface = Color(0xFFE8EAED),
    onSurfaceVariant = Color(0xFFBCC4CD),
    outline = Color(0xFF87919C),
    outlineVariant = Color(0xFF333C47),
)

/** Kind of reliability badge. A caution is told apart by its words too, never by colour alone. */
enum class BadgeTone {
    /** A document with a check date. */
    CHECKED,

    /** Entered or measured by the user. */
    USER,

    /** Indicative, or a document never checked. */
    CAUTION,
}

data class BadgeColors(val container: Color, val content: Color)

/** Fixed badge colours: they do not follow the beer accent, so that a caution keeps its look. */
fun badgeColors(tone: BadgeTone, dark: Boolean): BadgeColors = when (tone) {
    BadgeTone.CHECKED -> if (dark) {
        BadgeColors(Color(0xFF1B3A24), Color(0xFFA9E2B6))
    } else {
        BadgeColors(Color(0xFFDDF0E1), Color(0xFF1D5A2D))
    }
    BadgeTone.USER -> if (dark) {
        BadgeColors(DarkNeutrals.containerHighest, DarkNeutrals.onSurface)
    } else {
        BadgeColors(LightNeutrals.containerHighest, LightNeutrals.onSurface)
    }
    BadgeTone.CAUTION -> if (dark) {
        BadgeColors(Color(0xFF4A2D0B), Color(0xFFFFC98A))
    } else {
        BadgeColors(Color(0xFFFFE6C7), Color(0xFF853F00))
    }
}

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
