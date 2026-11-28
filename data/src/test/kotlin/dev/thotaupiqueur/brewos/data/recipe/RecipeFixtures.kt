package dev.thotaupiqueur.brewos.data.recipe

import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import java.time.Instant

internal object RecipeFixtures {
    val now: Instant = Instant.ofEpochSecond(1_800_000_000)

    private var counter = 0

    fun line(
        kind: IngredientKind,
        catalogId: String?,
        name: String,
        amount: Double?,
        unit: AmountUnit,
        stage: IngredientStage,
        timing: Int? = null,
        temperature: Double? = null,
        alpha: Double? = null,
    ) = RecipeIngredient(
        id = "line-${counter++}",
        kind = kind,
        name = name,
        stage = stage,
        catalogId = catalogId,
        amount = amount,
        unit = unit,
        timingMinutes = timing,
        temperatureC = temperature,
        alphaAcidPercent = alpha,
    )

    fun malt(catalogId: String?, name: String, kilograms: Double?) =
        line(IngredientKind.MALT, catalogId, name, kilograms, AmountUnit.KILOGRAMS, IngredientStage.MASH)

    /** One base malt, one yeast and the volumes: no warning, to be completed by each test. */
    fun minimalRecipe() = Recipe(
        id = "test",
        name = "Test",
        createdAt = now,
        packagedVolumeLiters = 18.0,
        fermenterVolumeLiters = 20.0,
        ingredients = listOf(
            malt("malt.weyermann.premium-pilsner", "Pilsner", 4.0),
            line(
                IngredientKind.YEAST, "yeast.fermentis.safale-us-05", "US-05", 11.0,
                AmountUnit.GRAMS, IngredientStage.FERMENTATION,
            ),
        ),
    )

    fun Recipe.adding(vararg lines: RecipeIngredient) = copy(ingredients = ingredients + lines)

    fun Recipe.replacing(index: Int, change: (RecipeIngredient) -> RecipeIngredient) =
        copy(ingredients = ingredients.mapIndexed { i, line -> if (i == index) change(line) else line })
}
