import Foundation

/// Recettes préchargées. Elles restent des recettes ordinaires : modifiables, dupliquables, supprimables.
enum BuiltInRecipes {
    static let yuzuHazeID = UUID(uuidString: "6E1D2A7C-4B7A-4D3E-9C55-0A1B2C3D4E5F")!
    static let yuzuHazeSeedKey = "yuzuHaze.v1"

    /// « Yuzu Haze » : toutes les valeurs viennent de la recette fournie par l'utilisateur.
    /// Rien n'est estimé : la quantité de levure et les doses de yuzu restent non renseignées.
    static func yuzuHaze(now: Date = Date()) -> Recipe {
        Recipe(
            id: yuzuHazeID,
            name: "Yuzu Haze",
            summary: "Hazy Pale Ale au yuzu. Recette de référence, modifiable.",
            styleLabel: "Hazy Pale Ale",
            referenceStyleID: nil,
            packagedVolumeLiters: 18,
            fermenterVolumeLiters: 20,
            plannedDurationHours: nil,
            difficulty: nil,
            notes: "Volume fermenté d'environ 20 L, à ajuster selon les pertes réelles. « Hazy Pale Ale » n'est pas un style du BJCP : choisis un style de référence (par exemple Hazy IPA ou American Pale Ale) pour comparer.",
            isFavorite: false,
            isBuiltIn: true,
            createdAt: now,
            updatedAt: now,
            lastViewedAt: nil,
            process: ProcessParameters(mashTemperatureC: 66.5, mashDurationMinutes: nil, mashOutTemperatureC: 78,
                                       boilDurationMinutes: 60,
                                       fermentationTemperatureMinC: 18, fermentationTemperatureMaxC: 19),
            targets: RecipeTargets(originalGravity: 1.055, finalGravityMin: 1.011, finalGravityMax: 1.013),
            ingredients: [
                RecipeIngredient(kind: .malt, catalogID: "malt.weyermann.premium-pilsner", name: "Pilsner",
                                 amount: 3.690, unit: .kilograms, stage: .mash,
                                 note: "Gamme Weyermann à confirmer : la recette indique seulement « Pilsner »."),
                RecipeIngredient(kind: .malt, catalogID: "malt.generic.munich-light", name: "Munich Light",
                                 amount: 432, unit: .grams, stage: .mash),
                RecipeIngredient(kind: .malt, catalogID: "malt.generic.wheat-malt", name: "Malt de blé (Wheat Malt)",
                                 amount: 768, unit: .grams, stage: .mash),
                RecipeIngredient(kind: .malt, catalogID: "malt.generic.flaked-oats", name: "Flocons d'avoine",
                                 amount: 600, unit: .grams, stage: .mash),
                RecipeIngredient(kind: .malt, catalogID: "malt.generic.rice-hulls", name: "Balles de riz (rice hulls)",
                                 amount: 180, unit: .grams, stage: .mash),
                RecipeIngredient(kind: .hop, catalogID: "hop.hallertauer.magnum", name: "Magnum",
                                 amount: 10.8, unit: .grams, stage: .boil, timingMinutes: 60,
                                 note: "Dès le début de l'ébullition. Acide alpha : à relever sur l'étiquette du paquet."),
                RecipeIngredient(kind: .hop, catalogID: "hop.citra", name: "Citra",
                                 amount: 21, unit: .grams, stage: .whirlpool, timingMinutes: 20, temperatureC: 78),
                RecipeIngredient(kind: .hop, catalogID: "hop.mosaic", name: "Mosaic",
                                 amount: 15, unit: .grams, stage: .whirlpool, timingMinutes: 20, temperatureC: 78),
                RecipeIngredient(kind: .hop, catalogID: "hop.citra", name: "Citra",
                                 amount: 21, unit: .grams, stage: .dryHop),
                RecipeIngredient(kind: .hop, catalogID: "hop.mosaic", name: "Mosaic",
                                 amount: 15, unit: .grams, stage: .dryHop),
                RecipeIngredient(kind: .yeast, catalogID: "yeast.fermentis.safale-us-05", name: "SafAle US-05",
                                 amount: nil, unit: .grams, stage: .fermentation,
                                 note: "Quantité selon le protocole de dosage choisi (phase 3)."),
                RecipeIngredient(kind: .additive, catalogID: "additive.yuzu", name: "Yuzu",
                                 amount: nil, unit: .milliliters, stage: .packaging,
                                 note: "Dose à déterminer par essais sur un petit volume. Réserves prévues : jus pur 250 mL ; teinture 10 g de zeste dans 100 mL de vodka 40 %.")
            ])
    }
}
