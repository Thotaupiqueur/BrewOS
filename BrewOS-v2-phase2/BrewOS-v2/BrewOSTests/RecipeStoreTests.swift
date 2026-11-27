import XCTest
@testable import BrewOS

@MainActor
final class RecipeStoreTests: XCTestCase {

    func testSeedsYuzuHazeOnFirstLaunchOnly() {
        let repository = InMemoryRecipeRepository()
        let tracker = InMemorySeedTracker()
        let first = TestFixtures.recipeStore(repository: repository, tracker: tracker)
        XCTAssertEqual(first.recipes.map(\.id), [BuiltInRecipes.yuzuHazeID])
        XCTAssertTrue(tracker.hasSeeded(BuiltInRecipes.yuzuHazeSeedKey))
        XCTAssertTrue(first.recipes[0].isBuiltIn)

        let second = TestFixtures.recipeStore(repository: repository, tracker: tracker)
        XCTAssertEqual(second.recipes.count, 1)
    }

    func testDeletedBuiltInRecipeIsNotRecreated() {
        let repository = InMemoryRecipeRepository()
        let tracker = InMemorySeedTracker()
        let store = TestFixtures.recipeStore(repository: repository, tracker: tracker)
        store.delete(id: BuiltInRecipes.yuzuHazeID)
        XCTAssertTrue(store.recipes.isEmpty)

        let relaunched = TestFixtures.recipeStore(repository: repository, tracker: tracker)
        XCTAssertTrue(relaunched.recipes.isEmpty)
    }

    func testSeedDoesNotOverwriteAnExistingEditedRecipe() throws {
        let repository = InMemoryRecipeRepository()
        var edited = BuiltInRecipes.yuzuHaze(now: TestFixtures.now)
        edited.name = "Ma version"
        try repository.save(edited)
        let store = TestFixtures.recipeStore(repository: repository)
        XCTAssertEqual(store.recipe(id: BuiltInRecipes.yuzuHazeID)?.name, "Ma version")
    }

    func testSaveStampsUpdatedAt() {
        let store = TestFixtures.recipeStore()
        var recipe = TestFixtures.minimalRecipe()
        recipe.updatedAt = .distantPast
        XCTAssertTrue(store.save(recipe))
        XCTAssertEqual(store.recipe(id: recipe.id)?.updatedAt, TestFixtures.now)
    }

    func testDuplicateCreatesIndependentCopy() throws {
        let store = TestFixtures.recipeStore()
        let copy = try XCTUnwrap(store.duplicate(id: BuiltInRecipes.yuzuHazeID))
        let original = try XCTUnwrap(store.recipe(id: BuiltInRecipes.yuzuHazeID))
        XCTAssertNotEqual(copy.id, original.id)
        XCTAssertEqual(copy.name, "Yuzu Haze (copie)")
        XCTAssertFalse(copy.isBuiltIn)
        XCTAssertEqual(copy.ingredients.count, original.ingredients.count)
        XCTAssertTrue(Set(copy.ingredients.map(\.id)).isDisjoint(with: Set(original.ingredients.map(\.id))))
        XCTAssertEqual(store.recipes.count, 2)
    }

    func testToggleFavoriteAndMarkViewed() {
        let store = TestFixtures.recipeStore()
        store.toggleFavorite(id: BuiltInRecipes.yuzuHazeID)
        XCTAssertEqual(store.recipe(id: BuiltInRecipes.yuzuHazeID)?.isFavorite, true)
        store.toggleFavorite(id: BuiltInRecipes.yuzuHazeID)
        XCTAssertEqual(store.recipe(id: BuiltInRecipes.yuzuHazeID)?.isFavorite, false)

        XCTAssertNil(store.recipe(id: BuiltInRecipes.yuzuHazeID)?.lastViewedAt)
        store.markViewed(id: BuiltInRecipes.yuzuHazeID)
        XCTAssertEqual(store.recipe(id: BuiltInRecipes.yuzuHazeID)?.lastViewedAt, TestFixtures.now)
    }

    func testFailedSaveReportsErrorAndPublishesNothing() {
        let repository = InMemoryRecipeRepository()
        let store = TestFixtures.recipeStore(repository: repository)
        repository.shouldFailOnSave = true
        XCTAssertFalse(store.save(TestFixtures.minimalRecipe()))
        XCTAssertNotNil(store.errorMessage)
        XCTAssertEqual(store.recipes.count, 1)
        store.dismissError()
        XCTAssertNil(store.errorMessage)
    }
}
