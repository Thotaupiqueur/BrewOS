package dev.thotaupiqueur.brewos.core.units

/** Beer colour, stored in EBC. */
@ConsistentCopyVisibility
data class BeerColor private constructor(val ebc: Double) : Comparable<BeerColor> {
    val srm: Double get() = ebc / EBC_PER_SRM
    val lovibond: Double get() = (srm + LOVIBOND_OFFSET) / SRM_PER_LOVIBOND

    override fun compareTo(other: BeerColor): Int = ebc.compareTo(other.ebc)

    companion object {
        const val EBC_PER_SRM = 1.97

        // Daniels relation: SRM = 1.3546 * Lovibond - 0.76.
        private const val SRM_PER_LOVIBOND = 1.3546
        private const val LOVIBOND_OFFSET = 0.76

        fun ebc(value: Double) = BeerColor(value)
        fun srm(value: Double) = BeerColor(value * EBC_PER_SRM)
        fun lovibond(value: Double) = srm(SRM_PER_LOVIBOND * value - LOVIBOND_OFFSET)
    }
}
