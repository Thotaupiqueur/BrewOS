package dev.thotaupiqueur.brewos.ui.brew

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.equipment.BrewTechnique
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.ui.recipes.NumberInput
import dev.thotaupiqueur.brewos.ui.recipes.NumberRule
import java.time.Instant

private val POSITIVE_VALUE = NumberRule(0.0, 100_000.0)
private val PERCENT_VALUE = NumberRule(0.0, 100.0, "%")
private val CONCENTRATION = NumberRule(0.0, 100_000.0, "mg/L")
private val PH_VALUE = NumberRule(0.0, 14.0)

/** One equipment characteristic being typed. */
data class ValueEntry(
    val value: String = "",
    val citation: String = "",
    val reliability: Reliability = Reliability.USER_ENTERED,
)

data class EquipmentDraft(
    val id: String,
    val name: String = "",
    val technique: BrewTechnique? = null,
    private val entries: Map<EquipmentField, ValueEntry> = emptyMap(),
    private val original: Map<EquipmentField, SourcedValue> = emptyMap(),
) {
    fun entry(field: EquipmentField): ValueEntry = entries[field] ?: ValueEntry()

    /**
     * Changes one entry. When the number of a stored value changes, its stored origin is cleared: it
     * described the previous number.
     */
    fun withValue(field: EquipmentField, change: (ValueEntry) -> ValueEntry): EquipmentDraft {
        val before = entry(field)
        var after = change(before)
        val storedTitle = original[field]?.source?.title
        if (after.value != before.value && after.citation == before.citation && before.citation == storedTitle) {
            after = after.copy(citation = "")
        }
        return copy(entries = entries + (field to after))
    }

    /** Nothing was entered: such a draft describes no equipment. */
    val isBlank: Boolean
        get() = name.isBlank() && technique == null && entries.values.all { it.value.isBlank() }

    fun errors(): List<String> = buildList {
        if (name.isBlank()) add("Le nom est obligatoire.")
        EquipmentField.entries.forEach { field ->
            val rule = if (field.unit == "%") PERCENT_VALUE else POSITIVE_VALUE
            rule.problem(entry(field).value)?.let { add("${field.label} : $it") }
        }
    }

    fun toProfile(now: Instant): EquipmentProfile? {
        if (errors().isNotEmpty()) return null
        val values = EquipmentField.entries.mapNotNull { field ->
            val entry = entry(field)
            val number = NumberInput.parse(entry.value) ?: return@mapNotNull null
            val stored = original[field]
            // An untouched value keeps every detail of its origin.
            val value = if (stored != null && entryOf(stored) == entry) {
                stored
            } else {
                SourcedValue(number, typedSource(entry.citation, entry.reliability))
            }
            field to value
        }.toMap()
        return EquipmentProfile(id, name.trim(), technique, values, now)
    }

    companion object {
        fun new(id: String) = EquipmentDraft(id)

        fun of(profile: EquipmentProfile) = EquipmentDraft(
            id = profile.id,
            name = profile.name,
            technique = profile.technique,
            entries = profile.values.mapValues { entryOf(it.value) },
            original = profile.values,
        )

        private fun entryOf(value: SourcedValue) = ValueEntry(
            NumberInput.text(value.value),
            value.source?.title.orEmpty(),
            value.source?.reliability ?: Reliability.USER_ENTERED,
        )
    }
}

private fun typedSource(citation: String, reliability: Reliability): DataSource? =
    citation.trim().takeIf { it.isNotEmpty() }?.let { DataSource(it, reliability) }

/** A water analysis being typed. A blank field stays unknown. */
data class WaterDraft(
    val id: String,
    val name: String = "",
    val commune: String = "",
    val district: String = "",
    /** Origin of the values typed or changed in this form. */
    val citation: String = "",
    val ions: Map<WaterIon, String> = emptyMap(),
    val alkalinity: String = "",
    val hardness: String = "",
    val ph: String = "",
    val original: WaterProfile? = null,
) {
    fun withIon(ion: WaterIon, text: String) = copy(ions = ions + (ion to text))

    fun errors(): List<String> = buildList {
        if (name.isBlank()) add("Le nom est obligatoire.")
        fun check(label: String, text: String, rule: NumberRule) {
            rule.problem(text)?.let { add("$label : $it") }
        }
        WaterIon.entries.forEach { check(it.label, ions[it].orEmpty(), CONCENTRATION) }
        check("TAC", alkalinity, POSITIVE_VALUE)
        check("Dureté", hardness, POSITIVE_VALUE)
        check("pH", ph, PH_VALUE)
    }

    fun toProfile(): WaterProfile? {
        if (errors().isNotEmpty()) return null
        fun value(text: String, stored: SourcedValue?): SourcedValue? {
            val number = NumberInput.parse(text) ?: return null
            if (stored != null && NumberInput.text(stored.value) == text) return stored
            return SourcedValue(number, typedSource(citation, Reliability.USER_ENTERED))
        }
        val base = original ?: WaterProfile(id, name)
        return base.copy(
            id = id,
            name = name.trim(),
            commune = commune.trim().ifEmpty { null },
            district = district.trim().ifEmpty { null },
            ions = WaterIon.entries.mapNotNull { ion ->
                value(ions[ion].orEmpty(), original?.ions?.get(ion))?.let { ion to it }
            }.toMap(),
            alkalinityFrenchDegrees = value(alkalinity, original?.alkalinityFrenchDegrees),
            totalHardnessFrenchDegrees = value(hardness, original?.totalHardnessFrenchDegrees),
            ph = value(ph, original?.ph),
        )
    }

    companion object {
        fun new(id: String) = WaterDraft(id)

        fun of(profile: WaterProfile) = WaterDraft(
            id = profile.id,
            name = profile.name,
            commune = profile.commune.orEmpty(),
            district = profile.district.orEmpty(),
            ions = profile.ions.mapValues { NumberInput.text(it.value.value) },
            alkalinity = NumberInput.text(profile.alkalinityFrenchDegrees?.value),
            hardness = NumberInput.text(profile.totalHardnessFrenchDegrees?.value),
            ph = NumberInput.text(profile.ph?.value),
            original = profile,
        )
    }
}
