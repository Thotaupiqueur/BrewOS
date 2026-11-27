import Foundation
import SwiftData

/// Racine de composition : c'est ici, et seulement ici, que l'on choisit les implémentations concrètes.
@MainActor
struct AppDependencies {
    let modelContainer: ModelContainer
    let profileRepository: any UserProfileRepository
    let recipeRepository: any RecipeRepository
    let catalogRepository: any CatalogRepository
    let seedTracker: any SeedTracker
    /// Renseigné si le stockage persistant n'a pas pu être ouvert et que l'app tourne en mémoire.
    let storageWarning: String?

    static func live() -> AppDependencies {
        do {
            let container = try PersistenceController.makeContainer(inMemory: false)
            return make(container: container, seedTracker: UserDefaultsSeedTracker(), warning: nil)
        } catch {
            // Dernier recours : l'app reste utilisable, mais l'utilisateur est prévenu que rien n'est conservé.
            let container = inMemoryContainer()
            return make(container: container, seedTracker: InMemorySeedTracker(),
                        warning: "Le stockage de l'appareil est indisponible : les données ne seront pas conservées. (\(error.localizedDescription))")
        }
    }

    static func inMemory() -> AppDependencies {
        make(container: inMemoryContainer(), seedTracker: InMemorySeedTracker(), warning: nil)
    }

    private static func make(container: ModelContainer, seedTracker: any SeedTracker, warning: String?) -> AppDependencies {
        AppDependencies(modelContainer: container,
                        profileRepository: SwiftDataUserProfileRepository(context: container.mainContext),
                        recipeRepository: SwiftDataRecipeRepository(context: container.mainContext),
                        catalogRepository: BundledCatalogRepository(),
                        seedTracker: seedTracker,
                        storageWarning: warning)
    }

    private static func inMemoryContainer() -> ModelContainer {
        do {
            return try PersistenceController.makeContainer(inMemory: true)
        } catch {
            fatalError("BrewOS : impossible de créer un conteneur SwiftData, même en mémoire : \(error)")
        }
    }
}

/// Suivi des recettes préchargées en mémoire (mode dégradé et tests).
final class InMemorySeedTracker: SeedTracker {
    private var keys: Set<String> = []
    func hasSeeded(_ key: String) -> Bool { keys.contains(key) }
    func markSeeded(_ key: String) { keys.insert(key) }
}
