import XCTest
@testable import BrewCore

final class GrainBillCalculatorTests: XCTestCase {
    private let calculator = GrainBillCalculator()

    private func lines(_ values: [(String, Double)]) -> [GrainBillLine] {
        values.map { GrainBillLine(id: $0.0, name: $0.0, mass: .kilograms($0.1)) }
    }

    func testSharesAndTotal() throws {
        let outcome = try calculator.calculate(GrainBillInput(lines: lines([("a", 3), ("b", 1)])))
        XCTAssertEqual(outcome.value.totalMass.kilograms, 4, accuracy: 1e-12)
        XCTAssertEqual(outcome.value.shares[0].percent, 75, accuracy: 1e-9)
        XCTAssertEqual(outcome.value.shares[1].percent, 25, accuracy: 1e-9)
        XCTAssertNil(outcome.value.kilogramsPerLiter)
    }

    func testSharesSumTo100() throws {
        let outcome = try calculator.calculate(GrainBillInput(lines: lines([("a", 3.69), ("b", 0.432), ("c", 0.768), ("d", 0.6)])))
        XCTAssertEqual(outcome.value.shares.reduce(0) { $0 + $1.percent }, 100, accuracy: 1e-9)
        XCTAssertEqual(outcome.value.totalMass.kilograms, 5.49, accuracy: 1e-12)
    }

    func testReferenceValuesForYuzuHazeGrainBill() throws {
        // 3,690 + 0,432 + 0,768 + 0,600 = 5,490 kg ; Pilsner = 3,690 / 5,490 = 67,213 %
        let outcome = try calculator.calculate(GrainBillInput(
            lines: lines([("pilsner", 3.69), ("munich", 0.432), ("wheat", 0.768), ("oats", 0.6)]),
            finalVolume: .liters(20)))
        XCTAssertEqual(outcome.value.shares[0].percent, 67.2131, accuracy: 1e-3)
        XCTAssertEqual(outcome.value.kilogramsPerLiter ?? 0, 0.2745, accuracy: 1e-9)
    }

    func testExplanationIsProvided() throws {
        let outcome = try calculator.calculate(GrainBillInput(lines: lines([("a", 1)])))
        XCTAssertFalse(outcome.explanation.formula.isEmpty)
        XCTAssertEqual(outcome.explanation.inputs.count, 1)
        XCTAssertFalse(outcome.explanation.limitations.isEmpty)
        XCTAssertEqual(calculator.methodName, "Répartition massique")
    }

    func testRejectsEmptyNegativeAndZeroInputs() {
        XCTAssertThrowsError(try calculator.calculate(GrainBillInput(lines: [])))
        XCTAssertThrowsError(try calculator.calculate(GrainBillInput(lines: lines([("a", -1)]))))
        XCTAssertThrowsError(try calculator.calculate(GrainBillInput(lines: lines([("a", 0)]))))
        XCTAssertThrowsError(try calculator.calculate(GrainBillInput(lines: lines([("a", 1)]), finalVolume: .liters(0))))
    }
}
