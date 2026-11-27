import Foundation

/// Informations de version lues dans le bundle.
enum AppInfo {
    static var appVersion: String {
        let info = Bundle.main.infoDictionary
        let version = info?["CFBundleShortVersionString"] as? String ?? "?"
        let build = info?["CFBundleVersion"] as? String ?? "?"
        return "\(version) (\(build))"
    }

    /// Doit correspondre à `BrewOSSchemaV2.versionIdentifier`.
    static let schemaVersion = "2.0.0"
}
