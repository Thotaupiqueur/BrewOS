import XCTest
@testable import BrewCore

final class FormattingTests: XCTestCase {
    private let nb = QuantityFormatter.nbsp
    private let metric = QuantityFormatter(preferences: .metric)

    func testVolume() {
        XCTAssertEqual(metric.volume(.liters(20.1)), "20,1\(nb)L")
        XCTAssertEqual(metric.volume(.liters(18)), "18\(nb)L")
        var us = UnitPreferences.metric
        us.volume = .gallonsUS
        XCTAssertEqual(QuantityFormatter(preferences: us).volume(.liters(20)), "5,3\(nb)gal")
    }

    func testMassSwitchesBetweenGramsAndKilograms() {
        XCTAssertEqual(metric.mass(.grams(432)), "432\(nb)g")
        XCTAssertEqual(metric.mass(.grams(10.8)), "10,8\(nb)g")
        XCTAssertEqual(metric.mass(.kilograms(3.69)), "3,69\(nb)kg")
        var imperial = UnitPreferences.metric
        imperial.mass = .pounds
        XCTAssertEqual(QuantityFormatter(preferences: imperial).mass(.kilograms(1)), "2,2\(nb)lb")
    }

    func testTemperature() {
        XCTAssertEqual(metric.temperature(.celsius(66.5)), "66,5\(nb)°C")
        var f = UnitPreferences.metric
        f.temperature = .fahrenheit
        XCTAssertEqual(QuantityFormatter(preferences: f).temperature(.celsius(66.5)), "151,7\(nb)°F")
    }

    func testGravityUsesDotForSpecificGravity() {
        XCTAssertEqual(metric.gravity(Gravity(specificGravity: 1.055)), "1.055")
        var p = UnitPreferences.metric
        p.gravity = .plato
        XCTAssertEqual(QuantityFormatter(preferences: p).gravity(Gravity(plato: 12)), "12,0\(nb)°P")
    }

    func testColor() {
        XCTAssertEqual(metric.color(BeerColor(ebc: 8.6)), "8,6\(nb)EBC")
        var p = UnitPreferences.metric
        p.color = .srm
        XCTAssertEqual(QuantityFormatter(preferences: p).color(BeerColor.srm(10)), "10\(nb)SRM")
    }

    func testPressureShowsReferenceWhenAsked() {
        let gauge = Pressure.bars(0.75, .gauge)
        XCTAssertEqual(metric.pressure(gauge), "0,75\(nb)bar")
        XCTAssertEqual(metric.pressure(gauge, showsReference: true), "0,75\(nb)bar (manométrique)")
        var p = UnitPreferences.metric
        p.pressure = .psi
        XCTAssertEqual(QuantityFormatter(preferences: p).pressure(gauge), "10,9\(nb)PSI")
    }
}
