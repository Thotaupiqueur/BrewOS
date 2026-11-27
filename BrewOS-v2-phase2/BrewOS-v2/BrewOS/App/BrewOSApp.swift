import SwiftUI
import SwiftData

@main
struct BrewOSApp: App {
    private let dependencies: AppDependencies
    @State private var profileStore: ProfileStore
    @State private var recipeStore: RecipeStore
    @State private var catalogStore: CatalogStore

    init() {
        let dependencies = AppDependencies.live()
        self.dependencies = dependencies
        _profileStore = State(initialValue: ProfileStore(repository: dependencies.profileRepository,
                                                         storageWarning: dependencies.storageWarning))
        _recipeStore = State(initialValue: RecipeStore(repository: dependencies.recipeRepository,
                                                       seedTracker: dependencies.seedTracker))
        _catalogStore = State(initialValue: CatalogStore(repository: dependencies.catalogRepository))
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(profileStore)
                .environment(recipeStore)
                .environment(catalogStore)
        }
        .modelContainer(dependencies.modelContainer)
    }
}
