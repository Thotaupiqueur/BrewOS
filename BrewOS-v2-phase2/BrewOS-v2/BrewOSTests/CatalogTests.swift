import XCTest
import BrewCore
@testable import BrewOS

/// Vérifie le catalogue réellement embarqué : provenance, valeurs sourcées, absence de valeurs inventées.
final class CatalogTests: XCTestCase {
    private var catalog: Catalog!

    override func setUpWithError() throws {
        catalog = try TestFixtures.bundledCatalog()
    }

    func testBundledCatalogLoadsAndPassesValidation() {
        XCTAssertFalse(catalog.catalogVersion.isEmpty)
        XCTAssertTrue(CatalogValidator.problems(in: catalog).isEmpty)
    }

    func testYuzuHazeIngredientsArePresent() {
        XCTAssertNotNil(catalog.malt(id: "malt.weyermann.premium-pilsner"))
        XCTAssertNotNil(catalog.malt(id: "malt.generic.munich-light"))
        XCTAssertNotNil(catalog.malt(id: "malt.generic.wheat-malt"))
        XCTAssertNotNil(catalog.malt(id: "malt.generic.flaked-oats"))
        XCTAssertEqual(catalog.malt(id: "malt.generic.rice-hulls")?.category, .hulls)
        XCTAssertNotNil(catalog.hop(id: "hop.hallertauer.magnum"))
        XCTAssertNotNil(catalog.hop(id: "hop.citra"))
        XCTAssertNotNil(catalog.hop(id: "hop.mosaic"))
        XCTAssertNotNil(catalog.yeast(id: "yeast.fermentis.safale-us-05"))
        XCTAssertNotNil(catalog.additive(id: "additive.yuzu"))
        XCTAssertNotNil(catalog.water(id: "water.anglet.tap"))
    }

    func testEveryEntryReferencesExistingSources() {
        var entries: [any CatalogEntry] = []
        entries.append(contentsOf: catalog.malts as [any CatalogEntry])
        entries.append(contentsOf: catalog.hops as [any CatalogEntry])
        entries.append(contentsOf: catalog.yeasts as [any CatalogEntry])
        entries.append(contentsOf: catalog.additives as [any CatalogEntry])
        entries.append(contentsOf: catalog.waterProfiles as [any CatalogEntry])
        entries.append(contentsOf: catalog.styles as [any CatalogEntry])
        XCTAssertFalse(entries.isEmpty)
        for entry in entries {
            XCTAssertFalse(entry.sourceIds.isEmpty, entry.id)
            for sourceId in entry.sourceIds {
                XCTAssertNotNil(catalog.sources[sourceId], "\(entry.id) → \(sourceId)")
            }
        }
    }

    func testManufacturerAndBibliographicSourcesAreDatedAndLinked() {
        for (id, source) in catalog.sources where source.reliability == .manufacturer || source.reliability == .bibliographic {
            XCTAssertNotNil(source.verifiedOn, id)
            XCTAssertNotNil(source.url, id)
        }
    }

    // MARK: Valeurs sourcées

    func testMagnumMatchesManufacturerSheets() throws {
        let magnum = try XCTUnwrap(catalog.hop(id: "hop.hallertauer.magnum"))
        XCTAssertEqual(magnum.alphaAcidPercent, ValueRange(min: 11, max: 16))
        XCTAssertEqual(magnum.betaAcidPercent, ValueRange(min: 5, max: 7))
        XCTAssertEqual(magnum.totalOilMlPer100g, ValueRange(min: 1.6, max: 2.6))
        XCTAssertEqual(catalog.provenance(of: magnum).reliability, .manufacturer)
    }

    func testCitraAndMosaicMatchHaasSheets() throws {
        let citra = try XCTUnwrap(catalog.hop(id: "hop.citra"))
        XCTAssertEqual(citra.alphaAcidPercent, ValueRange(min: 11, max: 13))
        XCTAssertEqual(citra.betaAcidPercent, ValueRange(min: 3.5, max: 4.5))
        let mosaic = try XCTUnwrap(catalog.hop(id: "hop.mosaic"))
        XCTAssertEqual(mosaic.alphaAcidPercent, ValueRange(min: 11.5, max: 13.5))
        XCTAssertEqual(mosaic.betaAcidPercent, ValueRange(min: 3.2, max: 3.9))
        XCTAssertEqual(mosaic.totalOilMlPer100g, ValueRange(min: 1.0, max: 1.5))
    }

    func testUS05MatchesFermentis() throws {
        let yeast = try XCTUnwrap(catalog.yeast(id: "yeast.fermentis.safale-us-05"))
        XCTAssertEqual(yeast.form, .dry)
        XCTAssertEqual(yeast.dosageGramsPerHectoliter, ValueRange(min: 50, max: 80))
        XCTAssertEqual(yeast.fermentationTemperatureC, ValueRange(min: 18, max: 26))
        XCTAssertEqual(yeast.apparentAttenuationPercent, ValueRange(min: 78, max: 82))
        XCTAssertNotNil(yeast.dataNotes, "la divergence entre révisions de fiche doit être documentée")
    }

    func testPremiumPilsnerMatchesWeyermannSpecification() throws {
        let malt = try XCTUnwrap(catalog.malt(id: "malt.weyermann.premium-pilsner"))
        XCTAssertEqual(malt.colorEBC, ValueRange(min: 2, max: 3.5))
        XCTAssertEqual(malt.extractDryBasisPercent, ValueRange(min: 80.5))
        XCTAssertEqual(malt.moisturePercent, ValueRange(max: 4.5))
        XCTAssertEqual(malt.kolbachIndexPercent, ValueRange(min: 37.5, max: 40))
    }

    func testStylesFollowBJCP2021() throws {
        let hazy = try XCTUnwrap(catalog.style(id: "bjcp2021.21C"))
        XCTAssertEqual(hazy.originalGravity, ValueRange(min: 1.060, max: 1.085))
        XCTAssertEqual(hazy.finalGravity, ValueRange(min: 1.010, max: 1.015))
        XCTAssertEqual(hazy.ibu, ValueRange(min: 25, max: 60))
        XCTAssertEqual(hazy.srm, ValueRange(min: 3, max: 7))
        XCTAssertEqual(hazy.abvPercent, ValueRange(min: 6.0, max: 9.0))
        let pale = try XCTUnwrap(catalog.style(id: "bjcp2021.18B"))
        XCTAssertEqual(pale.originalGravity, ValueRange(min: 1.045, max: 1.060))
        XCTAssertEqual(pale.abvPercent, ValueRange(min: 4.5, max: 6.2))
        XCTAssertEqual(catalog.provenance(of: hazy).reliability, .bibliographic)
        XCTAssertEqual(hazy.ebc.min ?? 0, 3 * 1.97, accuracy: 1e-9)
    }

    // MARK: Aucune valeur inventée

    func testGenericIngredientsAreIndicativeAndCarryNoTechnicalValues() throws {
        for id in ["malt.generic.munich-light", "malt.generic.wheat-malt", "malt.generic.flaked-oats", "malt.generic.rice-hulls"] {
            let malt = try XCTUnwrap(catalog.malt(id: id), id)
            XCTAssertTrue(catalog.provenance(of: malt).isIndicative, id)
            XCTAssertFalse(catalog.provenance(of: malt).isVerified, id)
            XCTAssertNil(malt.colorEBC, id)
            XCTAssertNil(malt.extractDryBasisPercent, id)
            XCTAssertNil(malt.diastaticPowerWK, id)
            XCTAssertNotNil(malt.dataNotes, id)
        }
        let yuzu = try XCTUnwrap(catalog.additive(id: "additive.yuzu"))
        XCTAssertTrue(catalog.provenance(of: yuzu).isIndicative)
    }

    func testAngletWaterIsExactAndAlkalinityIsNotInvented() throws {
        let water = try XCTUnwrap(catalog.water(id: "water.anglet.tap"))
        XCTAssertEqual(water.calciumMgPerL, 42.2)
        XCTAssertEqual(water.magnesiumMgPerL, 7.34)
        XCTAssertEqual(water.sodiumMgPerL, 11.4)
        XCTAssertEqual(water.sulfateMgPerL, 26)
        XCTAssertEqual(water.chlorideMgPerL, 14)
        XCTAssertEqual(water.ph, 7.8)
        XCTAssertEqual(water.totalHardnessFrenchDegrees, 14.1)
        XCTAssertNil(water.bicarbonateMgPerL)
        XCTAssertNil(water.alkalinityFrenchDegrees)
        let provenance = catalog.provenance(of: water)
        XCTAssertEqual(provenance.reliability, .userEntered)
        XCTAssertNil(provenance.verifiedOn)
    }

    func testProvenanceUsesTheWeakestSource() throws {
        var test = catalog!
        test.sources["strong"] = DataSource(title: "Fabricant", url: URL(string: "https://example.org"),
                                            verifiedOn: Date(), reliability: .manufacturer)
        test.sources["weak"] = DataSource(title: "Indicatif", reliability: .indicative)
        let entry = AdditiveEntry(id: "a", name: "A", category: "c", usageNotes: nil, sourceIds: ["strong", "weak"], dataNotes: "n")
        XCTAssertEqual(test.provenance(of: entry).reliability, .indicative)
        XCTAssertFalse(test.provenance(of: entry).isVerified)
    }
}
