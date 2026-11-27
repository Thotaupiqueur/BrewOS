import XCTest
@testable import BrewOS

@MainActor
final class HomeViewModelTests: XCTestCase {
    private func date(hour: Int) -> Date {
        var components = DateComponents()
        components.year = 2026
        components.month = 11
        components.day = 19
        components.hour = hour
        return Calendar(identifier: .gregorian).date(from: components)!
    }

    private func makeViewModel(hour: Int, store: ProfileStore,
                               recipeStore: RecipeStore = TestFixtures.recipeStore()) -> HomeViewModel {
        HomeViewModel(store: store, recipeStore: recipeStore, now: { self.date(hour: hour) },
                      calendar: Calendar(identifier: .gregorian))
    }

    func testGreetingDependsOnTimeOfDay() {
        let store = ProfileStore(repository: InMemoryUserProfileRepository())
        store.update { $0.displayName = "Thomas" }
        XCTAssertEqual(makeViewModel(hour: 9, store: store).greeting, "Bonjour, Thomas")
        XCTAssertEqual(makeViewModel(hour: 17, store: store).greeting, "Bonjour, Thomas")
        XCTAssertEqual(makeViewModel(hour: 19, store: store).greeting, "Bonsoir, Thomas")
        XCTAssertEqual(makeViewModel(hour: 3, store: store).greeting, "Bonsoir, Thomas")
    }

    func testWarningsCombineStorageAndRuntimeErrors() {
        let repository = InMemoryUserProfileRepository()
        let store = ProfileStore(repository: repository, storageWarning: "Stockage indisponible")
        let viewModel = makeViewModel(hour: 10, store: store)
        XCTAssertEqual(viewModel.warnings, ["Stockage indisponible"])
        repository.shouldFailOnSave = true
        store.update { $0.displayName = "X" }
        XCTAssertEqual(viewModel.warnings.count, 2)
    }

    func testRecentRecipesAreTheMostRecentlyViewed() {
        let profile = ProfileStore(repository: InMemoryUserProfileRepository())
        let recipes = TestFixtures.recipeStore()
        let viewModel = makeViewModel(hour: 10, store: profile, recipeStore: recipes)
        XCTAssertTrue(viewModel.recentRecipes.isEmpty)
        XCTAssertEqual(viewModel.recipeCount, 1)

        recipes.markViewed(id: BuiltInRecipes.yuzuHazeID)
        XCTAssertEqual(viewModel.recentRecipes.map(\.id), [BuiltInRecipes.yuzuHazeID])
    }
}
