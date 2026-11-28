package dev.thotaupiqueur.brewos.domain.recipe

import java.time.Instant

/** Preloaded recipes. They are ordinary recipes: they can be edited, duplicated and deleted. */
object BuiltInRecipes {
    const val YUZU_HAZE_ID = "6e1d2a7c-4b7a-4d3e-9c55-0a1b2c3d4e5f"
    const val YUZU_HAZE_SEED_KEY = "yuzuHaze.v1"

    /**
     * Every value comes from the recipe supplied by the user. Nothing is estimated: the yeast amount
     * and the yuzu doses stay undefined.
     */
    fun yuzuHaze(now: Instant): Recipe {
        val lines = listOf(
            malt("malt.weyermann.premium-pilsner", "Pilsner", 3.690, AmountUnit.KILOGRAMS).copy(
                note = "Gamme Weyermann à confirmer : la recette indique seulement « Pilsner ».",
            ),
            malt("malt.generic.munich-light", "Munich Light", 432.0),
            malt("malt.generic.wheat-malt", "Malt de blé (Wheat Malt)", 768.0),
            malt("malt.generic.flaked-oats", "Flocons d'avoine", 600.0),
            malt("malt.generic.rice-hulls", "Balles de riz (rice hulls)", 180.0),
            hop("hop.hallertauer.magnum", "Magnum", 10.8, IngredientStage.BOIL).copy(
                timingMinutes = 60,
                note = "Dès le début de l'ébullition. Acide alpha : à relever sur l'étiquette du paquet.",
            ),
            hop("hop.citra", "Citra", 21.0, IngredientStage.WHIRLPOOL).copy(timingMinutes = 20, temperatureC = 78.0),
            hop("hop.mosaic", "Mosaic", 15.0, IngredientStage.WHIRLPOOL).copy(timingMinutes = 20, temperatureC = 78.0),
            hop("hop.citra", "Citra", 21.0, IngredientStage.DRY_HOP),
            hop("hop.mosaic", "Mosaic", 15.0, IngredientStage.DRY_HOP),
            RecipeIngredient(
                id = "",
                kind = IngredientKind.YEAST,
                name = "SafAle US-05",
                stage = IngredientStage.FERMENTATION,
                catalogId = "yeast.fermentis.safale-us-05",
                note = "Quantité à définir selon le protocole de dosage choisi.",
            ),
            RecipeIngredient(
                id = "",
                kind = IngredientKind.ADDITIVE,
                name = "Yuzu",
                stage = IngredientStage.PACKAGING,
                catalogId = "additive.yuzu",
                unit = AmountUnit.MILLILITERS,
                note = "Dose à déterminer par essais sur un petit volume. Réserves prévues : jus pur 250 mL ; " +
                    "teinture 10 g de zeste dans 100 mL de vodka 40 %.",
            ),
        )
        return Recipe(
            id = YUZU_HAZE_ID,
            name = "Yuzu Haze",
            createdAt = now,
            summary = "Hazy Pale Ale au yuzu. Recette de référence, modifiable.",
            styleLabel = "Hazy Pale Ale",
            packagedVolumeLiters = 18.0,
            fermenterVolumeLiters = 20.0,
            notes = "Volume fermenté d'environ 20 L, à ajuster selon les pertes réelles. « Hazy Pale Ale » " +
                "n'est pas un style du BJCP : choisissez un style de référence (par exemple Hazy IPA ou " +
                "American Pale Ale) pour comparer.",
            isBuiltIn = true,
            process = ProcessParameters(
                mashTemperatureC = 66.5,
                mashOutTemperatureC = 78.0,
                boilDurationMinutes = 60,
                fermentationTemperatureMinC = 18.0,
                fermentationTemperatureMaxC = 19.0,
            ),
            targets = RecipeTargets(originalGravity = 1.055, finalGravityMin = 1.011, finalGravityMax = 1.013),
            ingredients = lines.mapIndexed { index, line -> line.copy(id = "$YUZU_HAZE_ID/$index") },
        )
    }

    private fun malt(catalogId: String, name: String, amount: Double, unit: AmountUnit = AmountUnit.GRAMS) =
        RecipeIngredient(
            id = "",
            kind = IngredientKind.MALT,
            name = name,
            stage = IngredientStage.MASH,
            catalogId = catalogId,
            amount = amount,
            unit = unit,
        )

    private fun hop(catalogId: String, name: String, grams: Double, stage: IngredientStage) =
        RecipeIngredient(
            id = "",
            kind = IngredientKind.HOP,
            name = name,
            stage = stage,
            catalogId = catalogId,
            amount = grams,
        )
}
