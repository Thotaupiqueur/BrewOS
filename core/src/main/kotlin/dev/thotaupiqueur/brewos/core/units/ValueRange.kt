package dev.thotaupiqueur.brewos.core.units

/**
 * Range whose bounds may each be absent ("at least 80.5", "at most 4.5"). A single value has
 * `min == max`. A bound is never to be used as if it were an actual value.
 */
data class ValueRange(val min: Double? = null, val max: Double? = null) {
    /** At least one bound, only finite bounds, and `min <= max` when both are present. */
    val isValid: Boolean
        get() {
            if (min == null && max == null) return false
            if (listOfNotNull(min, max).any { !it.isFinite() }) return false
            return min == null || max == null || min <= max
        }

    /** True when the range is valid and the finite [value] respects every present bound. */
    operator fun contains(value: Double): Boolean =
        isValid && value.isFinite() && (min == null || value >= min) && (max == null || value <= max)

    companion object {
        fun exactly(value: Double) = ValueRange(value, value)
    }
}
