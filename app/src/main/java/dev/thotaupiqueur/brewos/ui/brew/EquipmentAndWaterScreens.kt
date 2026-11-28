package dev.thotaupiqueur.brewos.ui.brew

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import dev.thotaupiqueur.brewos.brew.WaterSearchState
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.equipment.BrewTechnique
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.water.WaterImportRecord
import dev.thotaupiqueur.brewos.domain.water.WaterParameter
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.domain.water.WaterSector
import dev.thotaupiqueur.brewos.ui.components.ConfirmDialog
import dev.thotaupiqueur.brewos.ui.components.LinkRow
import dev.thotaupiqueur.brewos.ui.components.MeasureRow
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SelectField
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.recipes.FormField
import dev.thotaupiqueur.brewos.ui.recipes.NumberInput

internal val BrewTechnique.label: String
    get() = when (this) {
        BrewTechnique.BIAB -> "BIAB (sac dans la cuve)"
        BrewTechnique.ALL_IN_ONE -> "Cuve tout-en-un"
        BrewTechnique.INFUSION_SPARGE -> "Infusion et rinçage"
    }

@Composable
fun EquipmentListScreen(
    equipment: List<EquipmentProfile>,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold("Matériel", onBack) {
        ScrollingColumn {
            if (equipment.isEmpty()) SupportingText("Aucun matériel enregistré.")
            equipment.forEach { profile ->
                LinkRow(
                    profile.name,
                    "${profile.values.size} caractéristiques renseignées sur ${EquipmentField.entries.size}",
                ) { onOpen(profile.id) }
            }
            PrimaryAction("Ajouter un matériel", onClick = onNew)
        }
    }
}

@Composable
fun EquipmentEditorScreen(
    draft: EquipmentDraft,
    isNew: Boolean,
    onChange: (EquipmentDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmDeletion by rememberSaveable { mutableStateOf(false) }
    val errors = draft.errors()
    ScreenScaffold("Matériel", onBack, errorMessage = errorMessage, onDismissError = onDismissError) {
        ScrollingColumn {
            EquipmentFields(draft, onChange)
            Problems(errors)
            PrimaryAction("Enregistrer le matériel", enabled = errors.isEmpty(), onClick = onSave)
            if (!isNew) SecondaryAction("Supprimer ce matériel") { confirmDeletion = true }
        }
    }
    if (confirmDeletion) {
        ConfirmDialog(
            title = "Supprimer ce matériel ?",
            message = "Les brassins déjà démarrés gardent leur copie.",
            confirmLabel = "Supprimer",
            dismissLabel = "Annuler",
            onConfirm = {
                confirmDeletion = false
                onDelete()
            },
            onDismiss = { confirmDeletion = false },
        )
    }
}

/** The fields of an equipment profile. No value is filled in beforehand. */
@Composable
internal fun EquipmentFields(draft: EquipmentDraft, onChange: (EquipmentDraft) -> Unit) {
    FormField("Nom du matériel", draft.name, { onChange(draft.copy(name = it)) })
    SelectField(
        label = "Technique",
        options = listOf<Pair<BrewTechnique?, String>>(null to "Non précisée") +
            BrewTechnique.entries.map { it to it.label },
        selected = draft.technique,
        onSelect = { onChange(draft.copy(technique = it)) },
    )
    SupportingText(
        "Aucune valeur par défaut. Une valeur sans source est enregistrée mais n'entre dans aucun " +
            "calcul. Indiquez comment vous l'avez obtenue : mesure et date, notice, ouvrage.",
    )
    EquipmentField.entries.forEach { field ->
        val entry = draft.entry(field)
        SectionHeader(field.label)
        FormField(
            "${field.label} (${field.unit})", entry.value,
            { text -> onChange(draft.withValue(field) { it.copy(value = text) }) },
            keyboardType = KeyboardType.Decimal,
        )
        if (entry.value.isNotBlank()) {
            FormField(
                "Source : ${field.label}", entry.citation,
                { text -> onChange(draft.withValue(field) { it.copy(citation = text) }) },
            )
            SelectField(
                label = "Nature de la source",
                options = Reliability.entries.map { it to it.sourceLabel },
                selected = entry.reliability,
                onSelect = { choice -> onChange(draft.withValue(field) { it.copy(reliability = choice) }) },
            )
        }
    }
}

@Composable
fun WaterListScreen(
    waters: List<WaterProfile>,
    /** Catalogue profiles that can be copied, as identifier and name. */
    catalogWaters: List<Pair<String, String>>,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    onSearch: () -> Unit,
    onCopyFromCatalog: (String) -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold("Eaux", onBack) {
        ScrollingColumn {
            if (waters.isEmpty()) SupportingText("Aucune eau enregistrée.")
            waters.forEach { water ->
                LinkRow(water.name, listOfNotNull(water.commune, water.district).joinToString(" · ").ifEmpty { null }) {
                    onOpen(water.id)
                }
            }
            PrimaryAction("Rechercher par commune (Hub'Eau)", onClick = onSearch)
            SecondaryAction("Saisir une analyse", onClick = onNew)
            if (catalogWaters.isNotEmpty()) {
                SectionHeader("Depuis le catalogue")
                catalogWaters.forEach { (id, name) ->
                    SecondaryAction("Copier : $name") { onCopyFromCatalog(id) }
                }
            }
        }
    }
}

@Composable
fun WaterEditorScreen(
    draft: WaterDraft,
    isNew: Boolean,
    onChange: (WaterDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmDeletion by rememberSaveable { mutableStateOf(false) }
    val errors = draft.errors()

    @Composable
    fun valueField(label: String, text: String, stored: SourcedValue?, change: (String) -> Unit) {
        FormField(label, text, change, keyboardType = KeyboardType.Decimal)
        // The origin of an untouched stored value is shown under it.
        if (stored != null && NumberInput.text(stored.value) == text) {
            SupportingText(stored.source?.describe() ?: "Sans source : non utilisée dans les calculs.")
        }
    }

    ScreenScaffold("Analyse d'eau", onBack, errorMessage = errorMessage, onDismissError = onDismissError) {
        ScrollingColumn {
            FormField("Nom de l'eau", draft.name, { onChange(draft.copy(name = it)) })
            FormField("Commune", draft.commune, { onChange(draft.copy(commune = it)) })
            FormField("Secteur ou quartier", draft.district, { onChange(draft.copy(district = it)) })
            draft.original?.networkName?.let { SupportingText("Réseau : $it") }
            draft.original?.notes?.takeIf { it.isNotEmpty() }?.let { SupportingText(it) }
            draft.original?.importRecord?.let { PublishedResults(it) }
            FormField("Source des valeurs que vous saisissez", draft.citation, { onChange(draft.copy(citation = it)) })
            SupportingText("Laissez vide ce que l'analyse ne donne pas : rien n'est estimé ni converti.")
            WaterIon.entries.forEach { ion ->
                valueField("${ion.label} (mg/L)", draft.ions[ion].orEmpty(), draft.original?.ions?.get(ion)) {
                    onChange(draft.withIon(ion, it))
                }
            }
            valueField("TAC (°f)", draft.alkalinity, draft.original?.alkalinityFrenchDegrees) {
                onChange(draft.copy(alkalinity = it))
            }
            valueField("Dureté (°f)", draft.hardness, draft.original?.totalHardnessFrenchDegrees) {
                onChange(draft.copy(hardness = it))
            }
            valueField("pH de l'eau", draft.ph, draft.original?.ph) { onChange(draft.copy(ph = it)) }
            Problems(errors)
            PrimaryAction("Enregistrer l'eau", enabled = errors.isEmpty(), onClick = onSave)
            if (!isNew) SecondaryAction("Supprimer cette eau") { confirmDeletion = true }
        }
    }
    if (confirmDeletion) {
        ConfirmDialog(
            title = "Supprimer cette eau ?",
            message = null,
            confirmLabel = "Supprimer",
            dismissLabel = "Annuler",
            onConfirm = {
                confirmDeletion = false
                onDelete()
            },
            onDismiss = { confirmDeletion = false },
        )
    }
}

/** The origin of an imported analysis and the results it was built from, thresholds included. */
@Composable
private fun PublishedResults(record: WaterImportRecord) {
    SectionHeader("Résultats publiés")
    record.source.reference?.let { SupportingText(it) }
    SupportingText(record.summary())
    record.observations.forEach { SupportingText(it.describe()) }
    if (record.unpublished.isNotEmpty()) {
        SupportingText("Aucun résultat publié : ${record.unpublished.joinToString(", ") { it.label }}.")
    }
}

@Composable
fun WaterSearchScreen(
    state: WaterSearchState,
    onSearch: (String) -> Unit,
    onSelect: (WaterSector) -> Unit,
    onSave: (WaterProfile) -> Unit,
    onClosePreview: () -> Unit,
    onBack: () -> Unit,
    saveLabel: String = "Enregistrer cette eau",
) {
    var query by rememberSaveable { mutableStateOf("") }
    val preview = state.preview
    ScreenScaffold("Recherche d'eau", if (preview == null) onBack else onClosePreview) {
        ScrollingColumn {
            if (preview == null) {
                SupportingText(
                    "Source : Hub'Eau, contrôle sanitaire de l'eau potable en France. La recherche n'est " +
                        "envoyée qu'à l'appui sur le bouton ; hubeau.eaufrance.fr voit alors votre adresse IP.",
                )
                FormField("Nom de la commune ou code INSEE", query, { query = it })
                SupportingText("Le code INSEE n'est pas le code postal.")
                PrimaryAction("Rechercher", enabled = !state.loading && query.isNotBlank()) { onSearch(query) }
                if (state.loading) SupportingText("Interrogation de Hub'Eau…")
                state.error?.let { Problems(listOf(it, "Vous pouvez réessayer ou saisir l'analyse à la main.")) }
                state.sectors?.let { sectors ->
                    if (sectors.isEmpty()) SupportingText("Aucun réseau trouvé pour cette recherche.")
                    sectors.forEach { sector ->
                        LinkRow(
                            listOfNotNull(sector.communeName, sector.district).joinToString(" · "),
                            "Réseau ${sector.networkName} · INSEE ${sector.communeCode} · ${sector.year ?: "année inconnue"}",
                        ) { onSelect(sector) }
                    }
                }
            } else {
                val profile = preview.profile
                SectionHeader(profile.name)
                SupportingText(profile.notes)
                val rows = WaterIon.entries.map { ion ->
                    Triple(ion.label, profile.ions[ion], WaterParameter.entries.first { it.ion == ion })
                } + listOf(
                    Triple("TAC (°f)", profile.alkalinityFrenchDegrees, WaterParameter.TOTAL_ALKALINITY),
                    Triple("Dureté (°f)", profile.totalHardnessFrenchDegrees, WaterParameter.TOTAL_HARDNESS),
                    Triple("pH", profile.ph, WaterParameter.PH),
                )
                rows.forEach { (label, value, parameter) ->
                    val absent = profile.importRecord?.absentValueLabel(parameter) ?: "non renseigné"
                    MeasureRow(label, value?.let { NumberInput.text(it.value) } ?: absent)
                    value?.source?.reference?.let { SupportingText(it) }
                }
                profile.importRecord?.let { PublishedResults(it) }
                if (preview.notes.isNotEmpty()) {
                    SectionHeader("Valeurs non importées")
                    preview.notes.forEach { SupportingText(it) }
                }
                PrimaryAction(saveLabel) { onSave(profile) }
                SecondaryAction("Revenir aux résultats", onClick = onClosePreview)
            }
        }
    }
}
