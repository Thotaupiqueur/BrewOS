package dev.thotaupiqueur.brewos.ui.theme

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
}

/** OpenType feature giving every digit the same width, so that values stay aligned. */
const val TABULAR_NUMBERS = "tnum"

/** Style of any measured or computed value. */
val Typography.measurement: TextStyle
    get() = bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR_NUMBERS)
