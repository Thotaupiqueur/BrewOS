import XCTest
@testable import BrewCore

final class ValueRangeAndSearchTests: XCTestCase {

    func testValueRangeValidity() {
        XCTAssertTrue(ValueRange(min: 11, max: 16).isValid)
        XCTAssertTrue(ValueRange(min: 80.5).isValid)
        XCTAssertTrue(ValueRange(max: 4.5).isValid)
        XCTAssertTrue(ValueRange.exactly(3).isValid)
        XCTAssertFalse(ValueRange().isValid)
        XCTAssertFalse(ValueRange(min: 5, max: 1).isValid)
    }

    func testValueRangeContainsRespectsPresentBounds() {
        let both = ValueRange(min: 18, max: 26)
        XCTAssertTrue(both.contains(18))
        XCTAssertTrue(both.contains(26))
        XCTAssertFalse(both.contains(17.9))
        XCTAssertFalse(both.contains(26.1))
        XCTAssertTrue(ValueRange(min: 80.5).contains(90))
        XCTAssertFalse(ValueRange(min: 80.5).contains(80))
        XCTAssertTrue(ValueRange(max: 4.5).contains(0))
        XCTAssertFalse(ValueRange(max: 4.5).contains(5))
    }

    func testValueRangeCodableOmitsMissingBounds() throws {
        let data = try JSONEncoder().encode(ValueRange(min: 80.5))
        let decoded = try JSONDecoder().decode(ValueRange.self, from: data)
        XCTAssertEqual(decoded, ValueRange(min: 80.5))
        XCTAssertNil(decoded.max)
    }

    func testFoldIgnoresCaseAccentsAndTypographicApostrophes() {
        XCTAssertEqual(TextNormalizer.fold("Flocons d\u{2019}AVOINE"), "flocons d'avoine")
        XCTAssertEqual(TextNormalizer.fold("  Pêche   Éclatée "), "peche eclatee")
        XCTAssertEqual(TextNormalizer.fold("Hallertauer Magnum"), "hallertauer magnum")
    }

    func testTokens() {
        XCTAssertEqual(TextNormalizer.tokens("  Citra   hOUblon "), ["citra", "houblon"])
        XCTAssertTrue(TextNormalizer.tokens("   ").isEmpty)
    }
}
