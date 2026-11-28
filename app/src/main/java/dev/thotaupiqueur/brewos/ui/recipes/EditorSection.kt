package dev.thotaupiqueur.brewos.ui.recipes

import androidx.annotation.StringRes
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind

/**
 * The tabs of the recipe editor, in brewing order. Each number field and each kind of ingredient
 * belongs to exactly one tab. Only the layout changes: the recipe model is the same (A-043).
 */
enum class EditorSection(
    @param:StringRes val title: Int,
    val fields: List<EditorField>,
    val kinds: List<IngredientKind>,
) {
    GENERAL(
        R.string.editor_tab_general,
        listOf(EditorField.PACKAGED_VOLUME, EditorField.FERMENTER_VOLUME, EditorField.DURATION),
        emptyList(),
    ),
    FERMENTABLES(
        R.string.editor_tab_fermentables,
        listOf(EditorField.MASH_TEMPERATURE, EditorField.MASH_DURATION, EditorField.MASH_OUT),
        listOf(IngredientKind.MALT),
    ),
    HOPS(R.string.editor_tab_hops, listOf(EditorField.BOIL), listOf(IngredientKind.HOP, IngredientKind.ADDITIVE)),
    YEAST(
        R.string.editor_tab_yeast,
        listOf(EditorField.FERMENTATION_MIN, EditorField.FERMENTATION_MAX),
        listOf(IngredientKind.YEAST),
    ),
    WATER_TARGETS(
        R.string.editor_tab_targets,
        listOf(EditorField.ORIGINAL_GRAVITY, EditorField.FINAL_GRAVITY_MIN, EditorField.FINAL_GRAVITY_MAX),
        emptyList(),
    ),
    ;

    /** Kind proposed for an ingredient added from this tab; it can still be changed. */
    val newIngredientKind: IngredientKind? get() = kinds.firstOrNull()

    companion object {
        fun of(errorKey: Any): EditorSection =
            if (errorKey is EditorField) entries.first { errorKey in it.fields } else GENERAL
    }
}

/** Number of errors per tab, so that a tab that is not shown still says it has some. */
fun errorCounts(errors: Map<Any, String>): Map<EditorSection, Int> =
    errors.keys.groupingBy(EditorSection::of).eachCount()
