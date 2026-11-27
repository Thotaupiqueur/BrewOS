import XCTest
import SwiftData
@testable import BrewOS

@MainActor
final class SwiftDataUserProfileRepositoryTests: XCTestCase {

    func testFirstLoadCreatesAndPersistsProfile() throws {
        let container = try PersistenceController.makeContainer(inMemory: true)
        let first = SwiftDataUserProfileRepository(context: ModelContext(container))
        let created = try first.loadOrCreate()

        let second = SwiftDataUserProfileRepository(context: ModelContext(container))
        XCTAssertEqual(try second.loadOrCreate(), created)
    }

    func testSaveRoundTripKeepsAllFields() throws {
        let container = try PersistenceController.makeContainer(inMemory: true)
        let repository = SwiftDataUserProfileRepository(context: ModelContext(container))
        var profile = try repository.loadOrCreate()
        profile.displayName = "Thomas"
        profile.units.volume = .gallonsUS
        profile.units.gravity = .plato
        profile.appearance = .dark
        profile.hapticsEnabled = false
        profile.avatarJPEG = Data([0xFF, 0xD8, 0xFF])
        try repository.save(profile)

        let reloaded = try SwiftDataUserProfileRepository(context: ModelContext(container)).loadOrCreate()
        XCTAssertEqual(reloaded, profile)
    }

    func testSaveDoesNotDuplicateProfile() throws {
        let container = try PersistenceController.makeContainer(inMemory: true)
        let context = ModelContext(container)
        let repository = SwiftDataUserProfileRepository(context: context)
        var profile = try repository.loadOrCreate()
        profile.displayName = "A"
        try repository.save(profile)
        profile.displayName = "B"
        try repository.save(profile)
        XCTAssertEqual(try context.fetch(FetchDescriptor<ProfileEntity>()).count, 1)
    }
}
