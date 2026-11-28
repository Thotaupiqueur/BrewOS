package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.ProcessParameters
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeTargets
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeDraftTest {
    private val now = Instant.ofEpochSecond(1_800_000_000)
    private val blank = Recipe("new", "", now)

    private fun draft() = RecipeDraft.of(blank)

    @Test
    fun theNameIsRequiredAndTrimmed() {
        assertEquals("Le nom est obligatoire.", draft().errors()[EditorField.NAME])
        assertNull(draft().toRecipe(blank))
        assertEquals("Ma recette", draft().copy(name = "  Ma recette  ").toRecipe(blank)!!.name)
    }

    @Test
    fun emptyFieldsStayUndefinedInsteadOfGettingDefaults() {
        val recipe = draft().copy(name = "Vide").toRecipe(blank)!!

        assertNull(recipe.packagedVolumeLiters)
        assertNull(recipe.fermenterVolumeLiters)
        assertNull(recipe.difficulty)
        assertNull(recipe.referenceStyleId)
        assertEquals(ProcessParameters(), recipe.process)
        assertEquals(RecipeTargets(), recipe.targets)
    }

    @Test
    fun numbersAcceptACommaOrAPoint() {
        val recipe = draft().copy(
            name = "Test",
            packagedVolume = "18,5",
            mashTemperature = " 66.5 ",
            boil = "60",
            originalGravity = "1.055",
        ).toRecipe(blank)!!

        assertEquals(18.5, recipe.packagedVolumeLiters!!, 0.0)
        assertEquals(66.5, recipe.process.mashTemperatureC!!, 0.0)
        assertEquals(60, recipe.process.boilDurationMinutes)
        assertEquals(1.055, recipe.targets.originalGravity!!, 0.0)
    }

    @Test
    fun invalidFieldsBlockTheRecipeAndSayWhy() {
        val draft = draft().copy(
            name = "Test",
            packagedVolume = "abc",
            mashTemperature = "150",
            originalGravity = "1.5",
            boil = "60,5",
            fermenterVolume = "NaN",
            duration = "1e3",
        )
        val errors = draft.errors()

        assertEquals("Ce n'est pas un nombre.", errors[EditorField.PACKAGED_VOLUME])
        assertEquals("Ce n'est pas un nombre.", errors[EditorField.FERMENTER_VOLUME])
        assertEquals("Ce n'est pas un nombre.", errors[EditorField.DURATION])
        assertEquals("Valeur attendue entre 0 et 100 °C.", errors[EditorField.MASH_TEMPERATURE])
        assertEquals("Valeur attendue entre 0.990 et 1.200.", errors[EditorField.ORIGINAL_GRAVITY])
        assertEquals("Saisissez un nombre entier.", errors[EditorField.BOIL])
        assertNull(draft.toRecipe(blank))
    }

    @Test
    fun openingAndSavingARecipeWithoutAChangeAltersNothing() {
        val yuzu = BuiltInRecipes.yuzuHaze(now)
        val precise = yuzu.copy(
            packagedVolumeLiters = 18.123456,
            plannedDurationHours = 1000.0,
            targets = RecipeTargets(1.0555, null, null),
        )

        listOf(yuzu, precise).forEach { recipe ->
            assertEquals(recipe, RecipeDraft.of(recipe).toRecipe(recipe))
        }
    }

    @Test
    fun fieldsArePrefilledAsABrewerWritesThem() {
        val draft = RecipeDraft.of(BuiltInRecipes.yuzuHaze(now))

        assertEquals("66,5", draft.mashTemperature)
        assertEquals("18", draft.packagedVolume)
        assertEquals("1.055", draft.originalGravity)
        assertEquals("", draft.mashDuration)
        assertTrue(draft.errors().isEmpty())
    }
}
