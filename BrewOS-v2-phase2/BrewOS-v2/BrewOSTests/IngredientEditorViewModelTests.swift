import XCTest
import BrewCore
@testable import BrewOS

@MainActor
final class IngredientEditorViewModelTests: XCTestCase {
    private var catalogStore: CatalogStore!

    override func setUp() async throws {
        catalogStore = TestFixtures.catalogStore()
    }

    private func editor(kind: IngredientKind = .hop) -> IngredientEditorViewModel {
        IngredientEditorViewModel(existing: nil, defaultKind: kind, catalogStore: catalogStore)
    }

    func testSelectingACatalogEntryFillsTheNameAndShowsTheAlphaRange() {
        let vm = editor()
        vm.catalogSelection = "hop.citra"
        vm.catalogSelectionChanged()
        XCTAssertEqual(vm.name, "Citra")
        XCTAssertEqual(vm.alphaHint, "Plage du fabricant : 11 à 13\(QuantityFormatter.nbsp)%")
        XCTAssertTrue(vm.choices.contains { $0.id == "hop.mosaic" })
    }

    func testAlphaHintIsNeverAppliedAutomatically() {
        let vm = editor()
        vm.catalogSelection = "hop.citra"
        vm.catalogSelectionChanged()
        XCTAssertEqual(vm.alphaText, "")
        vm.name = "Citra"
        XCTAssertNil(vm.build()?.alphaAcidPercent)
    }

    func testKindChangeResetsSelectionUnitAndStage() {
        let vm = editor(kind: .malt)
        XCTAssertEqual(vm.unit, .kilograms)
        XCTAssertEqual(vm.stage, .mash)
        vm.kind = .hop
        vm.kindChanged()
        XCTAssertEqual(vm.unit, .grams)
        XCTAssertEqual(vm.stage, .boil)
        XCTAssertEqual(vm.catalogSelection, "")
        XCTAssertEqual(vm.stageChoices, [.firstWort, .boil, .whirlpool, .dryHop])
    }

    func testStageControlsWhichFieldsAreShown() {
        let vm = editor()
        vm.stage = .boil
        XCTAssertTrue(vm.showsTiming); XCTAssertTrue(vm.showsAlpha)
        XCTAssertFalse(vm.showsTemperature); XCTAssertFalse(vm.showsDuration)
        vm.stage = .whirlpool
        XCTAssertTrue(vm.showsTemperature)
        vm.stage = .dryHop
        XCTAssertTrue(vm.showsDuration); XCTAssertFalse(vm.showsAlpha); XCTAssertFalse(vm.showsTiming)
    }

    func testStageChangeClearsIrrelevantFields() {
        let vm = editor()
        vm.stage = .whirlpool
        vm.temperatureText = "78"
        vm.timingText = "20"
        vm.stage = .dryHop
        vm.stageChanged()
        XCTAssertEqual(vm.temperatureText, "")
        XCTAssertEqual(vm.timingText, "")
    }

    func testValidation() {
        let vm = editor()
        XCTAssertFalse(vm.canSave)
        XCTAssertTrue(vm.errors.contains("Le nom est obligatoire."))
        vm.name = "Mon houblon"
        vm.amountText = "abc"
        XCTAssertTrue(vm.errors.contains { $0.contains("n'est pas un nombre") })
        vm.amountText = "0"
        XCTAssertFalse(vm.canSave, "une quantité renseignée doit être strictement positive")
        vm.amountText = "10,8"
        vm.alphaText = "80"
        XCTAssertFalse(vm.canSave)
        vm.alphaText = "12"
        XCTAssertTrue(vm.canSave)
    }

    func testBuildProducesTheExpectedLine() throws {
        let vm = editor()
        vm.catalogSelection = "hop.mosaic"
        vm.catalogSelectionChanged()
        vm.stage = .whirlpool
        vm.amountText = "15"
        vm.timingText = "20"
        vm.temperatureText = "78"
        vm.note = "  essai  "
        let line = try XCTUnwrap(vm.build())
        XCTAssertEqual(line.catalogID, "hop.mosaic")
        XCTAssertEqual(line.name, "Mosaic")
        XCTAssertEqual(line.amount, 15)
        XCTAssertEqual(line.unit, .grams)
        XCTAssertEqual(line.timingMinutes, 20)
        XCTAssertEqual(line.temperatureC, 78)
        XCTAssertEqual(line.note, "essai")
    }

    func testCustomIngredientHasNoCatalogID() throws {
        let vm = editor(kind: .additive)
        vm.name = "Coriandre"
        XCTAssertNil(try XCTUnwrap(vm.build()).catalogID)
    }

    func testEditingKeepsTheLineIdentityAndValues() throws {
        let existing = TestFixtures.ingredient(.hop, "hop.citra", "Citra", 21, .grams, .dryHop)
        let vm = IngredientEditorViewModel(existing: existing, catalogStore: catalogStore)
        XCTAssertFalse(vm.isNew)
        XCTAssertEqual(vm.amountText, "21")
        let rebuilt = try XCTUnwrap(vm.build())
        XCTAssertEqual(rebuilt.id, existing.id)
        XCTAssertEqual(rebuilt.stage, .dryHop)
    }
}
