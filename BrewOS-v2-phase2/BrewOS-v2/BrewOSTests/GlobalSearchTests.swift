import XCTest
@testable import BrewOS

final class GlobalSearchTests: XCTestCase {
    private var catalog: Catalog!
    private let recipes = [BuiltInRecipes.yuzuHaze(now: TestFixtures.now)]
    private let search = GlobalSearch()

    override func setUpWithError() throws {
        catalog = try TestFixtures.bundledCatalog()
    }

    private func results(_ query: String) -> [SearchResult] {
        search.search(query, recipes: recipes, catalog: catalog)
    }

    func testEmptyQueryReturnsNothing() {
        XCTAssertTrue(results("").isEmpty)
        XCTAssertTrue(results("   ").isEmpty)
    }

    func testFindsIngredientsAndRecipesUsingThem() {
        let found = results("citra")
        XCTAssertTrue(found.contains { $0.target == .catalog(.hops, "hop.citra") })
        XCTAssertTrue(found.contains { $0.target == .recipe(BuiltInRecipes.yuzuHazeID) })
    }

    func testRanksNamePrefixFirst() {
        XCTAssertEqual(results("citra").first?.target, .catalog(.hops, "hop.citra"))
    }

    func testIgnoresCaseAndAccents() {
        XCTAssertTrue(results("PECHE").contains { $0.target == .catalog(.hops, "hop.mosaic") })
        XCTAssertTrue(results("pêche").contains { $0.target == .catalog(.hops, "hop.mosaic") })
        XCTAssertTrue(results("FLOCONS D\u{2019}AVOINE").contains { $0.target == .catalog(.malts, "malt.generic.flaked-oats") })
    }

    func testFindsStylesAndRecipesByStyleName() {
        let found = results("hazy")
        XCTAssertTrue(found.contains { $0.target == .style("bjcp2021.21C") })
        XCTAssertTrue(found.contains { $0.target == .recipe(BuiltInRecipes.yuzuHazeID) })
    }

    func testAllWordsMustMatch() {
        XCTAssertFalse(results("premium pilsner").isEmpty)
        XCTAssertTrue(results("premium citra").isEmpty)
    }

    func testFindsWaterProfileAndAdditive() {
        XCTAssertTrue(results("anglet").contains { $0.target == .catalog(.waters, "water.anglet.tap") })
        XCTAssertTrue(results("yuzu").contains { $0.target == .catalog(.additives, "additive.yuzu") })
    }

    func testLimitsResultsPerKind() {
        var limited = GlobalSearch()
        limited.maxResultsPerKind = 1
        let found = limited.search("e", recipes: recipes, catalog: catalog)
        for kind in SearchResultKind.allCases {
            XCTAssertLessThanOrEqual(found.filter { $0.kind == kind }.count, 1)
        }
    }

    func testRouteMapping() {
        XCTAssertEqual(AppRoute(.recipe(BuiltInRecipes.yuzuHazeID)), .recipe(BuiltInRecipes.yuzuHazeID))
        XCTAssertEqual(AppRoute(.style("x")), .style("x"))
        XCTAssertEqual(AppRoute(.catalog(.hops, "h")), .catalogEntry(.hops, "h"))
    }
}
