import XCTest
@testable import BrewCore

final class GravityColorTests: XCTestCase {

    func testGravityPoints() {
        XCTAssertEqual(Gravity(specificGravity: 1.055).points, 55, accuracy: 1e-9)
        XCTAssertEqual(Gravity.points(55).specificGravity, 1.055, accuracy: 1e-12)
    }

    /// Repère classique : 12 °P correspondent à une densité d'environ 1.048.
    func testPlatoToSpecificGravityReference() {
        XCTAssertEqual(Gravity(plato: 12).specificGravity, 1.0484, accuracy: 0.0002)
    }

    func testSpecificGravityToPlatoReference() {
        XCTAssertEqual(Gravity(specificGravity: 1.048).plato, 12, accuracy: 0.1)
    }

    func testPlatoRoundTrip() {
        for plato in stride(from: 5.0, through: 20.0, by: 5.0) {
            XCTAssertEqual(Gravity(plato: plato).plato, plato, accuracy: 0.02, "°P = \(plato)")
        }
    }

    func testGravityOrdering() {
        XCTAssertTrue(Gravity(specificGravity: 1.010) < Gravity(specificGravity: 1.055))
    }

    // MARK: Couleur

    func testSRMToEBC() {
        XCTAssertEqual(BeerColor.srm(10).ebc, 19.7, accuracy: 1e-9)
        XCTAssertEqual(BeerColor.ebc(19.7).srm, 10, accuracy: 1e-9)
    }

    func testLovibondRelation() {
        // SRM = 1,3546 × L − 0,76  →  10 °L = 12,786 SRM
        XCTAssertEqual(BeerColor.lovibond(10).srm, 12.786, accuracy: 1e-9)
        XCTAssertEqual(BeerColor.lovibond(10).lovibond, 10, accuracy: 1e-9)
    }
}
