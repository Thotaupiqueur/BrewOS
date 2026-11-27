import XCTest
@testable import BrewOS

@MainActor
final class RecipeListViewModelTests: XCTestCase {
    private var recipeStore: RecipeStore!
    private var viewModel: RecipeListViewModel!

    override func setUp() async throws {
        recipeStore = TestFixtures.recipeStore()
        let profile = ProfileStore(repository: InMemoryUserProfileRepository())
        viewModel = RecipeListViewModel(recipeStore: recipeStore, profileStore: profile)

        var alpha = TestFixtures.minimalRecipe()
        alpha.id = UUID()
        alpha.name = "Alpha"
        alpha.isFavorite = true
        recipeStore.save(alpha)

        var zeta = TestFixtures.minimalRecipe()
        zeta.id = UUID()
        zeta.name = "Zeta"
        recipeStore.save(zeta)
    }

    func testFilters() {
        XCTAssertEqual(viewModel.rows.count, 3)
        viewModel.filter = .favorites
        XCTAssertEqual(viewModel.rows.map(\.name), ["Alpha"])
        viewModel.filter = .builtIn
        XCTAssertEqual(viewModel.rows.map(\.name), ["Yuzu Haze"])
        viewModel.filter = .mine
        XCTAssertEqual(Set(viewModel.rows.map(\.name)), ["Alpha", "Zeta"])
    }

    func testSortByName() {
        viewModel.sort = .name
        XCTAssertEqual(viewModel.rows.map(\.name), ["Alpha", "Yuzu Haze", "Zeta"])
    }

    func testRowContent() throws {
        let yuzu = try XCTUnwrap(viewModel.rows.first { $0.name == "Yuzu Haze" })
        XCTAssertEqual(yuzu.volumeText, "18\(QuantityFormatter.nbsp)L conditionnés")
        XCTAssertEqual(yuzu.ingredientCount, 12)
        XCTAssertTrue(yuzu.isBuiltIn)
        XCTAssertEqual(yuzu.styleLabel, "Hazy Pale Ale")
    }

    func testActionsAreForwardedToTheStore() throws {
        let alpha = try XCTUnwrap(viewModel.rows.first { $0.name == "Alpha" })
        viewModel.toggleFavorite(id: alpha.id)
        XCTAssertEqual(recipeStore.recipe(id: alpha.id)?.isFavorite, false)
        viewModel.duplicate(id: alpha.id)
        XCTAssertEqual(viewModel.totalCount, 4)
        viewModel.delete(id: alpha.id)
        XCTAssertEqual(viewModel.totalCount, 3)
    }
}
