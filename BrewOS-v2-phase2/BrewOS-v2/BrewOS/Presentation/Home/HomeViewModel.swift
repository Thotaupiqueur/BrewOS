import Foundation
import Observation
import BrewCore

@MainActor
@Observable
final class HomeViewModel {
    private let store: ProfileStore
    private let recipeStore: RecipeStore
    private let now: () -> Date
    private let calendar: Calendar

    init(store: ProfileStore, recipeStore: RecipeStore, now: @escaping () -> Date = { Date() },
         calendar: Calendar = .current) {
        self.store = store
        self.recipeStore = recipeStore
        self.now = now
        self.calendar = calendar
    }

    /// Les trois recettes consultées le plus récemment.
    var recentRecipes: [Recipe] {
        recipeStore.recipes
            .filter { $0.lastViewedAt != nil }
            .sorted { ($0.lastViewedAt ?? .distantPast) > ($1.lastViewedAt ?? .distantPast) }
            .prefix(3)
            .map { $0 }
    }

    var recipeCount: Int { recipeStore.recipes.count }

    var displayName: String { store.profile.displayName }
    var avatarJPEG: Data? { store.profile.avatarJPEG }

    var greeting: String {
        let hour = calendar.component(.hour, from: now())
        let salutation = (hour >= 18 || hour < 5) ? "Bonsoir" : "Bonjour"
        return "\(salutation), \(store.profile.displayName)"
    }

    var memberSinceText: String {
        let style = Date.FormatStyle(date: .long, time: .none).locale(Locale(identifier: "fr_FR"))
        return "Profil local créé le " + store.profile.createdAt.formatted(style)
    }

    /// Avertissements à afficher en tête d'écran (stockage indisponible, erreur d'enregistrement).
    var warnings: [String] {
        [store.storageWarning, store.errorMessage, recipeStore.errorMessage].compactMap { $0 }
    }

    var appVersionText: String { AppInfo.appVersion }
    var brewCoreVersionText: String { BrewCore.version }
    var schemaVersionText: String { AppInfo.schemaVersion }
}
