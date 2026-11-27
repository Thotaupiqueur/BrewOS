import XCTest
@testable import BrewOS

final class CatalogValidatorTests: XCTestCase {

    private func baseDocument() -> [String: Any] {
        [
            "schemaVersion": 1,
            "catalogVersion": "test",
            "sources": [
                "s.ok": ["title": "Fiche", "url": "https://example.org", "verifiedOn": "2026-01-01", "reliability": "manufacturer"],
                "s.ind": ["title": "Indicatif", "reliability": "indicative"]
            ],
            "malts": [["id": "m1", "name": "Malt", "category": "base", "tags": [String](), "sourceIds": ["s.ok"]]],
            "hops": [Any](), "yeasts": [Any](), "additives": [Any](), "waterProfiles": [Any](), "styles": [Any]()
        ]
    }

    private func problems(for document: [String: Any], file: StaticString = #filePath, line: UInt = #line) throws -> [String] {
        let data = try JSONSerialization.data(withJSONObject: document)
        do {
            _ = try BundledCatalogRepository.makeCatalog(from: data)
            return []
        } catch CatalogError.validation(let problems) {
            return problems
        } catch {
            XCTFail("Erreur inattendue : \(error)", file: file, line: line)
            return []
        }
    }

    func testMinimalDocumentIsValid() throws {
        XCTAssertEqual(try problems(for: baseDocument()), [])
    }

    func testRejectsEntryWithoutSource() throws {
        var doc = baseDocument()
        doc["malts"] = [["id": "m1", "name": "Malt", "category": "base", "tags": [String](), "sourceIds": [String]()]]
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("aucune source") })
    }

    func testRejectsUnknownSource() throws {
        var doc = baseDocument()
        doc["malts"] = [["id": "m1", "name": "Malt", "category": "base", "tags": [String](), "sourceIds": ["nope"]]]
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("source inconnue") })
    }

    func testRejectsDuplicateIdentifiers() throws {
        var doc = baseDocument()
        let malt: [String: Any] = ["id": "m1", "name": "Malt", "category": "base", "tags": [String](), "sourceIds": ["s.ok"]]
        doc["malts"] = [malt, malt]
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("Identifiant en double") })
    }

    func testRejectsInvalidRange() throws {
        var doc = baseDocument()
        doc["malts"] = [["id": "m1", "name": "Malt", "category": "base", "tags": [String](),
                         "colorEBC": ["min": 5, "max": 1], "sourceIds": ["s.ok"]]]
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("plage invalide") })
    }

    func testRejectsNegativeValue() throws {
        var doc = baseDocument()
        doc["malts"] = [["id": "m1", "name": "Malt", "category": "base", "tags": [String](),
                         "colorEBC": ["min": -1], "sourceIds": ["s.ok"]]]
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("négatif") })
    }

    func testRejectsVerifiedSourceWithoutDateOrURL() throws {
        var doc = baseDocument()
        doc["sources"] = ["s.ok": ["title": "Fiche", "reliability": "manufacturer"]]
        let found = try problems(for: doc)
        XCTAssertTrue(found.contains { $0.contains("sans date de vérification") })
        XCTAssertTrue(found.contains { $0.contains("sans URL") })
    }

    func testRejectsIndicativeEntryWithoutExplanatoryNote() throws {
        var doc = baseDocument()
        doc["malts"] = [["id": "m1", "name": "Malt", "category": "base", "tags": [String](), "sourceIds": ["s.ind"]]]
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("sans note") })
        doc["malts"] = [["id": "m1", "name": "Malt", "category": "base", "tags": [String](), "sourceIds": ["s.ind"],
                         "dataNotes": "Origine expliquée."]]
        XCTAssertEqual(try problems(for: doc), [])
    }

    func testRejectsUnreadableVerificationDate() throws {
        var doc = baseDocument()
        doc["sources"] = ["s.ok": ["title": "Fiche", "url": "https://example.org", "verifiedOn": "hier", "reliability": "manufacturer"]]
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("date de vérification illisible") })
    }

    func testRejectsUnsupportedSchemaVersion() throws {
        var doc = baseDocument()
        doc["schemaVersion"] = 99
        XCTAssertTrue(try problems(for: doc).contains { $0.contains("Version de schéma") })
    }

    func testReportsUnreadableJSON() {
        XCTAssertThrowsError(try BundledCatalogRepository.makeCatalog(from: Data("pas du json".utf8))) { error in
            guard case CatalogError.decoding = error else { return XCTFail("attendu : decoding, reçu : \(error)") }
        }
    }

    func testMissingResourceIsReported() {
        let repository = BundledCatalogRepository(resourceName: "inexistant")
        XCTAssertThrowsError(try repository.loadCatalog()) { error in
            XCTAssertEqual(error as? CatalogError, .resourceMissing("inexistant.json"))
        }
    }

    func testCatalogStoreExposesTheErrorInsteadOfInventingData() {
        let store = CatalogStore(repository: BundledCatalogRepository(resourceName: "inexistant"))
        XCTAssertFalse(store.isAvailable)
        XCTAssertNotNil(store.loadError)
        XCTAssertEqual(store.catalog, .empty)
    }
}
