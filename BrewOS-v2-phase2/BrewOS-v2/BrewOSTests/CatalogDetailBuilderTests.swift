import XCTest
import BrewCore
@testable import BrewOS

final class CatalogDetailBuilderTests: XCTestCase {
    private let nb = QuantityFormatter.nbsp
    private var catalog: Catalog!

    override func setUpWithError() throws {
        catalog = try TestFixtures.bundledCatalog()
    }

    private func builder(_ preferences: UnitPreferences = .metric) -> CatalogEntryDetailBuilder {
        CatalogEntryDetailBuilder(catalog: catalog, formatter: QuantityFormatter(preferences: preferences))
    }

    private func value(_ title: String, in detail: CatalogEntryDetail?) -> String? {
        detail?.facts.first { $0.title == title }?.value
    }

    func testVerifiedMaltShowsItsValuesAndSources() {
        let detail = builder().detail(category: .malts, id: "malt.weyermann.premium-pilsner")
        XCTAssertEqual(value("Couleur", in: detail), "2 à 3,5\(nb)EBC")
        XCTAssertEqual(value("Extrait (sur sec)", in: detail), "≥ 80,5\(nb)%")
        XCTAssertEqual(value("Humidité", in: detail), "≤ 4,5\(nb)%")
        XCTAssertEqual(detail?.provenance.reliability, .manufacturer)
        XCTAssertEqual(detail?.sources.count, 1)
    }

    func testColorFollowsUnitPreference() {
        var preferences = UnitPreferences.metric
        preferences.color = .srm
        let detail = builder(preferences).detail(category: .malts, id: "malt.weyermann.premium-pilsner")
        XCTAssertEqual(value("Couleur", in: detail), "1 à 1,8\(nb)SRM")
    }

    func testMissingValuesAreListedNeverEstimated() {
        let detail = builder().detail(category: .malts, id: "malt.generic.wheat-malt")
        XCTAssertNil(value("Couleur", in: detail))
        XCTAssertTrue(detail?.missing.contains("couleur") ?? false)
        XCTAssertTrue(detail?.missing.contains("pouvoir diastasique") ?? false)
        XCTAssertEqual(detail?.provenance.isIndicative, true)
        XCTAssertEqual(value("Repère indicatif", in: detail), "Risque de colmatage")
    }

    func testAngletWaterDoesNotInventAlkalinity() {
        let detail = builder().detail(category: .waters, id: "water.anglet.tap")
        XCTAssertEqual(value("Calcium (Ca²⁺)", in: detail), "42,2\(nb)mg/L")
        XCTAssertEqual(value("Magnésium (Mg²⁺)", in: detail), "7,34\(nb)mg/L")
        XCTAssertEqual(value("pH", in: detail), "7,8")
        XCTAssertEqual(value("Dureté totale", in: detail), "14,1\(nb)°f")
        XCTAssertNil(value("Alcalinité (TAC)", in: detail))
        XCTAssertTrue(detail?.missing.contains("alcalinité (tac)") ?? false)
        XCTAssertTrue(detail?.missing.contains { $0.hasPrefix("bicarbonates") } ?? false)
        XCTAssertEqual(detail?.provenance.reliability, .userEntered)
    }

    func testYeastTemperatureConvertsToFahrenheit() {
        var preferences = UnitPreferences.metric
        preferences.temperature = .fahrenheit
        let detail = builder(preferences).detail(category: .yeasts, id: "yeast.fermentis.safale-us-05")
        XCTAssertEqual(value("Température de fermentation", in: detail), "64,4 à 78,8\(nb)°F")
        XCTAssertEqual(value("Dosage fabricant", in: detail), "50 à 80\(nb)g/hL")
        XCTAssertEqual(detail?.sources.count, 2)
        XCTAssertTrue(detail?.missing.contains("tolérance à l'alcool") ?? false)
    }

    func testHopShowsManufacturerValues() {
        let detail = builder().detail(category: .hops, id: "hop.hallertauer.magnum")
        XCTAssertEqual(value("Acides alpha", in: detail), "11 à 16\(nb)%")
        XCTAssertEqual(value("Huiles totales", in: detail), "1,6 à 2,6\(nb)mL/100 g")
        XCTAssertEqual(detail?.sources.count, 2)
    }

    func testStyleDetailUsesGravityPreference() {
        let detail = builder().styleDetail(id: "bjcp2021.21C")
        XCTAssertEqual(value("Densité initiale (DI)", in: detail), "1.060 à 1.085")
        XCTAssertEqual(value("Alcool", in: detail), "6 à 9\(nb)%")
        XCTAssertEqual(detail?.subtitle, "BJCP 2021 · 21C · IPA")
        XCTAssertEqual(detail?.provenance.reliability, .bibliographic)

        var plato = UnitPreferences.metric
        plato.gravity = .plato
        XCTAssertTrue(value("Densité initiale (DI)", in: builder(plato).styleDetail(id: "bjcp2021.21C"))?.contains("°P") ?? false)
    }

    func testUnknownEntryReturnsNil() {
        XCTAssertNil(builder().detail(category: .hops, id: "inconnu"))
        XCTAssertNil(builder().styleDetail(id: "inconnu"))
    }
}
