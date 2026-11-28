package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class RecipeFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val app by lazy { AppUnderTest(composeRule, "recipe-flow-test") }

    @Before
    fun start() = app.start()

    @After
    fun stop() = app.stop()

    private fun field(label: String) = composeRule.onNode(hasSetTextAction() and hasText(label))

    private fun click(text: String) = composeRule.onNodeWithText(text).performClick()

    private fun newRecipe() = composeRule.onNodeWithContentDescription("Nouvelle recette").performClick()

    private fun scrollAndClick(text: String) = composeRule.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun theYuzuHazeShowsItsDetailAndItsAnalysis() {
        click("Yuzu Haze")
        app.waitForText("Erreurs : 0 · Avertissements : 0", substring = true)
        composeRule.onNodeWithText("Hazy Pale Ale au yuzu. Recette de référence, modifiable.").assertIsDisplayed()

        click("Analyse de la recette")
        app.waitForText("Répartition des céréales")
        composeRule.onNodeWithText("67,2 %").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("0,305 kg/L").performScrollTo().assertIsDisplayed()
        scrollAndClick("Comment c'est calculé")
        composeRule.onNodeWithText("Formule").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun anIngredientOpensItsCatalogueSheet() {
        click("Yuzu Haze")
        app.waitForText("Pilsner")
        scrollAndClick("Pilsner")

        app.waitForText("Premium Pilsner Malt")
        composeRule.onNodeWithText("≥ 80,5 %").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Fiabilité des valeurs").performScrollTo().performClick()
        composeRule.onNodeWithText("Valeurs indicatives à recouper", substring = true).assertExists()
    }

    @Test
    fun creatingARecipeWithAnIngredientStoresIt() {
        newRecipe()
        composeRule.onNodeWithText("Enregistrer").assertIsNotEnabled()
        field("Nom").performTextInput("Ma blonde")
        click("Malts")
        scrollAndClick("Ajouter un ingrédient")

        field("Nom").performTextInput("Mon malt")
        click("Valider")
        composeRule.onNodeWithText("Mon malt").performScrollTo().assertIsDisplayed()
        click("Enregistrer")

        app.waitForText("Ma blonde")
        val saved = app.storedRecipes().first { it.name == "Ma blonde" }
        assertEquals(IngredientKind.MALT, saved.ingredients.single().kind)
        assertNull("An amount left blank stays undefined.", saved.ingredients.single().amount)
        assertNull(saved.packagedVolumeLiters)
    }

    /** The hop list is long: it is searched. Its range stays a landmark and fills nothing in. */
    @Test
    fun aHopIsChosenBySearchingTheCatalogue() {
        newRecipe()
        field("Nom").performTextInput("Houblonnée")
        click("Houblons")
        // Added from the hop tab, the line starts as a hop.
        scrollAndClick("Ajouter un ingrédient")
        click("Ingrédient personnalisé")
        app.waitForText("Rechercher dans la liste")
        field("Rechercher dans la liste").performTextInput("strissel")
        composeRule.onNodeWithText("Strisselspalt").performClick()

        composeRule.onNodeWithText("Plage indicative du catalogue : 1,8 à 5,7", substring = true)
            .performScrollTo().assertIsDisplayed()
        click("Valider")
        click("Enregistrer")

        app.waitForText("Houblonnée")
        val line = app.storedRecipes().first { it.name == "Houblonnée" }.ingredients.single()
        assertEquals("hop.listehoublon.strisselspalt", line.catalogId)
        assertNull(line.alphaAcidPercent)
    }

    @Test
    fun aYeastIsDescribedWithItsPackagesAndOnlyTheLabelledCellsAreComputed() {
        newRecipe()
        field("Nom").performTextInput("Levurée")
        click("Levure")
        scrollAndClick("Ajouter un ingrédient")
        field("Nom").performTextInput("Ma levure")
        composeRule.onNodeWithText("Forme de la levure", substring = true).performScrollTo().performClick()
        click("Sachet ou fiole")
        field("Nombre de paquets").performScrollTo().performTextInput("2")
        field("Cellules par paquet, selon l'étiquette (milliards)").performScrollTo().performTextInput("100")
        field("Source de ces valeurs").performScrollTo().performTextInput("Étiquette")

        composeRule.onNodeWithText("Cellules annoncées : 200", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Viabilité : non estimée", substring = true).performScrollTo().assertIsDisplayed()
        click("Valider")
        click("Enregistrer")

        app.waitForText("Levurée")
        val line = app.storedRecipes().first { it.name == "Levurée" }.ingredients.single()
        assertEquals(IngredientKind.YEAST, line.kind)
        assertEquals(2, line.packageCount)
        assertEquals(100.0, line.cellsPerPackageBillions)
        assertNull(line.manufacturedOn)
    }

    @Test
    fun anErrorInAnotherTabIsCountedOnThatTab() {
        newRecipe()
        field("Nom").performTextInput("Erreur cachée")
        click("Houblons")
        field("Ébullition (min)").performTextInput("abc")
        click("Général")

        composeRule.onNodeWithContentDescription("Houblons, 1 erreur(s)").assertIsDisplayed()
        composeRule.onNodeWithText("Enregistrer").assertIsNotEnabled()
    }

    @Test
    fun leavingAChangedFormAsksFirst() {
        newRecipe()
        field("Nom").performTextInput("Brouillon")
        composeRule.onNodeWithContentDescription("Retour").performClick()

        composeRule.onNodeWithText("Abandonner les modifications ?").assertIsDisplayed()
        click("Continuer à modifier")
        composeRule.onNodeWithText("Brouillon").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Retour").performClick()
        click("Abandonner")

        app.waitForText("Yuzu Haze")
        assertEquals(1, app.storedRecipes().size)
    }

    @Test
    fun duplicatingAndDeletingFromTheList() {
        composeRule.onNodeWithContentDescription("Actions pour Yuzu Haze").performClick()
        click("Dupliquer")
        app.waitForText("Yuzu Haze (copie)")

        composeRule.onNodeWithContentDescription("Actions pour Yuzu Haze (copie)").performClick()
        click("Supprimer")
        composeRule.onNodeWithText("Supprimer cette recette ?").assertIsDisplayed()
        click("Supprimer")

        composeRule.waitUntil(10_000) { app.storedRecipes().size == 1 }
        assertTrue(app.storedRecipes().single().isBuiltIn)
    }

    @Test
    fun exportingFromTheSheetChoosesThatRecipeOnly() {
        click("Yuzu Haze")
        app.waitForText("Analyse de la recette")
        composeRule.onNodeWithContentDescription("Autres actions").performClick()
        click("Exporter")

        app.waitForText("Échanger des fichiers")
        composeRule.onNode(hasText("Yuzu Haze") and isToggleable()).performScrollTo().assertIsOn()
        composeRule.onNode(hasText("Toutes les recettes") and isToggleable()).performScrollTo().assertIsOff()
        composeRule.onNodeWithText("Exporter un fichier").performScrollTo().assertIsEnabled()
    }

    @Test
    fun deletingFromTheDetailGoesBackToTheList() {
        click("Yuzu Haze")
        app.waitForText("Analyse de la recette")
        composeRule.onNodeWithContentDescription("Autres actions").performClick()
        click("Supprimer")
        click("Supprimer")

        app.waitForText("Aucune recette. Créez votre première recette.")
        assertTrue(app.storedRecipes().isEmpty())
    }
}
