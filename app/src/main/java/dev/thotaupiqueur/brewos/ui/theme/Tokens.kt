package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thotaupiqueur.brewos.R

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

/** Custom silhouettes, apart from [BrewOsShapes]: those of a printed label and of the tab bar. */
object LabelShapes {
    /** A ticket with cut corners: the main actions and the chosen tab. */
    val ticket = CutCornerShape(12.dp)

    /** The slate tab bar rises from the bottom edge with large rounded corners. */
    val tabBar = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

/**
 * Barlow Condensed, the display face of BrewOS, under the SIL Open Font License 1.1
 * (assets/licenses/barlow-condensed-OFL.txt). Body text keeps the system face, easier to read.
 */
val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
)

private fun TextStyle.poster(weight: FontWeight, size: Int, line: Int) =
    copy(fontFamily = BarlowCondensed, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = 0.sp)

/**
 * A poster hierarchy: heavy condensed headings, larger than the Material sizes because a condensed
 * face looks smaller, and semi-bold section titles.
 */
val BrewOsTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.poster(FontWeight.ExtraBold, 64, 66),
        displayMedium = base.displayMedium.poster(FontWeight.ExtraBold, 52, 54),
        displaySmall = base.displaySmall.poster(FontWeight.ExtraBold, 44, 46),
        headlineLarge = base.headlineLarge.poster(FontWeight.ExtraBold, 40, 42),
        headlineMedium = base.headlineMedium.poster(FontWeight.ExtraBold, 34, 38),
        headlineSmall = base.headlineSmall.poster(FontWeight.Bold, 28, 32),
        titleLarge = base.titleLarge.poster(FontWeight.SemiBold, 25, 30),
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
    get() = labelMedium.copy(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 1.6.sp,
    )

/** A key figure of a spec plate (ABV, IBU, EBC): large, bold, with aligned digits. */
val Typography.specFigure: TextStyle
    get() = titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR_NUMBERS)

/** The big number of a label spec grid, far above its micro-label. */
val Typography.posterFigure: TextStyle
    get() = headlineMedium.copy(fontFeatureSettings = TABULAR_NUMBERS)

/** The words of a ticket button: condensed, in their own case. */
val Typography.ticket: TextStyle
    get() = titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 24.sp, letterSpacing = 0.4.sp)

/** The name of a tab, under its icon. */
val Typography.tabLabel: TextStyle
    get() = labelLarge.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.4.sp)
