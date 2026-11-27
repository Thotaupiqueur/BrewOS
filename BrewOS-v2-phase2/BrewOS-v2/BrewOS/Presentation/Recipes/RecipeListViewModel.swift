import Foundation
import Observation
import BrewCore

enum RecipeFilter: String, CaseIterable, Identifiable {
    case all, favorites, builtIn, mine

    var id: String { rawValue }

    var label: String {
        switch self {
        case .all: return "Toutes"
        case .favorites: return "Favoris"
        case .builtIn: return "Préchargées"
        case .mine: return "Mes recettes"
        }
    }
}

enum RecipeSort: String, CaseIterable, Identifiable {
    case recent, name

    var id: String { rawValue }
    var label: String { self == .recent ? "Plus récentes" : "Nom" }
}

struct RecipeRow: Identifiable, Equatable {
    var id: UUID
    var name: String
    var styleLabel: String
    var volumeText: String?
    var isFavorite: Bool
    var isBuiltIn: Bool
    var ingredientCount: Int
}

@MainActor
@Observable
final class RecipeListViewModel {
    var filter: RecipeFilter = .all
    var sort: RecipeSort = .recent

    private let recipeStore: RecipeStore
    private let profileStore: ProfileStore

    init(recipeStore: RecipeStore, profileStore: ProfileStore) {
        self.recipeStore = recipeStore
        self.profileStore = profileStore
    }

    var totalCount: Int { recipeStore.recipes.count }
    var errorMessage: String? { recipeStore.errorMessage }

    var rows: [RecipeRow] {
        let formatter = profileStore.formatter
        var recipes = recipeStore.recipes.filter { recipe in
            switch filter {
            case .all: return true
            case .favorites: return recipe.isFavorite
            case .builtIn: return recipe.isBuiltIn
            case .mine: return !recipe.isBuiltIn
            }
        }
        switch sort {
        case .recent: recipes.sort { $0.updatedAt > $1.updatedAt }
        case .name: recipes.sort { $0.name.localizedCaseInsensitiveCompare($1.name) == .orderedAscending }
        }
        return recipes.map { recipe in
            RecipeRow(id: recipe.id,
                      name: recipe.name,
                      styleLabel: recipe.styleLabel,
                      volumeText: recipe.packagedVolumeLiters.map { formatter.volume(.liters($0)) + " conditionnés" },
                      isFavorite: recipe.isFavorite,
                      isBuiltIn: recipe.isBuiltIn,
                      ingredientCount: recipe.ingredients.count)
        }
    }

    func toggleFavorite(id: UUID) { recipeStore.toggleFavorite(id: id) }
    func duplicate(id: UUID) { recipeStore.duplicate(id: id) }
    func delete(id: UUID) { recipeStore.delete(id: id) }
    func recipe(id: UUID) -> Recipe? { recipeStore.recipe(id: id) }
    func dismissError() { recipeStore.dismissError() }
}
