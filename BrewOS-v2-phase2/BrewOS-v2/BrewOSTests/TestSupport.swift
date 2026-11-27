import Foundation
@testable import BrewOS

struct TestFailure: LocalizedError {
    var errorDescription: String? { "échec simulé" }
}

/// Dépôt de profil en mémoire pour tester `ProfileStore` sans SwiftData.
@MainActor
final class InMemoryUserProfileRepository: UserProfileRepository {
    var stored: UserProfile?
    var shouldFailOnSave = false
    var shouldFailOnLoad = false
    private(set) var saveCount = 0

    typealias Failure = TestFailure

    func loadOrCreate() throws -> UserProfile {
        if shouldFailOnLoad { throw TestFailure() }
        if let stored { return stored }
        let profile = UserProfile.makeDefault()
        stored = profile
        return profile
    }

    func save(_ profile: UserProfile) throws {
        if shouldFailOnSave { throw TestFailure() }
        saveCount += 1
        stored = profile
    }
}

/// Dépôt de recettes en mémoire.
@MainActor
final class InMemoryRecipeRepository: RecipeRepository {
    var stored: [UUID: Recipe] = [:]
    var shouldFailOnSave = false
    private(set) var saveCount = 0

    func allRecipes() throws -> [Recipe] {
        stored.values.sorted { $0.updatedAt > $1.updatedAt }
    }

    func save(_ recipe: Recipe) throws {
        if shouldFailOnSave { throw TestFailure() }
        saveCount += 1
        stored[recipe.id] = recipe
    }

    func delete(id: UUID) throws {
        stored[id] = nil
    }
}

enum TestFixtures {
    static let now = Date(timeIntervalSince1970: 1_800_000_000)

    /// Le catalogue réellement embarqué dans l'application.
    static func bundledCatalog() throws -> Catalog {
        try BundledCatalogRepository().loadCatalog()
    }

    @MainActor
    static func catalogStore() -> CatalogStore {
        CatalogStore(repository: BundledCatalogRepository())
    }

    @MainActor
    static func recipeStore(repository: InMemoryRecipeRepository = InMemoryRecipeRepository(),
                            tracker: any SeedTracker = InMemorySeedTracker()) -> RecipeStore {
        RecipeStore(repository: repository, seedTracker: tracker, now: { now })
    }

    static func ingredient(_ kind: IngredientKind, _ catalogID: String?, _ name: String, _ amount: Double?,
                           _ unit: AmountUnit, _ stage: IngredientStage,
                           timing: Int? = nil, temperature: Double? = nil, alpha: Double? = nil) -> RecipeIngredient {
        RecipeIngredient(kind: kind, catalogID: catalogID, name: name, amount: amount, unit: unit, stage: stage,
                         timingMinutes: timing, temperatureC: temperature, alphaAcidPercent: alpha)
    }

    /// Recette valide minimale (un malt de base, une levure, un volume), à compléter par chaque test.
    static func minimalRecipe() -> Recipe {
        var recipe = Recipe.empty(now: now)
        recipe.name = "Test"
        recipe.packagedVolumeLiters = 18
        recipe.fermenterVolumeLiters = 20
        recipe.ingredients = [
            ingredient(.malt, "malt.weyermann.premium-pilsner", "Pilsner", 4, .kilograms, .mash),
            ingredient(.yeast, "yeast.fermentis.safale-us-05", "US-05", 11, .grams, .fermentation)
        ]
        return recipe
    }
}
