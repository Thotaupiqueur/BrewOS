package dev.thotaupiqueur.brewos.ui.recipes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.RecipeDifficulty
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.ui.components.ConfirmDialog
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SelectField
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.label
import dev.thotaupiqueur.brewos.ui.pluralLabel
import dev.thotaupiqueur.brewos.ui.symbol
import dev.thotaupiqueur.brewos.ui.theme.Spacing

@Composable
fun RecipeEditorScreen(
    viewModel: RecipeEditorViewModel,
    /** Null while unavailable: only custom ingredients and no reference style can then be chosen. */
    catalog: Catalog?,
    formatter: QuantityFormatter,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Kept here so that coming back from an ingredient does not return to the top of the form.
    val scroll = rememberScrollState()

    LaunchedEffect(state.savedId) {
        if (state.savedId != null) onClose()
    }

    val ingredient = state.ingredient
    if (ingredient != null) {
        BackHandler(onBack = viewModel::cancelIngredient)
        IngredientEditorScreen(
            draft = ingredient,
            catalog = catalog ?: Catalog.EMPTY,
            formatter = formatter,
            onChange = viewModel::editIngredient,
            onConfirm = viewModel::confirmIngredient,
            onCancel = viewModel::cancelIngredient,
        )
    } else {
        RecipeForm(viewModel, state, catalog, scroll, onClose)
    }
}

@Composable
private fun RecipeForm(
    viewModel: RecipeEditorViewModel,
    state: EditorState,
    catalog: Catalog?,
    scroll: ScrollState,
    onClose: () -> Unit,
) {
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = { if (state.hasChanges) confirmDiscard = true else onClose() }
    BackHandler(enabled = state.hasChanges) { confirmDiscard = true }
    val draft = state.draft

    ScreenScaffold(
        title = stringResource(if (state.isNew) R.string.editor_new else R.string.editor_edit),
        onBack = leave,
        actions = {
            TextButton(onClick = viewModel::save, enabled = state.canSave) {
                Text(stringResource(R.string.save))
            }
        },
        errorMessage = if (state.saveFailed) stringResource(R.string.recipe_save_failed) else null,
        onDismissError = viewModel::dismissSaveError,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(bottom = Spacing.xl),
        ) {
            SectionHeader(stringResource(R.string.section_general))
            FormField(
                stringResource(R.string.editor_name), draft.name,
                { text -> viewModel.edit { it.copy(name = text) } },
                // A new recipe is not marked wrong before anything is typed.
                error = state.errors[EditorField.NAME].takeIf { !state.isNew || state.hasChanges },
            )
            FormField(
                stringResource(R.string.editor_summary), draft.summary,
                { text -> viewModel.edit { it.copy(summary = text) } }, singleLine = false,
            )
            FormField(
                stringResource(R.string.editor_style), draft.styleLabel,
                { text -> viewModel.edit { it.copy(styleLabel = text) } },
            )
            val styles = catalog?.styles.orEmpty().sortedBy { it.code }
                .map { it.id as String? to "${it.code} · ${it.name}" }
            val unknownStyle = draft.referenceStyleId
                ?.takeIf { id -> styles.none { it.first == id } }
                ?.let { it as String? to it }
            SelectField(
                label = stringResource(R.string.editor_reference_style),
                options = listOf<Pair<String?, String>>(null to stringResource(R.string.none)) +
                    styles + listOfNotNull(unknownStyle),
                selected = draft.referenceStyleId,
                onSelect = { id -> viewModel.edit { it.copy(referenceStyleId = id) } },
            )
            SelectField(
                label = stringResource(R.string.editor_difficulty),
                options = listOf<Pair<RecipeDifficulty?, String>>(null to stringResource(R.string.undefined_feminine)) +
                    RecipeDifficulty.entries.map { it to it.label },
                selected = draft.difficulty,
                onSelect = { choice -> viewModel.edit { it.copy(difficulty = choice) } },
            )

            SupportingText(stringResource(R.string.editor_base_units))
            NumberFields(
                R.string.editor_volumes,
                listOf(EditorField.PACKAGED_VOLUME, EditorField.FERMENTER_VOLUME, EditorField.DURATION),
                viewModel, state,
            )
            NumberFields(
                R.string.section_process,
                listOf(
                    EditorField.MASH_TEMPERATURE, EditorField.MASH_DURATION, EditorField.MASH_OUT,
                    EditorField.BOIL, EditorField.FERMENTATION_MIN, EditorField.FERMENTATION_MAX,
                ),
                viewModel, state,
            )
            NumberFields(
                R.string.editor_targets,
                listOf(EditorField.ORIGINAL_GRAVITY, EditorField.FINAL_GRAVITY_MIN, EditorField.FINAL_GRAVITY_MAX),
                viewModel, state,
            )

            SectionHeader(stringResource(R.string.editor_ingredients))
            IngredientKind.entries.forEach { kind ->
                val lines = draft.ingredients.filter { it.kind == kind }
                if (lines.isNotEmpty()) {
                    SectionHeader(kind.pluralLabel)
                    lines.forEach { line ->
                        EditorIngredientRow(
                            line,
                            onEdit = { viewModel.startIngredient(line.id) },
                            onRemove = { viewModel.removeIngredient(line.id) },
                        )
                        HorizontalDivider()
                    }
                }
            }
            OutlinedButton(
                onClick = { viewModel.startIngredient(null) },
                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            ) {
                Text(stringResource(R.string.editor_add_ingredient))
            }

            SectionHeader(stringResource(R.string.section_notes))
            FormField(
                stringResource(R.string.section_notes), draft.notes,
                { text -> viewModel.edit { it.copy(notes = text) } }, singleLine = false,
            )
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.discard_title),
            message = null,
            confirmLabel = stringResource(R.string.discard),
            dismissLabel = stringResource(R.string.keep_editing),
            onConfirm = {
                confirmDiscard = false
                onClose()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

@Composable
private fun NumberFields(
    title: Int,
    fields: List<EditorField>,
    viewModel: RecipeEditorViewModel,
    state: EditorState,
) {
    SectionHeader(stringResource(title))
    fields.forEach { field ->
        FormField(
            label = stringResource(R.string.field_with_unit, field.label, field.unit),
            value = state.draft.text(field),
            onValueChange = { text -> viewModel.edit { it.withText(field, text) } },
            error = state.errors[field],
            keyboardType = KeyboardType.Decimal,
        )
    }
}

@Composable
internal fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = if (keyboardType == KeyboardType.Text) {
                KeyboardCapitalization.Sentences
            } else {
                KeyboardCapitalization.None
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
    )
}

@Composable
private fun EditorIngredientRow(line: RecipeIngredient, onEdit: () -> Unit, onRemove: () -> Unit) {
    val amount = line.amount
        ?.let { "${NumberInput.text(it)} ${line.unit.symbol}" }
        ?: stringResource(R.string.editor_amount_undefined)
    val removeLabel = stringResource(R.string.editor_remove_ingredient, line.name)
    ListItem(
        headlineContent = { Text(line.name) },
        supportingContent = { Text("$amount · ${line.stage.label}") },
        trailingContent = {
            TextButton(onClick = onRemove, modifier = Modifier.semanticsLabel(removeLabel)) {
                Text(stringResource(R.string.delete))
            }
        },
        modifier = Modifier.clickable(
            onClickLabel = stringResource(R.string.edit),
            role = Role.Button,
            onClick = onEdit,
        ),
    )
}
