import XCTest
import BrewCore
@testable import BrewOS

@MainActor
final class UnitPreferencesViewModelTests: XCTestCase {

    func testChangingUnitUpdatesProfileAndPreview() {
        let store = ProfileStore(repository: InMemoryUserProfileRepository())
        let viewModel = UnitPreferencesViewModel(store: store)
        XCTAssertTrue(viewModel.isMetric)
        let nb = QuantityFormatter.nbsp
        XCTAssertEqual(viewModel.previewRows.first { $0.title == "Température" }?.value, "66,5\(nb)°C")

        viewModel.set(\.temperature, to: .fahrenheit)
        XCTAssertFalse(viewModel.isMetric)
        XCTAssertEqual(store.profile.units.temperature, .fahrenheit)
        XCTAssertEqual(viewModel.previewRows.first { $0.title == "Température" }?.value, "151,7\(nb)°F")
    }

    func testResetRestoresMetricUnits() {
        let store = ProfileStore(repository: InMemoryUserProfileRepository())
        let viewModel = UnitPreferencesViewModel(store: store)
        viewModel.set(\.volume, to: .gallonsUS)
        viewModel.set(\.pressure, to: .psi)
        viewModel.resetToMetric()
        XCTAssertEqual(store.profile.units, .metric)
    }
}
