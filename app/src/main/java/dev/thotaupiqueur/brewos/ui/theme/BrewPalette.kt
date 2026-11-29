package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Fixed brand colours of BrewOS: roasted malt, copper and foam, and the deep slate of the cellar.
 * They are used for the feature surfaces (the hero of the home screen, the head of a recipe, the
 * profile), identical in light and dark themes, so that light text on them always keeps the same
 * contrast. They are never a beer colour.
 */
object BrewPalette {
    val MaltDeep = Color(0xFF1F130B)
    val MaltRoast = Color(0xFF3A2314)
    val Copper = Color(0xFFC27C40)
    val CopperLight = Color(0xFFE8A96B)
    val Foam = Color(0xFFFFF4E2)
    val FoamMuted = Color(0xFFE6D5BC)
    val Hop = Color(0xFF9BBF5C)

    /** Deep slate of the feature surfaces: the high-contrast counterpart of the warm paper surfaces. */
    val Cellar = Color(0xFF162136)
    val CellarRaised = Color(0xFF223049)

    /** Fine engraved lines drawn on the cellar surfaces; decorative only. */
    val CellarLine = Color(0xFF3C4A5E)

    /** Warm parchment of the label blocks, the same in both themes, with its dark inks. */
    val Parchment = Color(0xFFF0E1C2)
    val Ink = Color(0xFF162136)
    val InkMuted = Color(0xFF4A4640)
    val CopperInk = Color(0xFF7C4310)

    /**
     * Engravings that frame a block on purpose: clearly visible, unlike [CellarLine]. They are drawn
     * beside the text, never under it.
     */
    val EngravingOnDark = Color(0xFFC9A36C)
    val EngravingOnLight = Color(0xFF8A6330)

    /** Background of a feature card: roasted malt, a little lighter at the top. */
    val maltGradient: Brush = Brush.verticalGradient(listOf(MaltRoast, MaltDeep))

    /** Background of a feature surface: slate, a little lighter at the top. */
    val cellarGradient: Brush = Brush.verticalGradient(listOf(CellarRaised, Cellar))
}
