package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import java.time.LocalDate
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SelectField
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.label
import dev.thotaupiqueur.brewos.ui.symbol
import dev.thotaupiqueur.brewos.ui.theme.Spacing

internal fun Modifier.semanticsLabel(label: String) = semantics { contentDescription = label }

/** One ingredient line: a catalogue entry or a custom ingredient, typed in base units. */
@Composable
fun IngredientEditorScreen(
    draft: IngredientDraft,
    catalog: Catalog,
    formatter: QuantityFormatter,
    onChange: ((IngredientDraft) -> IngredientDraft) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val errors = draft.errors()
    ScreenScaffold(
        title = stringResource(if (draft.isNew) R.string.ingredient_new else R.string.ingredient_edit),
        onBack = onCancel,
        actions = {
            TextButton(onClick = onConfirm, enabled = errors.isEmpty()) {
                Text(stringResource(R.string.ingredient_confirm))
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl),
        ) {
            if (draft.isNew) {
                SelectField(
                    label = stringResource(R.string.ingredient_kind),
                    options = IngredientKind.entries.map { it to it.label },
                    selected = draft.kind,
                    onSelect = { kind -> onChange { it.withKind(kind) } },
                )
            }
            val choices = catalogChoices(catalog, draft.kind)
            val unknown = draft.catalogId?.takeIf { id -> choices.none { it.id == id } }
            SelectField(
                label = stringResource(R.string.ingredient_catalog),
                options = listOf<Pair<String?, String>>(null to stringResource(R.string.ingredient_custom)) +
                    choices.map { it.id to it.name } + listOfNotNull(unknown?.let { it to it }),
                selected = draft.catalogId,
                onSelect = { id -> onChange { it.withCatalogSelection(id, choices) } },
            )
            SupportingText(
                stringResource(
                    if (draft.catalogId == null) {
                        R.string.ingredient_custom_footer
                    } else {
                        R.string.ingredient_catalog_footer
                    },
                ),
            )
            FormField(
                stringResource(R.string.editor_name), draft.name,
                { text -> onChange { it.copy(name = text) } },
            )
            FormField(
                stringResource(R.string.ingredient_amount), draft.amount,
                { text -> onChange { it.copy(amount = text) } }, keyboardType = KeyboardType.Decimal,
            )
            SelectField(
                label = stringResource(R.string.ingredient_unit),
                options = draft.unitChoices.map { it to it.symbol },
                selected = draft.unit,
                onSelect = { unit -> onChange { it.copy(unit = unit) } },
            )
            SelectField(
                label = stringResource(R.string.ingredient_stage),
                options = draft.stageChoices.map { it to it.label },
                selected = draft.stage,
                onSelect = { stage -> onChange { it.withStage(stage) } },
            )
            if (draft.showsTiming) {
                FormField(
                    stringResource(
                        if (draft.stage == IngredientStage.BOIL) {
                            R.string.ingredient_boil_timing
                        } else {
                            R.string.ingredient_stand_timing
                        },
                    ),
                    draft.timing, { text -> onChange { it.copy(timing = text) } },
                    keyboardType = KeyboardType.Number,
                )
            }
            if (draft.showsTemperature) {
                FormField(
                    stringResource(R.string.ingredient_temperature), draft.temperature,
                    { text -> onChange { it.copy(temperature = text) } }, keyboardType = KeyboardType.Decimal,
                )
            }
            if (draft.showsDuration) {
                FormField(
                    stringResource(R.string.ingredient_duration), draft.duration,
                    { text -> onChange { it.copy(duration = text) } }, keyboardType = KeyboardType.Decimal,
                )
            }
            if (draft.showsAlpha) {
                FormField(
                    stringResource(R.string.ingredient_alpha), draft.alpha,
                    { text -> onChange { it.copy(alpha = text) } }, keyboardType = KeyboardType.Decimal,
                )
                draft.alphaHint(catalog, formatter)?.let { SupportingText(it) }
                SupportingText(stringResource(R.string.ingredient_alpha_footer))
            }
            if (draft.showsLotValues) {
                FormField(
                    stringResource(R.string.ingredient_extract), draft.extract,
                    { text -> onChange { it.copy(extract = text) } }, keyboardType = KeyboardType.Decimal,
                )
                FormField(
                    stringResource(R.string.ingredient_moisture), draft.moisture,
                    { text -> onChange { it.copy(moisture = text) } }, keyboardType = KeyboardType.Decimal,
                )
                FormField(
                    stringResource(R.string.ingredient_color), draft.color,
                    { text -> onChange { it.copy(color = text) } }, keyboardType = KeyboardType.Decimal,
                )
            }
            if (draft.showsAttenuation) {
                FormField(
                    stringResource(R.string.ingredient_attenuation), draft.attenuation,
                    { text -> onChange { it.copy(attenuation = text) } }, keyboardType = KeyboardType.Decimal,
                )
            }
            if (draft.showsYeast) YeastFields(draft, onChange)
            if (draft.showsSource) {
                FormField(
                    stringResource(R.string.ingredient_source), draft.source,
                    { text -> onChange { it.copy(source = text) } },
                )
                SupportingText(stringResource(R.string.ingredient_source_footer))
            }
            if (draft.showsYeast) YeastFeedback(draft, catalog, formatter)
            SectionHeader(stringResource(R.string.section_notes))
            FormField(
                stringResource(R.string.ingredient_note), draft.note,
                { text -> onChange { it.copy(note = text) } }, singleLine = false,
            )
            errors.forEach {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs),
                )
            }
        }
    }
}

/** Form of the yeast, packages and cells, manufacturing date and, for a starter, its wort. */
@Composable
private fun YeastFields(draft: IngredientDraft, onChange: ((IngredientDraft) -> IngredientDraft) -> Unit) {
    SectionHeader(stringResource(R.string.yeast_pitching))
    SelectField(
        label = stringResource(R.string.yeast_form),
        options = listOf<Pair<YeastPitchForm?, String>>(null to stringResource(R.string.undefined_feminine)) +
            YeastPitchForm.entries.map { it to it.label },
        selected = draft.yeastForm,
        onSelect = { form -> onChange { it.withYeastForm(form) } },
    )
    FormField(
        stringResource(R.string.yeast_packages), draft.packages,
        { text -> onChange { it.copy(packages = text) } }, keyboardType = KeyboardType.Number,
    )
    FormField(
        stringResource(R.string.yeast_cells), draft.cells,
        { text -> onChange { it.copy(cells = text) } }, keyboardType = KeyboardType.Decimal,
    )
    FormField(
        stringResource(R.string.yeast_manufactured), draft.manufactured,
        { text -> onChange { it.copy(manufactured = text) } },
    )
    if (draft.showsStarter) {
        FormField(
            stringResource(R.string.yeast_starter_volume), draft.starterVolume,
            { text -> onChange { it.copy(starterVolume = text) } }, keyboardType = KeyboardType.Decimal,
        )
        FormField(
            stringResource(R.string.yeast_starter_gravity), draft.starterGravity,
            { text -> onChange { it.copy(starterGravity = text) } }, keyboardType = KeyboardType.Decimal,
        )
    }
}

/** What is known, computed or not estimated, said in words. */
@Composable
private fun YeastFeedback(draft: IngredientDraft, catalog: Catalog, formatter: QuantityFormatter) {
    val lines = draft.yeastFeedback(catalog, formatter, LocalDate.now())
    if (lines.isEmpty()) return
    SectionHeader(stringResource(R.string.yeast_feedback))
    SectionCard {
        lines.forEach { SupportingText(it) }
        SupportingText(stringResource(R.string.yeast_feedback_footer))
    }
}
