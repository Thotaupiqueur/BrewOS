import Foundation

@MainActor
protocol RecipeRepository {
    func allRecipes() throws -> [Recipe]
    /// Insère ou met à jour la recette (et remplace ses lignes d'ingrédients).
    func save(_ recipe: Recipe) throws
    func delete(id: UUID) throws
}

/// Mémoire des recettes préchargées déjà insérées, pour ne pas recréer une recette que l'utilisateur a supprimée.
protocol SeedTracker {
    func hasSeeded(_ key: String) -> Bool
    func markSeeded(_ key: String)
}

struct UserDefaultsSeedTracker: SeedTracker {
    var defaults: UserDefaults = .standard

    func hasSeeded(_ key: String) -> Bool { defaults.bool(forKey: "brewos.seed." + key) }
    func markSeeded(_ key: String) { defaults.set(true, forKey: "brewos.seed." + key) }
}
