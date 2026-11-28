package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Spacing scale on a 4 dp base. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Rounded corners: fields and buttons are small, cards medium, sheets large. */
val BrewOsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Material sizes with an editorial hierarchy: heavy, slightly tightened display titles, semi-bold
 * section titles.
 */
val BrewOsTypography: Typography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.25).sp),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** OpenType feature giving every digit the same width, so that values stay aligned. */
const val TABULAR_NUMBERS = "tnum"

/** Style of any measured or computed value. */
val Typography.measurement: TextStyle
    get() = bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR_NUMBERS)

/** Small spaced capitals over a title or a figure, as on a brewery spec sheet. */
val Typography.overline: TextStyle
    get() = labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)

/** A key figure of a spec plate (ABV, IBU, EBC): large, bold, with aligned digits. */
val Typography.specFigure: TextStyle
    get() = titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR_NUMBERS)
