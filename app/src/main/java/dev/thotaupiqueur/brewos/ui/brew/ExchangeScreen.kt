package dev.thotaupiqueur.brewos.ui.brew

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.brew.ExchangeViewModel
import dev.thotaupiqueur.brewos.brew.PendingImport
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.components.BeerFillIndicator
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ExchangeModule.labelRes: Int
    get() = when (this) {
        ExchangeModule.RECIPES -> R.string.exchange_module_recipes
        ExchangeModule.SESSIONS -> R.string.exchange_module_sessions
        ExchangeModule.EQUIPMENT -> R.string.exchange_module_equipment
        ExchangeModule.WATERS -> R.string.exchange_module_waters
        ExchangeModule.PROFILE -> R.string.exchange_module_profile
    }

/** Export some recipes or whole modules to a file, and add the content of a file to the data. */
@Composable
fun ExchangeScreen(viewModel: ExchangeViewModel, recipes: List<Recipe>, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val written = stringResource(R.string.exchange_written)
    val writeFailed = stringResource(R.string.exchange_write_failed)
    val readFailed = stringResource(R.string.exchange_read_failed)
    val denied = stringResource(R.string.exchange_denied)

    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val text = viewModel.export() ?: return@launch
                try {
                    withContext(Dispatchers.IO) { writeText(context, uri, text) }
                    viewModel.report(written)
                } catch (error: IOException) {
                    viewModel.report(writeFailed)
                } catch (error: SecurityException) {
                    viewModel.report(denied)
                }
            }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    viewModel.prepare(withContext(Dispatchers.IO) { readText(context, uri) })
                } catch (error: IOException) {
                    viewModel.report(readFailed)
                } catch (error: SecurityException) {
                    viewModel.report(denied)
                }
            }
        }
    }

    ScreenScaffold(stringResource(R.string.exchange_title), onBack) {
        ScrollingColumn {
            SupportingText(stringResource(R.string.exchange_explanation))

            SectionHeader(stringResource(R.string.exchange_export))
            SectionCard {
                ExchangeModule.entries.forEach { module ->
                    CheckRow(stringResource(module.labelRes), module in state.modules) { viewModel.toggleModule(module) }
                }
            }
            if (ExchangeModule.RECIPES in state.modules && recipes.isNotEmpty()) {
                SectionHeader(stringResource(R.string.exchange_recipes))
                SectionCard {
                    val ids = recipes.map { it.id }
                    CheckRow(stringResource(R.string.exchange_all_recipes), state.recipeIds == null) {
                        viewModel.selectAllRecipes()
                    }
                    recipes.forEach { recipe ->
                        CheckRow(recipe.name, state.recipeIds?.contains(recipe.id) ?: true) {
                            viewModel.toggleRecipe(recipe.id, ids)
                        }
                    }
                }
            }
            PrimaryAction(stringResource(R.string.exchange_export_action), enabled = state.canExport && !state.busy) {
                create.launch(viewModel.fileName())
            }

            SectionHeader(stringResource(R.string.exchange_import))
            SupportingText(stringResource(R.string.exchange_import_explanation))
            SecondaryAction(stringResource(R.string.exchange_import_action), enabled = !state.busy) {
                // File providers do not all give a JSON type.
                open.launch(arrayOf("*/*"))
            }
            if (state.busy) {
                BeerFillIndicator(stringResource(R.string.loading), Modifier.padding(horizontal = Spacing.l), size = 40.dp)
            }
            state.message?.let {
                SupportingText(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }

    state.pending?.let { pending ->
        ImportDialog(
            pending,
            onIncludeProfile = viewModel::setIncludeProfile,
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::cancelImport,
        )
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ImportDialog(
    pending: PendingImport,
    onIncludeProfile: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val counts = pending.plan.counts
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.exchange_confirm_title)) },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(
                    stringResource(
                        R.string.exchange_confirm_counts,
                        counts.recipes, counts.equipment, counts.waterProfiles, counts.sessions,
                    ),
                )
                if (pending.plan.copies > 0) {
                    Text(stringResource(R.string.exchange_confirm_copies, pending.plan.copies))
                }
                if (pending.offersProfile) {
                    CheckRow(stringResource(R.string.exchange_replace_profile), pending.includeProfile) {
                        onIncludeProfile(!pending.includeProfile)
                    }
                }
                Text(
                    stringResource(
                        if (pending.includeProfile) {
                            R.string.exchange_confirm_profile_replaced
                        } else {
                            R.string.exchange_confirm_nothing_changed
                        },
                    ),
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.exchange_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
