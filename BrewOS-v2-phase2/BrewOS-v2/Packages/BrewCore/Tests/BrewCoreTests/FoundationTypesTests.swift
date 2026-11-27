import XCTest
@testable import BrewCore

final class FoundationTypesTests: XCTestCase {

    func testReadingKindsAreDistinct() {
        let theoretical = Reading<Double>.theoretical(1.055)
        let measured = Reading<Double>.measured(1.052, at: Date(timeIntervalSince1970: 0))
        XCTAssertEqual(theoretical.kind, .theoretical)
        XCTAssertNil(theoretical.recordedAt)
        XCTAssertEqual(measured.kind, .measured)
        XCTAssertNotNil(measured.recordedAt)
        XCTAssertEqual(Set(ReadingKind.allCases).count, 4)
    }

    func testReadingCodableRoundTrip() throws {
        let reading = Reading<Double>.corrected(1.0521, at: Date(timeIntervalSince1970: 1_000), note: "corrigée à 20 °C")
        let data = try JSONEncoder().encode(reading)
        XCTAssertEqual(try JSONDecoder().decode(Reading<Double>.self, from: data), reading)
    }

    func testExplanationAndOutcomeCodableRoundTrip() throws {
        let source = DataSource(title: "Fiche technique", reference: "v1", url: URL(string: "https://example.org/fiche"),
                                verifiedOn: Date(timeIntervalSince1970: 2_000), reliability: .manufacturer)
        let explanation = Explanation(title: "Exemple",
                                      formula: "a + b",
                                      inputs: [ExplainedInput(name: "a", value: "1", unit: "L", kind: .measured)],
                                      steps: ["a + b = 3"],
                                      assumptions: ["Hypothèse"],
                                      limitations: ["Limite"],
                                      references: [source])
        let outcome = CalculationOutcome(value: 3.0, explanation: explanation)
        let data = try JSONEncoder().encode(outcome)
        let decoded = try JSONDecoder().decode(CalculationOutcome<Double>.self, from: data)
        XCTAssertEqual(decoded, outcome)
        XCTAssertTrue(decoded.explanation.references[0].isVerified)
    }

    func testUnverifiedSource() {
        let source = DataSource(title: "Valeur courante", reliability: .indicative)
        XCTAssertFalse(source.isVerified)
        XCTAssertEqual(source.reliability.label, "Valeur indicative")
    }

    func testValidationIssueIdentityAndSeverityOrdering() {
        let a = ValidationIssue(code: "water.volume.exceedsCapacity", severity: .error,
                                message: "Volume trop grand", relatedFields: ["volume", "capacity"])
        XCTAssertEqual(a.id, "water.volume.exceedsCapacity|volume,capacity")
        XCTAssertTrue(ValidationSeverity.info < .warning)
        XCTAssertTrue(ValidationSeverity.warning < .error)
    }

    func testErrorsAreDescribedInFrench() {
        let e = BrewCoreError.missingData(name: "rendement")
        XCTAssertEqual(e.errorDescription, "Donnée manquante : rendement")
        XCTAssertEqual(e, BrewCoreError.missingData(name: "rendement"))
    }

    func testVersionIsDefined() {
        XCTAssertFalse(BrewCore.version.isEmpty)
    }
}
