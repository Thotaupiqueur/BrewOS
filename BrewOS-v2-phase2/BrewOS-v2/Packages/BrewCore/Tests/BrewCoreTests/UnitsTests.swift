import XCTest
@testable import BrewCore

final class UnitsTests: XCTestCase {

    // MARK: Volume

    func testGallonDefinitionIsExact() {
        XCTAssertEqual(Volume.gallonsUS(1).liters, 3.785411784, accuracy: 1e-12)
    }

    func testVolumeConversionsRoundTrip() {
        let v = Volume.liters(20)
        XCTAssertEqual(v.milliliters, 20_000, accuracy: 1e-9)
        XCTAssertEqual(Volume.gallonsUS(v.gallonsUS).liters, 20, accuracy: 1e-9)
        XCTAssertEqual(Volume.milliliters(250).liters, 0.25, accuracy: 1e-12)
    }

    func testQuantityArithmeticAndOrdering() {
        let a = Volume.liters(2)
        let b = Volume.liters(3)
        XCTAssertEqual((a + b).liters, 5, accuracy: 1e-12)
        XCTAssertEqual((b - a).liters, 1, accuracy: 1e-12)
        XCTAssertEqual((a * 4).liters, 8, accuracy: 1e-12)
        XCTAssertEqual((b / 2).liters, 1.5, accuracy: 1e-12)
        XCTAssertEqual(b / a, 1.5, accuracy: 1e-12)
        XCTAssertTrue(a < b)
        XCTAssertEqual(Volume.zero.liters, 0)
    }

    // MARK: Masse

    func testMassDefinitions() {
        XCTAssertEqual(Mass.pounds(1).kilograms, 0.45359237, accuracy: 1e-12)
        XCTAssertEqual(Mass.ounces(1).grams, 28.349523125, accuracy: 1e-9)
        XCTAssertEqual(Mass.grams(432).kilograms, 0.432, accuracy: 1e-12)
        XCTAssertEqual(Mass.pounds(1).ounces, 16, accuracy: 1e-9)
    }

    // MARK: Température

    func testTemperatureFixedPoints() {
        XCTAssertEqual(Temperature.celsius(0).fahrenheit, 32, accuracy: 1e-12)
        XCTAssertEqual(Temperature.celsius(100).fahrenheit, 212, accuracy: 1e-12)
        XCTAssertEqual(Temperature.fahrenheit(-40).celsius, -40, accuracy: 1e-12)
    }

    func testTemperatureDifferencesAreInDegrees() {
        let mash = Temperature.celsius(66.5)
        let strike = Temperature.celsius(69)
        XCTAssertEqual(strike - mash, 2.5, accuracy: 1e-12)
        XCTAssertEqual(mash.adding(degrees: 1.5).celsius, 68, accuracy: 1e-12)
        XCTAssertTrue(mash < strike)
    }

    // MARK: Pression

    func testPSIDefinition() {
        XCTAssertEqual(Pressure.bars(1, .gauge).psi, 14.503773773, accuracy: 1e-6)
        XCTAssertEqual(Pressure.psi(14.503773773, .gauge).bars, 1, accuracy: 1e-8)
    }

    func testGaugeAndAbsoluteAreDistinct() {
        let gauge = Pressure.bars(0.75, .gauge)
        XCTAssertEqual(gauge.absoluteBars, 1.76325, accuracy: 1e-9)
        XCTAssertEqual(gauge.converted(to: .absolute).bars, 1.76325, accuracy: 1e-9)
        let atmosphere = Pressure.bars(1.01325, .absolute)
        XCTAssertEqual(atmosphere.gaugeBars, 0, accuracy: 1e-12)
        XCTAssertEqual(gauge.converted(to: .gauge), gauge)
    }

    func testPressureOrderingUsesAbsoluteValue() {
        let gauge = Pressure.bars(0.5, .gauge)          // 1,51325 bar absolus
        let absolute = Pressure.bars(1.2, .absolute)
        XCTAssertTrue(absolute < gauge)
    }

    // MARK: Préférences

    func testDefaultPreferencesAreMetric() {
        let p = UnitPreferences.metric
        XCTAssertEqual(p.volume, .liters)
        XCTAssertEqual(p.mass, .metric)
        XCTAssertEqual(p.temperature, .celsius)
        XCTAssertEqual(p.gravity, .specificGravity)
        XCTAssertEqual(p.color, .ebc)
        XCTAssertEqual(p.pressure, .bar)
    }

    func testPreferencesCodableRoundTrip() throws {
        var p = UnitPreferences.metric
        p.volume = .gallonsUS
        p.gravity = .plato
        let data = try JSONEncoder().encode(p)
        XCTAssertEqual(try JSONDecoder().decode(UnitPreferences.self, from: data), p)
    }
}
