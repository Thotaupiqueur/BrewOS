package dev.thotaupiqueur.brewos.core.water

/*
 * The names of these enumeration values are stored: renaming one needs a migration.
 */

enum class WaterIon(val label: String) {
    CALCIUM("Calcium"),
    MAGNESIUM("Magnésium"),
    SODIUM("Sodium"),
    SULFATE("Sulfates"),
    CHLORIDE("Chlorures"),
    BICARBONATE("Bicarbonates"),
}

// Abridged standard atomic weights (CIAAW), in grams per mole.
private const val HYDROGEN = 1.0080
private const val CARBON = 12.011
private const val OXYGEN = 15.999
private const val SODIUM = 22.990
private const val MAGNESIUM = 24.305
private const val SULFUR = 32.06
private const val CHLORINE = 35.45
private const val CALCIUM = 40.078

private const val WATER = 2 * HYDROGEN + OXYGEN
private const val SULFATE = SULFUR + 4 * OXYGEN
private const val BICARBONATE = HYDROGEN + CARBON + 3 * OXYGEN

/**
 * A brewing salt in one precise chemical form. Anhydrous and hydrated forms are different
 * products: never use one for the other.
 */
enum class Salt(
    val label: String,
    val formula: String,
    val gramsPerMole: Double,
    /** Grams of each ion released by one mole of the salt. */
    private val ionGramsPerMole: Map<WaterIon, Double>,
) {
    GYPSUM(
        "Sulfate de calcium dihydraté (gypse)", "CaSO₄·2H₂O",
        CALCIUM + SULFATE + 2 * WATER,
        mapOf(WaterIon.CALCIUM to CALCIUM, WaterIon.SULFATE to SULFATE),
    ),
    CALCIUM_CHLORIDE_DIHYDRATE(
        "Chlorure de calcium dihydraté", "CaCl₂·2H₂O",
        CALCIUM + 2 * CHLORINE + 2 * WATER,
        mapOf(WaterIon.CALCIUM to CALCIUM, WaterIon.CHLORIDE to 2 * CHLORINE),
    ),
    CALCIUM_CHLORIDE_ANHYDROUS(
        "Chlorure de calcium anhydre", "CaCl₂",
        CALCIUM + 2 * CHLORINE,
        mapOf(WaterIon.CALCIUM to CALCIUM, WaterIon.CHLORIDE to 2 * CHLORINE),
    ),
    EPSOM(
        "Sulfate de magnésium heptahydraté (sel d'Epsom)", "MgSO₄·7H₂O",
        MAGNESIUM + SULFATE + 7 * WATER,
        mapOf(WaterIon.MAGNESIUM to MAGNESIUM, WaterIon.SULFATE to SULFATE),
    ),
    SODIUM_CHLORIDE(
        "Chlorure de sodium", "NaCl",
        SODIUM + CHLORINE,
        mapOf(WaterIon.SODIUM to SODIUM, WaterIon.CHLORIDE to CHLORINE),
    ),
    SODIUM_BICARBONATE(
        "Bicarbonate de sodium", "NaHCO₃",
        SODIUM + BICARBONATE,
        mapOf(WaterIon.SODIUM to SODIUM, WaterIon.BICARBONATE to BICARBONATE),
    ),
    ;

    /** Milligrams per litre of each ion brought by one gram of salt in one litre. */
    val ionMilligramsPerGram: Map<WaterIon, Double>
        get() = ionGramsPerMole.mapValues { (_, grams) -> grams / gramsPerMole * 1000 }
}
