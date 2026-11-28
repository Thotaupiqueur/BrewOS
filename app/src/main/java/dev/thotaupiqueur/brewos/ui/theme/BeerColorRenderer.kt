package dev.thotaupiqueur.brewos.ui.theme

import androidx.compose.ui.graphics.Color
import dev.thotaupiqueur.brewos.core.units.BeerColor
import kotlin.math.roundToInt

/**
 * VISUAL estimate of a beer colour: linear interpolation in an SRM to sRGB table, copied from the
 * iOS reference, which cites no source for it. It is never a measurement. Values outside the table
 * take the colour of its nearest end.
 */
object BeerColorRenderer {
    private class Stop(val srm: Double, val red: Int, val green: Int, val blue: Int)

    private val stops = listOf(
        Stop(2.0, 248, 247, 83), Stop(3.0, 246, 245, 19),
        Stop(4.0, 236, 230, 26), Stop(6.0, 213, 188, 38),
        Stop(8.0, 191, 146, 59), Stop(10.0, 191, 129, 58),
        Stop(13.0, 188, 103, 51), Stop(17.0, 141, 76, 50),
        Stop(20.0, 93, 52, 26), Stop(24.0, 38, 23, 22),
        Stop(30.0, 15, 11, 10), Stop(40.0, 8, 7, 7),
    )

    fun color(beerColor: BeerColor): Color {
        require(beerColor.ebc.isFinite()) { "Cannot render a non-finite beer colour." }
        val srm = beerColor.srm.coerceIn(stops.first().srm, stops.last().srm)
        val upper = stops.indexOfFirst { srm <= it.srm }.coerceAtLeast(1)
        val a = stops[upper - 1]
        val b = stops[upper]
        val fraction = (srm - a.srm) / (b.srm - a.srm)
        fun mix(from: Int, to: Int) = (from + (to - from) * fraction).roundToInt()
        return Color(mix(a.red, b.red), mix(a.green, b.green), mix(a.blue, b.blue))
    }
}
