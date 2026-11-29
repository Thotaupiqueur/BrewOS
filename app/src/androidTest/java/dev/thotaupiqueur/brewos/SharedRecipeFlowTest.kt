package dev.thotaupiqueur.brewos

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.IntentCompat
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.share.IncomingFile
import dev.thotaupiqueur.brewos.share.RECIPE_FILE_TYPE
import dev.thotaupiqueur.brewos.share.incomingFile
import dev.thotaupiqueur.brewos.share.recipeFileName
import dev.thotaupiqueur.brewos.share.recipeShareIntent
import dev.thotaupiqueur.brewos.share.writeSharedFile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * A recipe shared as a file and received back, on real screens, storage, file provider and system
 * intent resolution. The share menu of Android itself is not opened.
 */
class SharedRecipeFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app by lazy { AppUnderTest(composeRule, "shared-recipe-flow-test") }
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun start() = app.start(onRecipes = false)

    @After
    fun stop() = app.stop()

    private fun click(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun waitForPreview() = app.waitForText("Rien n'est ajouté avant votre confirmation.", substring = true)

    @Test
    fun aReceivedRecipeIsPreviewedThenAddedAsACopy() {
        val file = app.exportRecipes()

        app.receive(file)
        waitForPreview()
        composeRule.onNodeWithText("Yuzu Haze (importée)").assertIsDisplayed()
        composeRule.onNodeWithText("celle-ci sera ajoutée en copie", substring = true).assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Alcool : 5,5 à 5,8", substring = true)).assertExists()
        composeRule.onNodeWithText("Pilsner").performScrollTo().assertIsDisplayed()
        assertEquals("Nothing is stored before the confirmation.", 1, app.storedRecipes().size)

        click("Ajouter")
        app.waitForText("1 recette(s) ajoutée(s).")
        assertEquals(2, app.storedRecipes().size)

        click("Voir la recette")
        app.waitForText("Analyse de la recette")
        composeRule.onNodeWithText("Yuzu Haze (importée)").assertIsDisplayed()
    }

    @Test
    fun cancellingThePreviewAddsNothingAndGoesBack() {
        app.receive(app.exportRecipes())
        waitForPreview()

        click("Annuler")

        app.waitForText("Bonjour, Brasseur")
        assertEquals(1, app.storedRecipes().size)
    }

    @Test
    fun theBackButtonLeavesThePreview() {
        app.receive(app.exportRecipes())
        waitForPreview()

        composeRule.onNodeWithContentDescription("Retour").performClick()

        app.waitForText("Bonjour, Brasseur")
        assertEquals(1, app.storedRecipes().size)
    }

    @Test
    fun anUnreadableFileIsExplainedAndChangesNothing() {
        app.receive("{ pas un fichier BrewOS")
        app.waitForText("Ce fichier n'est pas un fichier BrewOS lisible.")

        click("Fermer")

        app.waitForText("Bonjour, Brasseur")
        assertEquals(1, app.storedRecipes().size)
    }

    /** The file written for sharing is read back through its content address, as a receiver would. */
    @Test
    fun theSharedFileIsReadBackThroughItsContentAddress() {
        val text = app.exportRecipes()

        val uri = writeSharedFile(context, recipeFileName("Yuzu Haze"), text)

        assertEquals("content", uri.scheme)
        assertEquals("${context.packageName}.shared", uri.authority)
        val read = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        assertEquals(text, read)
        assertEquals(RECIPE_FILE_TYPE, context.contentResolver.getType(uri))
    }

    @Test
    fun theShareMenuSendsTheFileWithAReadAccess() {
        val uri = writeSharedFile(context, "brewos-recette-essai.json", "{}")

        val chooser = recipeShareIntent(context, uri, "Essai")

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals(RECIPE_FILE_TYPE, send.type)
        assertEquals(uri, IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
        assertEquals(uri, send.clipData?.getItemAt(0)?.uri)
        assertNotEquals(0, send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    @Test
    fun androidOffersBrewOsToOpenAndToReceiveARecipeFile() {
        val uri = Uri.parse("content://autre.application/recette.json")
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, RECIPE_FILE_TYPE)
        val send = Intent(Intent.ACTION_SEND).setType(RECIPE_FILE_TYPE).putExtra(Intent.EXTRA_STREAM, uri)
        val main = ComponentName(context, MainActivity::class.java)

        listOf(view, send).forEach { intent ->
            val handlers = context.packageManager.queryIntentActivities(Intent(intent).setPackage(context.packageName), 0)
            assertTrue(intent.action, handlers.any { it.activityInfo.name == main.className })
            assertEquals(IncomingFile.Readable(uri), incomingFile(intent))
        }
    }

    @Test
    fun onlyContentAddressesAreRead() {
        val ownDatabase = Uri.parse("file:///data/data/${context.packageName}/databases/brewos.db")

        assertEquals(
            IncomingFile.Unsupported,
            incomingFile(Intent(Intent.ACTION_VIEW).setDataAndType(ownDatabase, RECIPE_FILE_TYPE)),
        )
        assertEquals(
            IncomingFile.Unsupported,
            incomingFile(Intent(Intent.ACTION_SEND).setType(RECIPE_FILE_TYPE).putExtra(Intent.EXTRA_TEXT, "{}")),
        )
        assertNull(incomingFile(Intent(Intent.ACTION_MAIN)))
    }
}
