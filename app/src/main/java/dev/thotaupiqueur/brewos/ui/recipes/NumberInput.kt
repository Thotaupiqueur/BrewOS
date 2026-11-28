package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import java.math.BigDecimal

/** Numbers typed in a form. A prefilled number keeps every decimal: editing never rounds. */
internal object NumberInput {
    private val PLAIN_NUMBER = Regex("-?(\\d+([.,]\\d*)?|[.,]\\d+)")

    /** Null for anything but a plain decimal number, with a comma or a point. */
    fun parse(text: String): Double? = text.trim()
        .takeIf(PLAIN_NUMBER::matches)
        ?.replace(',', '.')
        ?.toDoubleOrNull()
        ?.takeIf { it.isFinite() }

    fun text(value: Double?): String = value?.let { plain(it).replace('.', ',') }.orEmpty()

    /** Specific gravity keeps its point and at least three decimals, as brewers write it. */
    fun gravityText(value: Double?): String {
        if (value == null) return ""
        val number = BigDecimal(plain(value))
        return (if (number.scale() < 3) number.setScale(3) else number).toPlainString()
    }

    private fun plain(value: Double) = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}

/** The accepted values of a field: limits against typing mistakes, not brewing advice. */
internal data class NumberRule(
    val min: Double,
    val max: Double,
    val unit: String = "",
    val wholeNumber: Boolean = false,
    val excludesMin: Boolean = false,
    val isGravity: Boolean = false,
) {
    /** Why [text] is refused, in French, or null. A blank field is always accepted. */
    fun problem(text: String): String? {
        if (text.isBlank()) return null
        val value = NumberInput.parse(text) ?: return "Ce n'est pas un nombre."
        if (value < min || value > max || (excludesMin && value == min)) {
            val formatter = QuantityFormatter()
            fun bound(number: Double) =
                if (isGravity) NumberInput.gravityText(number) else formatter.number(number, maxDecimals = 3)
            val suffix = if (unit.isEmpty()) "." else " $unit."
            val range = if (excludesMin) {
                "supérieure à ${bound(min)} et au plus égale à ${bound(max)}"
            } else {
                "entre ${bound(min)} et ${bound(max)}"
            }
            return "Valeur attendue $range$suffix"
        }
        if (wholeNumber && value % 1 != 0.0) return "Saisissez un nombre entier."
        return null
    }
}
