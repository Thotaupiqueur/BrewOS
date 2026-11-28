package dev.thotaupiqueur.brewos.ui.brew

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.thotaupiqueur.brewos.ui.art.BrewScene
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.ui.components.BeerFillIndicator
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thotaupiqueur.brewos.brew.BackupViewModel
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.ui.components.ConfirmDialog
import dev.thotaupiqueur.brewos.ui.components.LinkRow
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BrewHomeScreen(
    sessions: List<BrewSession>,
    onOpenSession: (String) -> Unit,
    onOpenEquipment: () -> Unit,
    onOpenWater: () -> Unit,
) {
    ScreenScaffold("Brassage") {
        ScrollingColumn {
            LinkRow("Matériel", "Profils, volumes, pertes et rendement", onOpenEquipment)
            LinkRow("Eaux", "Analyses par commune ou saisies", onOpenWater)
            SectionHeader("Brassins")
            if (sessions.isEmpty()) {
                BrewScene(Modifier.align(Alignment.CenterHorizontally).padding(top = Spacing.l))
                SupportingText(
                    "Aucun brassin. Ouvrez une recette, puis « Calculs et brassage » pour en démarrer un.",
                )
            }
            sessions.forEach { session ->
                LinkRow(session.recipe.name, "${session.status.label} · ${session.startedAt.display()}") {
                    onOpenSession(session.id)
                }
            }
        }
    }
}

/** Above this size, a file is not a BrewOS backup. */
private const val MAX_BACKUP_BYTES = 20 * 1024 * 1024

internal fun writeText(context: Context, uri: Uri, text: String) {
    val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Fichier inaccessible.")
    stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
}

internal fun readText(context: Context, uri: Uri): String {
    val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("Fichier inaccessible.")
    return stream.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (output.size() + count > MAX_BACKUP_BYTES) throw IOException("Fichier trop volumineux.")
            output.write(buffer, 0, count)
        }
        output.toString("UTF-8")
    }
}

@Composable
fun BackupScreen(viewModel: BackupViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val create = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = viewModel.export() ?: return@launch
                try {
                    withContext(Dispatchers.IO) { writeText(context, uri, text) }
                    viewModel.report("Sauvegarde écrite.")
                } catch (error: IOException) {
                    viewModel.report("Écriture impossible : la sauvegarde est incomplète ou absente.")
                } catch (error: SecurityException) {
                    viewModel.report("Accès au fichier refusé.")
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
                    viewModel.report("Lecture du fichier impossible.")
                } catch (error: SecurityException) {
                    viewModel.report("Accès au fichier refusé.")
                }
            }
        }
    }

    ScreenScaffold("Sauvegarde", onBack) {
        ScrollingColumn {
            SupportingText(
                "Un fichier JSON avec votre profil et sa photo, vos recettes, matériels, eaux, réglages et " +
                    "brassins. Le catalogue n'y est pas. Le fichier n'est pas chiffré. La sauvegarde " +
                    "automatique d'Android exclut les données de BrewOS.",
            )
            PrimaryAction("Exporter une sauvegarde", enabled = !state.busy) {
                create.launch("brewos-sauvegarde-${LocalDate.now()}.json")
            }
            SecondaryAction("Restaurer une sauvegarde", enabled = !state.busy) {
                // File providers do not all give a JSON type.
                open.launch(arrayOf("*/*"))
            }
            if (state.busy) {
                BeerFillIndicator("Restauration en cours", Modifier.padding(horizontal = Spacing.l), size = 40.dp)
                SupportingText("Restauration en cours…")
            }
            state.message?.let { SupportingText(it) }
        }
    }

    state.pending?.let { data ->
        ConfirmDialog(
            title = "Remplacer toutes les données ?",
            message = "Sauvegarde du ${data.createdAt.display()} : ${data.recipes.size} recette(s), " +
                "${data.brewing.equipment.size} matériel(s), ${data.brewing.waterProfiles.size} eau(x), " +
                "${data.brewing.sessions.size} brassin(s). Les données actuelles seront effacées" +
                if (data.profile == null) " (le profil est conservé)." else ", profil compris.",
            confirmLabel = "Remplacer",
            dismissLabel = "Annuler",
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::cancelRestore,
        )
    }
}
