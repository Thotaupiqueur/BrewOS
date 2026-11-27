import Foundation

enum ProfileNameError: Error, Equatable {
    case empty
    case tooLong(max: Int)

    var message: String {
        switch self {
        case .empty: return "Le nom ne peut pas être vide."
        case .tooLong(let max): return "Le nom ne peut pas dépasser \(max) caractères."
        }
    }
}

/// Règle métier : nom affiché du profil local.
enum ProfileNameValidator {
    static let maxLength = 40

    /// Renvoie le nom nettoyé (espaces de début et de fin retirés) ou l'erreur.
    static func validate(_ raw: String) -> Result<String, ProfileNameError> {
        let cleaned = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        if cleaned.isEmpty { return .failure(.empty) }
        if cleaned.count > maxLength { return .failure(.tooLong(max: maxLength)) }
        return .success(cleaned)
    }
}
