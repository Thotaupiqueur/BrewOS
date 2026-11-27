import XCTest
import BrewCore
@testable import BrewOS

@MainActor
final class ProfileStoreTests: XCTestCase {

    func testCreatesDefaultProfileOnFirstLaunch() {
        let repository = InMemoryUserProfileRepository()
        let store = ProfileStore(repository: repository)
        XCTAssertEqual(store.profile.displayName, UserProfile.defaultName)
        XCTAssertEqual(store.profile.units, .metric)
        XCTAssertNil(store.errorMessage)
        XCTAssertEqual(repository.stored, store.profile)
    }

    func testUpdatePersistsThenPublishes() {
        let repository = InMemoryUserProfileRepository()
        let store = ProfileStore(repository: repository)
        store.update { $0.displayName = "Thomas" }
        XCTAssertEqual(store.profile.displayName, "Thomas")
        XCTAssertEqual(repository.stored?.displayName, "Thomas")
        XCTAssertEqual(repository.saveCount, 1)
    }

    func testNoOpUpdateDoesNotSave() {
        let repository = InMemoryUserProfileRepository()
        let store = ProfileStore(repository: repository)
        store.update { _ in }
        XCTAssertEqual(repository.saveCount, 0)
    }

    func testFailedSaveKeepsPreviousStateAndReportsError() {
        let repository = InMemoryUserProfileRepository()
        let store = ProfileStore(repository: repository)
        repository.shouldFailOnSave = true
        store.update { $0.displayName = "Thomas" }
        XCTAssertEqual(store.profile.displayName, UserProfile.defaultName)
        XCTAssertNotNil(store.errorMessage)
        store.dismissError()
        XCTAssertNil(store.errorMessage)
    }

    func testLoadFailureFallsBackToDefaultAndReportsError() {
        let repository = InMemoryUserProfileRepository()
        repository.shouldFailOnLoad = true
        let store = ProfileStore(repository: repository)
        XCTAssertEqual(store.profile.displayName, UserProfile.defaultName)
        XCTAssertNotNil(store.errorMessage)
    }

    func testFormatterFollowsUnitPreferences() {
        let store = ProfileStore(repository: InMemoryUserProfileRepository())
        let nb = QuantityFormatter.nbsp
        XCTAssertEqual(store.formatter.volume(.liters(20)), "20\(nb)L")
        store.update { $0.units.volume = .gallonsUS }
        XCTAssertEqual(store.formatter.volume(.liters(20)), "5,3\(nb)gal")
    }
}
