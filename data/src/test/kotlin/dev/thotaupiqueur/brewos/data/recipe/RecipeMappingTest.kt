package dev.thotaupiqueur.brewos.data.recipe

import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.RecipeDifficulty
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class RecipeMappingTest {
    private val recipe = BuiltInRecipes.yuzuHaze(RecipeFixtures.now).copy(
        difficulty = RecipeDifficulty.ADVANCED,
        referenceStyleId = "bjcp2021.21C",
        plannedDurationHours = 5.5,
        isFavorite = true,
    )

    private fun stored() = RecipeWithIngredients(recipe.toEntity(), recipe.toIngredientEntities())

    @Test
    fun aRoundTripKeepsEveryField() {
        assertEquals(recipe, stored().toDomain())
    }

    @Test
    fun theYeastDetailsSurviveARoundTrip() {
        val detailed = recipe.copy(
            ingredients = recipe.ingredients.map {
                if (it.kind != IngredientKind.YEAST) {
                    it
                } else {
                    it.copy(
                        yeastForm = YeastPitchForm.STARTER, packageCount = 2, cellsPerPackageBillions = 100.0,
                        manufacturedOn = LocalDate.of(2026, 10, 1), starterVolumeLiters = 1.5, starterGravity = 1.036,
                    )
                }
            },
        )
        val stored = RecipeWithIngredients(detailed.toEntity(), detailed.toIngredientEntities())

        assertEquals(detailed, stored.toDomain())
        assertEquals("2026-10-01", detailed.toIngredientEntities().first { it.kind == "YEAST" }.manufacturedOn)
    }

    @Test
    fun theOrderOfTheLinesComesFromTheirPositionNotFromTheQuery() {
        val shuffled = RecipeWithIngredients(recipe.toEntity(), recipe.toIngredientEntities().reversed())

        assertEquals(recipe.ingredients, shuffled.toDomain().ingredients)
    }

    @Test
    fun undefinedValuesStayNull() {
        val yeast = recipe.toIngredientEntities().first { it.kind == "YEAST" }

        assertNull(yeast.amount)
        assertNull(recipe.toEntity().mashDurationMinutes)
    }

    /** These strings are in users' databases: renaming a value needs a migration. */
    @Test
    fun theStoredNamesAreFrozen() {
        assertEquals(listOf("MALT", "HOP", "YEAST", "ADDITIVE"), IngredientKind.entries.map { it.name })
        assertEquals(
            listOf("MASH", "FIRST_WORT", "BOIL", "WHIRLPOOL", "DRY_HOP", "FERMENTATION", "PACKAGING"),
            IngredientStage.entries.map { it.name },
        )
        assertEquals(listOf("GRAMS", "KILOGRAMS", "MILLILITERS", "LITERS"), AmountUnit.entries.map { it.name })
        assertEquals(listOf("BEGINNER", "INTERMEDIATE", "ADVANCED"), RecipeDifficulty.entries.map { it.name })
        assertEquals(listOf("DRY", "LIQUID", "PACK", "STARTER"), YeastPitchForm.entries.map { it.name })
    }

    @Test
    fun anUnknownStoredValueIsAnErrorNeverAReplacement() {
        val broken = listOf(
            stored().copy(ingredients = recipe.toIngredientEntities().map { it.copy(unit = "SPOONS") }),
            stored().copy(ingredients = recipe.toIngredientEntities().map { it.copy(kind = "?") }),
            stored().copy(ingredients = recipe.toIngredientEntities().map { it.copy(stage = "?") }),
            stored().copy(recipe = recipe.toEntity().copy(difficulty = "?")),
        )

        broken.forEach { assertThrows(IllegalArgumentException::class.java) { it.toDomain() } }
    }
}
