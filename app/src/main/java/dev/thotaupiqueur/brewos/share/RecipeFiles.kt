package dev.thotaupiqueur.brewos.share

import android.content.ClipData
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import dev.thotaupiqueur.brewos.MainActivity
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExportRequest
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.io.File
import java.text.Normalizer
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The MIME type of a shared recipe file; the manifest declares the same one. */
const val RECIPE_FILE_TYPE = "application/json"

/** The folder of the cache that the file provider exposes; see res/xml/shared_paths.xml. */
private const val SHARED_FOLDER = "shared"

/** A shared file is kept this long, so that the receiving application has time to read it. */
private val SHARED_FILE_LIFETIME = Duration.ofDays(1)

private const val MAX_SLUG_LENGTH = 40

/** A file name from the recipe name, with only characters that every file system accepts. */
fun recipeFileName(name: String): String {
    val slug = Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .take(MAX_SLUG_LENGTH)
        .trimEnd('-')
    return if (slug.isEmpty()) "brewos-recette.json" else "brewos-recette-$slug.json"
}

/** Writes [text] in the shared folder of the cache and returns the address other applications can read. */
fun writeSharedFile(context: Context, fileName: String, text: String, now: Instant = Instant.now()): Uri {
    val folder = File(context.cacheDir, SHARED_FOLDER).apply { mkdirs() }
    val oldest = now.minus(SHARED_FILE_LIFETIME).toEpochMilli()
    folder.listFiles()?.filter { it.lastModified() < oldest }?.forEach { it.delete() }
    val file = File(folder, fileName)
    file.writeText(text, Charsets.UTF_8)
    return FileProvider.getUriForFile(context, "${context.packageName}.shared", file)
}

/** The Android share menu for one recipe file. The receiver gets a read access to that file only. */
fun recipeShareIntent(context: Context, file: Uri, recipeName: String): Intent {
    val send = Intent(Intent.ACTION_SEND)
        .setType(RECIPE_FILE_TYPE)
        .putExtra(Intent.EXTRA_STREAM, file)
        .putExtra(Intent.EXTRA_SUBJECT, recipeName)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The clip data carries the read access to the menu itself.
    send.clipData = ClipData.newRawUri(recipeName, file)
    return Intent.createChooser(send, recipeName)
        // Sharing a recipe with the application that holds it would only copy it.
        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
}

/** Opens the share menu with the exchange file of [recipe]. False when it could not be done. */
suspend fun shareRecipe(
    context: Context,
    exchanges: ExchangeRepository,
    recipe: Recipe,
    now: Instant = Instant.now(),
): Boolean = try {
    val text = exchanges.export(ExportRequest(setOf(ExchangeModule.RECIPES), setOf(recipe.id)), now)
    val file = withContext(Dispatchers.IO) { writeSharedFile(context, recipeFileName(recipe.name), text, now) }
    context.startActivity(recipeShareIntent(context, file, recipe.name))
    true
} catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    false
}

/** What another application asks BrewOS to open. */
sealed interface IncomingFile {
    data class Readable(val uri: Uri) : IncomingFile

    data object Unsupported : IncomingFile
}

/**
 * The file of an « open » or « share » request; null for any other intent. Only content addresses
 * are accepted: a file path sent by another application could point into BrewOS's own data.
 */
fun incomingFile(intent: Intent): IncomingFile? {
    val uri = when (intent.action) {
        Intent.ACTION_VIEW -> intent.data
        Intent.ACTION_SEND -> runCatching {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        }.getOrNull()
        else -> return null
    }
    return if (uri != null && uri.scheme == ContentResolver.SCHEME_CONTENT) {
        IncomingFile.Readable(uri)
    } else {
        IncomingFile.Unsupported
    }
}
