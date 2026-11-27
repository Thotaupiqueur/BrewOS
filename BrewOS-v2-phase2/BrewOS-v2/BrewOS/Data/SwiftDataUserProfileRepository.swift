import Foundation
import SwiftData

@MainActor
final class SwiftDataUserProfileRepository: UserProfileRepository {
    private let context: ModelContext

    init(context: ModelContext) {
        self.context = context
    }

    func loadOrCreate() throws -> UserProfile {
        let descriptor = FetchDescriptor<ProfileEntity>(sortBy: [SortDescriptor(\.createdAt)])
        if let entity = try context.fetch(descriptor).first {
            return Self.makeProfile(from: entity)
        }
        let profile = UserProfile.makeDefault()
        context.insert(Self.makeEntity(from: profile))
        try context.save()
        return profile
    }

    func save(_ profile: UserProfile) throws {
        let id = profile.id
        let descriptor = FetchDescriptor<ProfileEntity>(predicate: #Predicate { $0.id == id })
        if let entity = try context.fetch(descriptor).first {
            entity.displayName = profile.displayName
            entity.createdAt = profile.createdAt
            entity.avatarJPEG = profile.avatarJPEG
            entity.units = profile.units
            entity.appearanceRaw = profile.appearance.rawValue
            entity.hapticsEnabled = profile.hapticsEnabled
        } else {
            context.insert(Self.makeEntity(from: profile))
        }
        try context.save()
    }

    // MARK: Mapping entité ⇄ domaine

    private static func makeProfile(from entity: ProfileEntity) -> UserProfile {
        UserProfile(id: entity.id,
                    displayName: entity.displayName,
                    createdAt: entity.createdAt,
                    avatarJPEG: entity.avatarJPEG,
                    units: entity.units,
                    appearance: AppearancePreference(rawValue: entity.appearanceRaw) ?? .system,
                    hapticsEnabled: entity.hapticsEnabled)
    }

    private static func makeEntity(from profile: UserProfile) -> ProfileEntity {
        ProfileEntity(id: profile.id,
                          displayName: profile.displayName,
                          createdAt: profile.createdAt,
                          avatarJPEG: profile.avatarJPEG,
                          units: profile.units,
                          appearanceRaw: profile.appearance.rawValue,
                          hapticsEnabled: profile.hapticsEnabled)
    }
}
