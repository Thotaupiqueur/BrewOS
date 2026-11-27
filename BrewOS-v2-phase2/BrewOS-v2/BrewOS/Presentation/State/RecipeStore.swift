import Foundation
import Observation

/// État partagé des recettes. Toute écriture passe par le dépôt avant d'être publiée.
@MainActor
@Observable
final class RecipeStore {
    private(set) var recipes: [Recipe] = []
    private(set) var errorMessage: String?

    @ObservationIgnored private let repository: any RecipeRepository
    @ObservationIgnored private let seedTracker: any SeedTracker
    @ObservationIgnored private let now: () -> Date

    init(repository: any RecipeRepository,
         seedTracker: any SeedTracker,
         now: @escaping () -> Date = { Date() }) {
        self.repository = repository
        self.seedTracker = seedTracker
        self.now = now
        seedBuiltInsIfNeeded()
        reload()
    }

    func recipe(id: UUID) -> Recipe? { recipes.first { $0.id == id } }

    func reload() {
        do {
            recipes = try repository.allRecipes()
        } catch {
            errorMessage = "Impossible de charger les recettes : \(error.localizedDescription)"
        }
    }

    /// Insère les recettes préchargées une seule fois : une recette supprimée par l'utilisateur n'est pas recréée.
    private func seedBuiltInsIfNeeded() {
        guard !seedTracker.hasSeeded(BuiltInRecipes.yuzuHazeSeedKey) else { return }
        do {
            let existing = try repository.allRecipes()
            if !existing.contains(where: { $0.id == BuiltInRecipes.yuzuHazeID }) {
                try repository.save(BuiltInRecipes.yuzuHaze(now: now()))
            }
            seedTracker.markSeeded(BuiltInRecipes.yuzuHazeSeedKey)
        } catch {
            errorMessage = "Impossible d'ajouter la recette préchargée : \(error.localizedDescription)"
        }
    }

    /// Enregistre la recette (création ou modification). Renvoie `false` en cas d'échec, sans rien publier.
    @discardableResult
    func save(_ recipe: Recipe) -> Bool {
        var updated = recipe
        updated.updatedAt = now()
        do {
            try repository.save(updated)
            errorMessage = nil
            reload()
            return true
        } catch {
            errorMessage = "Enregistrement impossible : \(error.localizedDescription)"
            return false
        }
    }

    func delete(id: UUID) {
        do {
            try repository.delete(id: id)
            errorMessage = nil
            reload()
        } catch {
            errorMessage = "Suppression impossible : \(error.localizedDescription)"
        }
    }

    func toggleFavorite(id: UUID) {
        guard var recipe = recipe(id: id) else { return }
        recipe.isFavorite.toggle()
        save(recipe)
    }

    @discardableResult
    func duplicate(id: UUID) -> Recipe? {
        guard let original = recipe(id: id) else { return nil }
        let copy = original.duplicated(now: now())
        return save(copy) ? copy : nil
    }

    func markViewed(id: UUID) {
        guard var recipe = recipe(id: id) else { return }
        recipe.lastViewedAt = now()
        do {
            try repository.save(recipe)
            reload()
        } catch {
            errorMessage = "Enregistrement impossible : \(error.localizedDescription)"
        }
    }

    func dismissError() { errorMessage = nil }
}
