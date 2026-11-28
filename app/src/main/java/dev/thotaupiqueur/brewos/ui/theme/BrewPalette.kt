package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Fixed brand colours of BrewOS: roasted malt, copper and foam. They are used for the feature
 * surfaces (the hero of the home screen, the head of a recipe), identical in light and dark themes,
 * so that light text on them always keeps the same contrast. They are never a beer colour.
 */
object BrewPalette {
    val MaltDeep = Color(0xFF1F130B)
    val MaltRoast = Color(0xFF3A2314)
    val Copper = Color(0xFFC27C40)
    val CopperLight = Color(0xFFE8A96B)
    val Foam = Color(0xFFFFF4E2)
    val FoamMuted = Color(0xFFE6D5BC)
    val Hop = Color(0xFF9BBF5C)

    /** Background of a feature card: roasted malt, a little lighter at the top. */
    val maltGradient: Brush = Brush.verticalGradient(listOf(MaltRoast, MaltDeep))
}
