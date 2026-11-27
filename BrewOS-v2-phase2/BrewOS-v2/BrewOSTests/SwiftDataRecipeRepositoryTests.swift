import XCTest
import SwiftData
@testable import BrewOS

@MainActor
final class SwiftDataRecipeRepositoryTests: XCTestCase {

    private func makeContainer() throws -> ModelContainer {
        try PersistenceController.makeContainer(inMemory: true)
    }

    func testRoundTripKeepsEveryField() throws {
        let container = try makeContainer()
        let original = BuiltInRecipes.yuzuHaze(now: TestFixtures.now)
        try SwiftDataRecipeRepository(context: ModelContext(container)).save(original)

        let reloaded = try SwiftDataRecipeRepository(context: ModelContext(container)).allRecipes()
        XCTAssertEqual(reloaded.count, 1)
        XCTAssertEqual(reloaded.first, original)
    }

    func testIngredientOrderIsPreserved() throws {
        let container = try makeContainer()
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients = (1...6).map {
            TestFixtures.ingredient(.additive, nil, "Ligne \($0)", Double($0), .grams, .boil)
        }
        let repository = SwiftDataRecipeRepository(context: ModelContext(container))
        try repository.save(recipe)
        XCTAssertEqual(try repository.allRecipes().first?.ingredients.map(\.name), recipe.ingredients.map(\.name))
    }

    func testSavingAgainReplacesIngredientsWithoutOrphans() throws {
        let container = try makeContainer()
        let context = ModelContext(container)
        let repository = SwiftDataRecipeRepository(context: context)
        var recipe = BuiltInRecipes.yuzuHaze(now: TestFixtures.now)
        try repository.save(recipe)

        recipe.ingredients = Array(recipe.ingredients.prefix(3))
        recipe.name = "Renommée"
        try repository.save(recipe)

        let reloaded = try repository.allRecipes()
        XCTAssertEqual(reloaded.count, 1)
        XCTAssertEqual(reloaded.first?.name, "Renommée")
        XCTAssertEqual(reloaded.first?.ingredients.count, 3)
        XCTAssertEqual(try context.fetch(FetchDescriptor<RecipeIngredientEntity>()).count, 3)
    }

    func testDeleteCascadesToIngredients() throws {
        let container = try makeContainer()
        let context = ModelContext(container)
        let repository = SwiftDataRecipeRepository(context: context)
        try repository.save(BuiltInRecipes.yuzuHaze(now: TestFixtures.now))
        try repository.delete(id: BuiltInRecipes.yuzuHazeID)

        XCTAssertTrue(try repository.allRecipes().isEmpty)
        XCTAssertEqual(try context.fetch(FetchDescriptor<RecipeIngredientEntity>()).count, 0)
    }

    func testFlagsAndOptionalValuesSurvive() throws {
        let container = try makeContainer()
        var recipe = TestFixtures.minimalRecipe()
        recipe.isFavorite = true
        recipe.difficulty = .advanced
        recipe.referenceStyleID = "bjcp2021.21C"
        recipe.lastViewedAt = TestFixtures.now
        recipe.process = ProcessParameters(mashTemperatureC: 65, mashDurationMinutes: 45, mashOutTemperatureC: nil,
                                           boilDurationMinutes: 90, fermentationTemperatureMinC: nil,
                                           fermentationTemperatureMaxC: 21)
        try SwiftDataRecipeRepository(context: ModelContext(container)).save(recipe)
        let reloaded = try XCTUnwrap(SwiftDataRecipeRepository(context: ModelContext(container)).allRecipes().first)
        XCTAssertEqual(reloaded, recipe)
        XCTAssertNil(reloaded.process.mashOutTemperatureC)
        XCTAssertNil(reloaded.targets.originalGravity)
    }
}
