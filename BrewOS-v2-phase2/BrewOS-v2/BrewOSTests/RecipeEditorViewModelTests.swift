import XCTest
@testable import BrewOS

@MainActor
final class RecipeEditorViewModelTests: XCTestCase {
    private var recipeStore: RecipeStore!
    private var catalogStore: CatalogStore!

    override func setUp() async throws {
        recipeStore = TestFixtures.recipeStore()
        catalogStore = TestFixtures.catalogStore()
    }

    private func newEditor() -> RecipeEditorViewModel {
        RecipeEditorViewModel(recipe: nil, recipeStore: recipeStore, catalogStore: catalogStore, now: TestFixtures.now)
    }

    func testNewRecipeRequiresAName() {
        let editor = newEditor()
        XCTAssertTrue(editor.isNew)
        XCTAssertFalse(editor.canSave)
        XCTAssertEqual(editor.error(for: .name), "Le nom est obligatoire.")
        editor.name = "  Ma recette  "
        XCTAssertTrue(editor.canSave)
        XCTAssertEqual(editor.buildRecipe()?.name, "Ma recette")
    }

    func testEmptyFieldsStayUndefinedInsteadOfGettingDefaults() throws {
        let editor = newEditor()
        editor.name = "Vide"
        let recipe = try XCTUnwrap(editor.buildRecipe())
        XCTAssertNil(recipe.packagedVolumeLiters)
        XCTAssertNil(recipe.fermenterVolumeLiters)
        XCTAssertEqual(recipe.process, .none)
        XCTAssertEqual(recipe.targets, .none)
        XCTAssertNil(recipe.difficulty)
        XCTAssertNil(recipe.referenceStyleID)
    }

    func testNumbersAcceptCommaAndAreParsed() throws {
        let editor = newEditor()
        editor.name = "Test"
        editor.packagedVolumeText = "18,5"
        editor.mashTemperatureText = "66,5"
        editor.boilText = "60"
        editor.originalGravityText = "1.055"
        let recipe = try XCTUnwrap(editor.buildRecipe())
        XCTAssertEqual(recipe.packagedVolumeLiters, 18.5)
        XCTAssertEqual(recipe.process.mashTemperatureC, 66.5)
        XCTAssertEqual(recipe.process.boilDurationMinutes, 60)
        XCTAssertEqual(recipe.targets.originalGravity, 1.055)
    }

    func testInvalidNumbersBlockSavingWithAnExplanation() {
        let editor = newEditor()
        editor.name = "Test"
        editor.packagedVolumeText = "abc"
        editor.mashTemperatureText = "150"
        editor.originalGravityText = "1.5"
        XCTAssertFalse(editor.canSave)
        XCTAssertNil(editor.buildRecipe())
        XCTAssertEqual(editor.error(for: .packagedVolume), "Ce n'est pas un nombre.")
        XCTAssertTrue(editor.error(for: .mashTemperature)?.contains("entre") ?? false)
        XCTAssertNotNil(editor.error(for: .originalGravity))
        XCTAssertFalse(editor.save())
        XCTAssertEqual(recipeStore.recipes.count, 1, "seule la recette préchargée existe")
    }

    func testIngredientsCanBeAddedReplacedAndRemoved() {
        let editor = newEditor()
        editor.name = "Test"
        var line = TestFixtures.ingredient(.malt, nil, "Malt", 1, .kilograms, .mash)
        editor.upsert(line)
        XCTAssertEqual(editor.ingredients.count, 1)
        line.amount = 2
        editor.upsert(line)
        XCTAssertEqual(editor.ingredients.count, 1)
        XCTAssertEqual(editor.ingredients[0].amount, 2)
        XCTAssertEqual(editor.ingredients(of: .malt).count, 1)
        editor.removeIngredient(id: line.id)
        XCTAssertTrue(editor.ingredients.isEmpty)
    }

    func testSaveCreatesTheRecipeInTheStore() throws {
        let editor = newEditor()
        editor.name = "Nouvelle"
        editor.styleLabel = "IPA"
        editor.referenceStyleID = "bjcp2021.21A"
        editor.difficulty = .intermediate
        editor.upsert(TestFixtures.ingredient(.malt, "malt.weyermann.premium-pilsner", "Pilsner", 4, .kilograms, .mash))
        XCTAssertTrue(editor.save())
        let saved = try XCTUnwrap(recipeStore.recipes.first { $0.name == "Nouvelle" })
        XCTAssertEqual(saved.styleLabel, "IPA")
        XCTAssertEqual(saved.referenceStyleID, "bjcp2021.21A")
        XCTAssertEqual(saved.difficulty, .intermediate)
        XCTAssertEqual(saved.ingredients.count, 1)
    }

    func testEditingExistingRecipeDetectsChanges() throws {
        let original = try XCTUnwrap(recipeStore.recipe(id: BuiltInRecipes.yuzuHazeID))
        let editor = RecipeEditorViewModel(recipe: original, recipeStore: recipeStore, catalogStore: catalogStore)
        XCTAssertFalse(editor.isNew)
        XCTAssertFalse(editor.hasChanges)
        XCTAssertFalse(editor.canSave)
        XCTAssertEqual(editor.mashTemperatureText, "66,5")
        XCTAssertEqual(editor.originalGravityText, "1,055")

        editor.name = "Yuzu Haze v2"
        XCTAssertTrue(editor.hasChanges)
        XCTAssertTrue(editor.canSave)
        XCTAssertTrue(editor.save())
        XCTAssertEqual(recipeStore.recipe(id: BuiltInRecipes.yuzuHazeID)?.name, "Yuzu Haze v2")
        XCTAssertEqual(recipeStore.recipe(id: BuiltInRecipes.yuzuHazeID)?.ingredients.count, original.ingredients.count)
    }

    func testStyleChoicesComeFromTheCatalog() {
        let names = newEditor().styleChoices.map(\.name)
        XCTAssertTrue(names.contains("21C · Hazy IPA"))
        XCTAssertEqual(names, names.sorted())
    }
}
