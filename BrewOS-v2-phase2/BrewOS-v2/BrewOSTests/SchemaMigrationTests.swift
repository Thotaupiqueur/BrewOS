import XCTest
import SwiftData
import BrewCore
@testable import BrewOS

/// Vérifie que la migration V1 → V2 conserve les données existantes et que BrewOSSchemaV1 reste utilisable telle quelle.
@MainActor
final class SchemaMigrationTests: XCTestCase {

    func testPlanListsBothVersionsInOrder() {
        XCTAssertEqual(BrewOSMigrationPlan.schemas.count, 2)
        XCTAssertTrue(BrewOSMigrationPlan.schemas.first == BrewOSSchemaV1.self)
        XCTAssertTrue(BrewOSMigrationPlan.schemas.last == BrewOSSchemaV2.self)
        XCTAssertEqual(BrewOSMigrationPlan.stages.count, 1)
        XCTAssertEqual(BrewOSSchemaV1.versionIdentifier, Schema.Version(1, 0, 0))
        XCTAssertEqual(BrewOSSchemaV2.versionIdentifier, Schema.Version(2, 0, 0))
    }

    func testV1StoreMigratesToV2AndKeepsTheProfile() throws {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("brewos-migration-\(UUID().uuidString).store")
        defer {
            for suffix in ["", "-shm", "-wal"] { try? FileManager.default.removeItem(atPath: url.path + suffix) }
        }
        let profileID = UUID()
        let units = UnitPreferencesFixture.imperial

        // 1. Magasin créé avec le schéma V1, tel qu'il existait en phase 1.
        do {
            let v1 = Schema(versionedSchema: BrewOSSchemaV1.self)
            let container = try ModelContainer(for: v1, configurations: ModelConfiguration(schema: v1, url: url))
            let context = ModelContext(container)
            context.insert(BrewOSSchemaV1.UserProfileEntity(id: profileID, displayName: "Avant migration",
                                                           createdAt: Date(timeIntervalSince1970: 1_000),
                                                           avatarJPEG: Data([1, 2, 3]), units: units,
                                                           appearanceRaw: "dark", hapticsEnabled: false))
            try context.save()
        }

        // 2. Ouverture avec le schéma courant et le plan de migration.
        let v2 = Schema(versionedSchema: BrewOSSchemaV2.self)
        let migrated = try ModelContainer(for: v2, migrationPlan: BrewOSMigrationPlan.self,
                                          configurations: ModelConfiguration(schema: v2, url: url))
        let context = ModelContext(migrated)
        let profiles = try context.fetch(FetchDescriptor<ProfileEntity>())
        XCTAssertEqual(profiles.count, 1)
        let profile = try XCTUnwrap(profiles.first)
        XCTAssertEqual(profile.id, profileID)
        XCTAssertEqual(profile.displayName, "Avant migration")
        XCTAssertEqual(profile.avatarJPEG, Data([1, 2, 3]))
        XCTAssertEqual(profile.units, units)
        XCTAssertEqual(profile.appearanceRaw, "dark")
        XCTAssertFalse(profile.hapticsEnabled)

        // 3. Les nouvelles entités sont utilisables.
        let repository = SwiftDataRecipeRepository(context: context)
        try repository.save(BuiltInRecipes.yuzuHaze(now: TestFixtures.now))
        XCTAssertEqual(try repository.allRecipes().count, 1)
    }
}

private enum UnitPreferencesFixture {
    static var imperial: UnitPreferences {
        var p = UnitPreferences.metric
        p.volume = .gallonsUS
        p.temperature = .fahrenheit
        return p
    }
}
