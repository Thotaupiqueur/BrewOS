import XCTest
@testable import BrewOS

final class BuiltInRecipesTests: XCTestCase {
    private let recipe = BuiltInRecipes.yuzuHaze(now: TestFixtures.now)

    private func lines(_ kind: IngredientKind) -> [RecipeIngredient] { recipe.ingredients(of: kind) }

    func testIdentityAndVolumes() {
        XCTAssertEqual(recipe.id, BuiltInRecipes.yuzuHazeID)
        XCTAssertEqual(recipe.name, "Yuzu Haze")
        XCTAssertTrue(recipe.isBuiltIn)
        XCTAssertEqual(recipe.packagedVolumeLiters, 18)
        XCTAssertEqual(recipe.fermenterVolumeLiters, 20)
        XCTAssertNil(recipe.referenceStyleID)
    }

    func testGrainBillMatchesTheReferenceRecipe() {
        let malts = lines(.malt)
        XCTAssertEqual(malts.count, 5)
        XCTAssertEqual(malts[0].mass?.kilograms ?? 0, 3.690, accuracy: 1e-9)
        XCTAssertEqual(malts[1].mass?.grams ?? 0, 432, accuracy: 1e-9)
        XCTAssertEqual(malts[2].mass?.grams ?? 0, 768, accuracy: 1e-9)
        XCTAssertEqual(malts[3].mass?.grams ?? 0, 600, accuracy: 1e-9)
        XCTAssertEqual(malts[4].mass?.grams ?? 0, 180, accuracy: 1e-9)
    }

    func testHopSchedule() {
        let hops = lines(.hop)
        XCTAssertEqual(hops.count, 5)
        XCTAssertEqual(hops[0].name, "Magnum")
        XCTAssertEqual(hops[0].amount, 10.8)
        XCTAssertEqual(hops[0].stage, .boil)
        XCTAssertEqual(hops[0].timingMinutes, 60)

        let whirlpool = hops.filter { $0.stage == .whirlpool }
        XCTAssertEqual(whirlpool.map(\.name), ["Citra", "Mosaic"])
        XCTAssertEqual(whirlpool.map(\.amount), [21, 15])
        XCTAssertTrue(whirlpool.allSatisfy { $0.temperatureC == 78 && $0.timingMinutes == 20 })

        let dryHop = hops.filter { $0.stage == .dryHop }
        XCTAssertEqual(dryHop.map(\.name), ["Citra", "Mosaic"])
        XCTAssertEqual(dryHop.map(\.amount), [21, 15])
    }

    func testProcessAndTargets() {
        XCTAssertEqual(recipe.process.mashTemperatureC, 66.5)
        XCTAssertEqual(recipe.process.mashOutTemperatureC, 78)
        XCTAssertEqual(recipe.process.boilDurationMinutes, 60)
        XCTAssertEqual(recipe.process.fermentationTemperatureMinC, 18)
        XCTAssertEqual(recipe.process.fermentationTemperatureMaxC, 19)
        XCTAssertEqual(recipe.targets.originalGravity, 1.055)
        XCTAssertEqual(recipe.targets.finalGravityMin, 1.011)
        XCTAssertEqual(recipe.targets.finalGravityMax, 1.013)
    }

    func testNothingIsInventedForUndefinedQuantities() {
        let yeast = lines(.yeast)
        XCTAssertEqual(yeast.count, 1)
        XCTAssertNil(yeast[0].amount, "la dose de levure dépend du protocole choisi (phase 3)")
        XCTAssertNil(lines(.additive)[0].amount, "la dose de yuzu se détermine par essais")
        XCTAssertTrue(lines(.hop).allSatisfy { $0.alphaAcidPercent == nil }, "l'acide alpha réel se lit sur l'étiquette")
    }

    func testEveryCatalogReferenceResolves() throws {
        let catalog = try TestFixtures.bundledCatalog()
        for line in recipe.ingredients {
            let id = try XCTUnwrap(line.catalogID, line.name)
            let exists: Bool
            switch line.kind {
            case .malt: exists = catalog.malt(id: id) != nil
            case .hop: exists = catalog.hop(id: id) != nil
            case .yeast: exists = catalog.yeast(id: id) != nil
            case .additive: exists = catalog.additive(id: id) != nil
            }
            XCTAssertTrue(exists, "\(line.name) → \(id)")
        }
    }

    func testDuplicatedCopyIsAnOrdinaryRecipe() {
        let copy = recipe.duplicated(now: TestFixtures.now)
        XCTAssertNotEqual(copy.id, recipe.id)
        XCTAssertFalse(copy.isBuiltIn)
        XCTAssertEqual(copy.name, "Yuzu Haze (copie)")
    }
}
