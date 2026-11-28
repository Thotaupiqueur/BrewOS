package dev.thotaupiqueur.brewos.domain.equipment

import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import java.time.Instant

/*
 * The names of these enumeration values are stored: renaming one needs a migration.
 */

enum class BrewTechnique { BIAB, ALL_IN_ONE, INFUSION_SPARGE }

/** One characteristic of the brewing equipment. None has a default value. */
enum class EquipmentField(val label: String, val unit: String) {
    EFFICIENCY_PERCENT("Rendement jusqu'au fermenteur", "%"),
    EVAPORATION_LITERS_PER_HOUR("Évaporation", "L/h"),
    COOLING_SHRINKAGE_PERCENT("Retrait au refroidissement", "%"),
    KETTLE_LOSS_LITERS("Pertes en cuve d'ébullition", "L"),
    GRAIN_ABSORPTION_LITERS_PER_KG("Absorption des grains", "L/kg"),
    MASH_LOSS_LITERS("Pertes à l'empâtage", "L"),
    HOP_ABSORPTION_LITERS_PER_KG("Absorption des houblons", "L/kg"),
    FERMENTER_LOSS_LITERS("Pertes au fermenteur", "L"),
    KETTLE_USABLE_VOLUME_LITERS("Volume utilisable de la cuve", "L"),
    FERMENTER_USABLE_VOLUME_LITERS("Volume utilisable du fermenteur", "L"),
}

data class EquipmentProfile(
    val id: String,
    val name: String,
    val technique: BrewTechnique? = null,
    /** Only the characteristics that were filled in; each carries its origin, if one was given. */
    val values: Map<EquipmentField, SourcedValue> = emptyMap(),
    val updatedAt: Instant,
)
