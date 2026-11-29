package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Spacing scale on a 4 dp base. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** One corner for cards, fields and buttons; small marks are tighter, sheets and dialogs wider. */
val BrewOsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private fun TextStyle.semiBold() = copy(fontWeight = FontWeight.SemiBold)

/** The Material 3 scale in the system sans face; only the headings and labels are heavier. */
val BrewOsTypography: Typography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.semiBold(),
        headlineMedium = base.headlineMedium.semiBold(),
        headlineSmall = base.headlineSmall.semiBold(),
        titleLarge = base.titleLarge.semiBold(),
        titleMedium = base.titleMedium.semiBold(),
        titleSmall = base.titleSmall.semiBold(),
        labelLarge = base.labelLarge.semiBold(),
    )
}

/** OpenType feature giving every digit the same width, so that values stay aligned. */
const val TABULAR_NUMBERS = "tnum"

/** Style of any measured or computed value. */
val Typography.measurement: TextStyle
    get() = bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR_NUMBERS)

// Unused by the application: only the former label files still compile against these four styles,
// until their removal is authorised.

val Typography.overline: TextStyle
    get() = labelLarge

val Typography.specFigure: TextStyle
    get() = titleLarge.copy(fontFeatureSettings = TABULAR_NUMBERS)

val Typography.posterFigure: TextStyle
    get() = headlineSmall.copy(fontFeatureSettings = TABULAR_NUMBERS)

val Typography.ticket: TextStyle
    get() = titleMedium
