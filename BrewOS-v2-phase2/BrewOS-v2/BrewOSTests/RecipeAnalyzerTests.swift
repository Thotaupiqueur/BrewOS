import XCTest
import BrewCore
@testable import BrewOS

final class RecipeAnalyzerTests: XCTestCase {
    private var catalog: Catalog!
    private let analyzer = RecipeAnalyzer()

    override func setUpWithError() throws {
        catalog = try TestFixtures.bundledCatalog()
    }

    private func codes(_ issues: [ValidationIssue]) -> [String] { issues.map(\.code) }

    private func issue(_ code: String, in issues: [ValidationIssue]) -> ValidationIssue? {
        issues.first { $0.code == code }
    }

    // MARK: Recette de référence

    func testYuzuHazeHasNoErrorOrWarning() {
        let issues = analyzer.analyze(BuiltInRecipes.yuzuHaze(now: TestFixtures.now), catalog: catalog)
        XCTAssertTrue(issues.filter { $0.severity >= .warning }.isEmpty,
                      "problèmes inattendus : \(issues.filter { $0.severity >= .warning }.map(\.code))")
    }

    func testYuzuHazeReportsWhatIsGenuinelyMissing() {
        let issues = analyzer.analyze(BuiltInRecipes.yuzuHaze(now: TestFixtures.now), catalog: catalog)
        let missingAmounts = issues.filter { $0.code == "ingredient.amount.missing" }.flatMap(\.relatedFields)
        XCTAssertTrue(missingAmounts.contains("SafAle US-05"))
        XCTAssertTrue(missingAmounts.contains("Yuzu"))
        XCTAssertNotNil(issue("hop.alpha.missing", in: issues))
        let indicative = issue("data.indicative", in: issues)
        XCTAssertNotNil(indicative)
        XCTAssertTrue(indicative?.relatedFields.contains("Munich Light") ?? false)
        XCTAssertEqual(indicative?.severity, .info)
    }

    func testIssuesAreSortedBySeverity() {
        var recipe = Recipe.empty(now: TestFixtures.now)
        recipe.name = "Vide"
        let issues = analyzer.analyze(recipe, catalog: catalog)
        XCTAssertEqual(issues.map(\.severity), issues.map(\.severity).sorted(by: >))
        XCTAssertEqual(issues.first?.severity, .error)
    }

    // MARK: Complétude et volumes

    func testEmptyRecipeIsReportedPrecisely() {
        var recipe = Recipe.empty(now: TestFixtures.now)
        recipe.name = "Vide"
        let found = codes(analyzer.analyze(recipe, catalog: catalog))
        XCTAssertTrue(found.contains("ingredients.malt.none"))
        XCTAssertTrue(found.contains("volume.packaged.missing"))
        XCTAssertTrue(found.contains("yeast.none"))
    }

    func testMinimalRecipeHasNoWarning() {
        let issues = analyzer.analyze(TestFixtures.minimalRecipe(), catalog: catalog)
        XCTAssertTrue(issues.filter { $0.severity >= .warning }.isEmpty, "\(codes(issues))")
    }

    func testFermenterVolumeBelowPackagedIsAnError() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.fermenterVolumeLiters = 15
        XCTAssertEqual(issue("volume.fermenter.belowPackaged", in: analyzer.analyze(recipe, catalog: catalog))?.severity, .error)
    }

    func testIngredientsWithoutBaseMaltOrCatalogEntry() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients[0] = TestFixtures.ingredient(.malt, "malt.generic.flaked-oats", "Avoine", 1, .kilograms, .mash)
        XCTAssertEqual(issue("ingredients.malt.noBase", in: analyzer.analyze(recipe, catalog: catalog))?.severity, .warning)

        recipe.ingredients[0] = TestFixtures.ingredient(.malt, nil, "Mon malt", 4, .kilograms, .mash)
        let issues = analyzer.analyze(recipe, catalog: catalog)
        XCTAssertEqual(issue("ingredients.malt.noBase", in: issues)?.severity, .info)
        XCTAssertNotNil(issue("ingredients.custom", in: issues))
    }

    func testMissingCatalogEntryIsFlagged() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients.append(TestFixtures.ingredient(.additive, "additive.disparu", "Épice", 5, .grams, .boil))
        XCTAssertEqual(issue("ingredient.catalog.notFound", in: analyzer.analyze(recipe, catalog: catalog))?.severity, .warning)
    }

    func testMissingAmountSeverityDependsOnKind() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients.append(TestFixtures.ingredient(.malt, "malt.generic.munich-light", "Munich", nil, .kilograms, .mash))
        recipe.ingredients[1].amount = nil
        let issues = analyzer.analyze(recipe, catalog: catalog).filter { $0.code == "ingredient.amount.missing" }
        XCTAssertEqual(issues.first { $0.relatedFields == ["Munich"] }?.severity, .warning)
        XCTAssertEqual(issues.first { $0.relatedFields == ["US-05"] }?.severity, .info)
    }

    // MARK: Houblons

    func testHopTimingAndWhirlpoolTemperature() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients.append(TestFixtures.ingredient(.hop, "hop.citra", "Citra", 20, .grams, .boil, alpha: 12))
        recipe.ingredients.append(TestFixtures.ingredient(.hop, "hop.mosaic", "Mosaic", 20, .grams, .whirlpool, timing: 20, alpha: 12))
        let found = codes(analyzer.analyze(recipe, catalog: catalog))
        XCTAssertTrue(found.contains("hop.timing.missing"))
        XCTAssertTrue(found.contains("hop.whirlpool.temperatureMissing"))
    }

    func testAlphaOutsideCatalogRangeIsOnlyInformational() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients.append(TestFixtures.ingredient(.hop, "hop.hallertauer.magnum", "Magnum", 10, .grams, .boil, timing: 60, alpha: 18))
        let found = issue("hop.alpha.outsideCatalogRange", in: analyzer.analyze(recipe, catalog: catalog))
        XCTAssertEqual(found?.severity, .info)
        recipe.ingredients[2].alphaAcidPercent = 13
        XCTAssertNil(issue("hop.alpha.outsideCatalogRange", in: analyzer.analyze(recipe, catalog: catalog)))
    }

    // MARK: Levure

    func testFermentationTemperatureOutsideYeastRange() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.process.fermentationTemperatureMinC = 10
        recipe.process.fermentationTemperatureMaxC = 12
        let found = issue("yeast.temperature.outsideRange", in: analyzer.analyze(recipe, catalog: catalog))
        XCTAssertEqual(found?.severity, .warning)
        XCTAssertTrue(found?.detail?.contains("18 à 26") ?? false)

        recipe.process.fermentationTemperatureMinC = 18
        recipe.process.fermentationTemperatureMaxC = 19
        XCTAssertNil(issue("yeast.temperature.outsideRange", in: analyzer.analyze(recipe, catalog: catalog)))
    }

    func testMultipleYeastsAndInvertedTemperatureRange() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients.append(TestFixtures.ingredient(.yeast, nil, "Autre", 5, .grams, .fermentation))
        recipe.process.fermentationTemperatureMinC = 20
        recipe.process.fermentationTemperatureMaxC = 18
        let found = codes(analyzer.analyze(recipe, catalog: catalog))
        XCTAssertTrue(found.contains("yeast.multiple"))
        XCTAssertTrue(found.contains("process.fermentation.inverted"))
    }

    // MARK: Composition des céréales (règles empiriques)

    func testFiltrationRiskWithoutHulls() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients[0].amount = 5
        recipe.ingredients.append(TestFixtures.ingredient(.malt, "malt.generic.wheat-malt", "Blé", 3, .kilograms, .mash))
        let found = issue("grain.filtrationRisk", in: analyzer.analyze(recipe, catalog: catalog))
        XCTAssertEqual(found?.severity, .warning)
        XCTAssertTrue(found?.detail?.contains("Règle empirique") ?? false)

        recipe.ingredients.append(TestFixtures.ingredient(.malt, "malt.generic.rice-hulls", "Balles de riz", 300, .grams, .mash))
        XCTAssertNil(issue("grain.filtrationRisk", in: analyzer.analyze(recipe, catalog: catalog)))
    }

    func testFiltrationRuleUsesTheConfiguredThreshold() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients[0].amount = 5
        recipe.ingredients.append(TestFixtures.ingredient(.malt, "malt.generic.wheat-malt", "Blé", 1, .kilograms, .mash))   // 16,7 %
        XCTAssertNil(issue("grain.filtrationRisk", in: analyzer.analyze(recipe, catalog: catalog)))
        var strict = RecipeAnalyzer()
        strict.thresholds.filtrationRiskMinShare = 0.10
        XCTAssertNotNil(issue("grain.filtrationRisk", in: strict.analyze(recipe, catalog: catalog)))
    }

    func testSpecialtyShareUsesCategoryFromCatalog() {
        var test = catalog!
        test.sources["src.test"] = DataSource(title: "Test", reliability: .indicative)
        test.malts.append(MaltEntry(id: "malt.test.crystal", name: "Crystal test", maker: nil, category: .crystal,
                                    colorEBC: nil, extractDryBasisPercent: nil, moisturePercent: nil,
                                    kolbachIndexPercent: nil, diastaticPowerWK: nil, usageNotes: nil, tags: [],
                                    sourceIds: ["src.test"], dataNotes: "Entrée de test."))
        var recipe = TestFixtures.minimalRecipe()
        recipe.ingredients[0].amount = 4
        recipe.ingredients.append(TestFixtures.ingredient(.malt, "malt.test.crystal", "Crystal", 1.5, .kilograms, .mash))  // 27 %
        XCTAssertEqual(issue("grain.specialtyShare", in: analyzer.analyze(recipe, catalog: test))?.severity, .warning)
        recipe.ingredients[2].amount = 0.5   // 11 %
        XCTAssertNil(issue("grain.specialtyShare", in: analyzer.analyze(recipe, catalog: test)))
    }

    // MARK: Objectifs et style

    func testGravityTargetsMustBeCoherent() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.targets = RecipeTargets(originalGravity: 1.050, finalGravityMin: 1.012, finalGravityMax: 1.010)
        var found = codes(analyzer.analyze(recipe, catalog: catalog))
        XCTAssertTrue(found.contains("target.fg.inverted"))

        recipe.targets = RecipeTargets(originalGravity: 1.050, finalGravityMin: 1.050, finalGravityMax: nil)
        found = codes(analyzer.analyze(recipe, catalog: catalog))
        XCTAssertTrue(found.contains("target.fg.aboveOG"))
    }

    func testReferenceStyleComparesOnlyTheoreticalTargets() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.referenceStyleID = "bjcp2021.21C"
        recipe.targets = RecipeTargets(originalGravity: 1.055, finalGravityMin: 1.011, finalGravityMax: 1.013)
        let issues = analyzer.analyze(recipe, catalog: catalog)
        XCTAssertEqual(issue("target.og.outsideStyle", in: issues)?.severity, .info)
        XCTAssertNil(issue("target.fg.outsideStyle", in: issues))
        XCTAssertNotNil(issue("style.comparison.pending", in: issues))

        recipe.targets.originalGravity = 1.070
        XCTAssertNil(issue("target.og.outsideStyle", in: analyzer.analyze(recipe, catalog: catalog)))
    }

    func testUnknownReferenceStyleIsFlagged() {
        var recipe = TestFixtures.minimalRecipe()
        recipe.referenceStyleID = "bjcp2021.inconnu"
        XCTAssertEqual(issue("style.reference.notFound", in: analyzer.analyze(recipe, catalog: catalog))?.severity, .warning)
    }
}
