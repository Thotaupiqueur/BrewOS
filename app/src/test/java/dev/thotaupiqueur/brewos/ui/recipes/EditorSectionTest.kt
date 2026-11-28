package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EditorSectionTest {
    @Test
    fun everyNumberFieldIsInExactlyOneSection() {
        EditorField.entries.forEach { field ->
            assertEquals(field.name, 1, EditorSection.entries.count { field in it.fields })
        }
    }

    @Test
    fun everyIngredientKindIsInExactlyOneSection() {
        IngredientKind.entries.forEach { kind ->
            assertEquals(kind.name, 1, EditorSection.entries.count { kind in it.kinds })
        }
    }

    @Test
    fun theSectionsFollowTheBrewingOrder() {
        assertEquals(
            listOf(
                EditorSection.GENERAL, EditorSection.FERMENTABLES, EditorSection.HOPS,
                EditorSection.YEAST, EditorSection.WATER_TARGETS,
            ),
            EditorSection.entries,
        )
        assertEquals(listOf(IngredientKind.MALT), EditorSection.FERMENTABLES.kinds)
        assertEquals(listOf(IngredientKind.HOP, IngredientKind.ADDITIVE), EditorSection.HOPS.kinds)
        assertEquals(listOf(IngredientKind.YEAST), EditorSection.YEAST.kinds)
        assertEquals(
            listOf(EditorField.FERMENTATION_MIN, EditorField.FERMENTATION_MAX),
            EditorSection.YEAST.fields,
        )
    }

    @Test
    fun errorsAreCountedPerSectionSoThatAHiddenTabShowsThem() {
        val errors = RecipeDraft(boil = "abc", originalGravity = "2", finalGravityMin = "0").errors()

        val counts = errorCounts(errors)

        assertEquals(1, counts[EditorSection.GENERAL]) // the name is missing
        assertEquals(1, counts[EditorSection.HOPS])
        assertEquals(2, counts[EditorSection.WATER_TARGETS])
        assertNull(counts[EditorSection.YEAST])
    }

    @Test
    fun anIngredientAddedFromASectionStartsWithItsFirstKind() {
        assertEquals(IngredientKind.MALT, EditorSection.FERMENTABLES.newIngredientKind)
        assertEquals(IngredientKind.HOP, EditorSection.HOPS.newIngredientKind)
        assertEquals(IngredientKind.YEAST, EditorSection.YEAST.newIngredientKind)
        assertNull(EditorSection.GENERAL.newIngredientKind)
    }
}
