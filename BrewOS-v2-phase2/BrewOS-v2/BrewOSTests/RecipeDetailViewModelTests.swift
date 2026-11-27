import XCTest
import BrewCore
@testable import BrewOS

@MainActor
final class RecipeDetailViewModelTests: XCTestCase {
    private let nb = QuantityFormatter.nbsp
    private var recipeStore: RecipeStore!
    private var profileStore: ProfileStore!
    private var catalogStore: CatalogStore!

    override func setUp() async throws {
        recipeStore = TestFixtures.recipeStore()
        profileStore = ProfileStore(repository: InMemoryUserProfileRepository())
        catalogStore = TestFixtures.catalogStore()
    }

    private func viewModel(_ id: UUID = BuiltInRecipes.yuzuHazeID) -> RecipeDetailViewModel {
        RecipeDetailViewModel(recipeID: id, recipeStore: recipeStore, catalogStore: catalogStore, profileStore: profileStore)
    }

    func testGeneralFactsUseTheFormatter() {
        let facts = viewModel().generalFacts
        XCTAssertEqual(facts.first { $0.title == "Volume conditionné" }?.value, "18\(nb)L")
        XCTAssertEqual(facts.first { $0.title == "Volume fermenté" }?.value, "20\(nb)L")
        XCTAssertEqual(facts.first { $0.title == "Style" }?.value, "Hazy Pale Ale")
        XCTAssertEqual(facts.first { $0.title == "Difficulté" }?.value, "Non définie")
    }

    func testDisplayFollowsUnitPreferences() {
        profileStore.update { $0.units.volume = .gallonsUS; $0.units.temperature = .fahrenheit }
        let vm = viewModel()
        XCTAssertEqual(vm.generalFacts.first { $0.title == "Volume conditionné" }?.value, "4,8\(nb)gal")
        XCTAssertEqual(vm.processFacts.first { $0.title == "Température d'empâtage" }?.value, "151,7\(nb)°F")
    }

    func testProcessAndTargetFacts() {
        let vm = viewModel()
        XCTAssertEqual(vm.processFacts.first { $0.title == "Mash-out" }?.value, "78\(nb)°C")
        XCTAssertEqual(vm.processFacts.first { $0.title == "Ébullition" }?.value, "60\(nb)min")
        XCTAssertEqual(vm.processFacts.first { $0.title == "Durée d'empâtage" }?.value, "Non défini")
        XCTAssertEqual(vm.processFacts.first { $0.title == "Fermentation" }?.value, "18\(nb)°C à 19\(nb)°C")
        XCTAssertEqual(vm.targetFacts.first { $0.title == "Densité initiale visée" }?.value, "1.055")
        XCTAssertEqual(vm.targetFacts.first { $0.title == "Densité finale visée" }?.value, "1.011 à 1.013")
    }

    func testIngredientGroupsAndAmounts() throws {
        let groups = viewModel().ingredientGroups
        XCTAssertEqual(groups.map(\.kind), [.malt, .hop, .yeast, .additive])
        let malts = try XCTUnwrap(groups.first { $0.kind == .malt }).rows
        XCTAssertEqual(malts[0].amountText, "3,69\(nb)kg")
        XCTAssertEqual(malts[1].amountText, "432\(nb)g")
        let hops = try XCTUnwrap(groups.first { $0.kind == .hop }).rows
        XCTAssertEqual(hops[0].amountText, "10,8\(nb)g")
        XCTAssertTrue(hops[1].detail.contains("Whirlpool"))
        XCTAssertTrue(hops[1].detail.contains("78\(nb)°C"))
        XCTAssertEqual(try XCTUnwrap(groups.first { $0.kind == .yeast }).rows[0].amountText, "À définir")
    }

    func testProvenanceIsShownPerIngredient() throws {
        let groups = viewModel().ingredientGroups
        let pilsner = try XCTUnwrap(groups.first { $0.kind == .malt }).rows[0]
        XCTAssertEqual(pilsner.provenance?.reliability, .manufacturer)
        XCTAssertEqual(pilsner.route, .catalogEntry(.malts, "malt.weyermann.premium-pilsner"))
        let munich = try XCTUnwrap(groups.first { $0.kind == .malt }).rows[1]
        XCTAssertEqual(munich.provenance?.isIndicative, true)
    }

    func testCustomIngredientHasNoProvenance() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients.append(TestFixtures.ingredient(.additive, nil, "Coriandre", 250, .milliliters, .boil))
        recipeStore.save(recipe)
        let rows = viewModel(recipe.id).ingredientGroups.first { $0.kind == .additive }?.rows
        XCTAssertNil(rows?.first?.provenance)
        XCTAssertNil(rows?.first?.route)
        XCTAssertEqual(rows?.first?.amountText, "250\(nb)mL")
    }

    func testGrainSectionComesFromTheBrewCoreCalculator() throws {
        let grain = try XCTUnwrap(viewModel().grainSection)
        XCTAssertEqual(grain.shares.count, 4, "les balles de riz ne sont pas comptées")
        XCTAssertEqual(grain.shares[0].name, "Pilsner")
        XCTAssertEqual(grain.shares[0].percentText, "67,2\(nb)%")
        XCTAssertEqual(grain.totalText, "5,49\(nb)kg")
        XCTAssertEqual(grain.perLiterText, "0,305\(nb)kg/L")
        XCTAssertEqual(grain.explanation.title, "Répartition des céréales")
        XCTAssertFalse(grain.explanation.limitations.isEmpty)
    }

    func testIssuesComeFromTheAnalyzer() {
        let issues = viewModel().issues
        XCTAssertFalse(issues.isEmpty)
        XCTAssertTrue(issues.allSatisfy { $0.severity < .warning })
    }

    func testActionsGoThroughTheStore() throws {
        let vm = viewModel()
        vm.toggleFavorite()
        XCTAssertEqual(recipeStore.recipe(id: BuiltInRecipes.yuzuHazeID)?.isFavorite, true)
        vm.markViewed()
        XCTAssertNotNil(recipeStore.recipe(id: BuiltInRecipes.yuzuHazeID)?.lastViewedAt)
        let copyID = try XCTUnwrap(vm.duplicate())
        XCTAssertNotNil(recipeStore.recipe(id: copyID))
        vm.delete()
        XCTAssertNil(vm.recipe)
        XCTAssertTrue(vm.generalFacts.isEmpty)
        XCTAssertNil(vm.grainSection)
    }
}
