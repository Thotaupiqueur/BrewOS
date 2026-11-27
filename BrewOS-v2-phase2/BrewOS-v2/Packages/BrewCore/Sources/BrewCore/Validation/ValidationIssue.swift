import Foundation

public enum ValidationSeverity: Int, Codable, Comparable, CaseIterable, Sendable {
    case info
    case warning
    case error

    public static func < (lhs: ValidationSeverity, rhs: ValidationSeverity) -> Bool { lhs.rawValue < rhs.rawValue }

    public var label: String {
        switch self {
        case .info: return "Information"
        case .warning: return "Attention"
        case .error: return "Erreur"
        }
    }
}

/// Un constat de validation explicable : jamais un simple « invalide ».
public struct ValidationIssue: Identifiable, Hashable, Codable, Sendable {
    /// Code stable, destiné aux tests et à la documentation (par exemple « water.volume.exceedsCapacity »).
    public var code: String
    public var severity: ValidationSeverity
    /// Ce qui ne va pas, en une phrase.
    public var message: String
    /// Pourquoi c'est un problème et quels paramètres sont concernés.
    public var detail: String?
    /// Correction possible.
    public var suggestion: String?
    /// Champs ou paramètres concernés.
    public var relatedFields: [String]

    public var id: String { code + "|" + relatedFields.joined(separator: ",") }

    public init(code: String,
                severity: ValidationSeverity,
                message: String,
                detail: String? = nil,
                suggestion: String? = nil,
                relatedFields: [String] = []) {
        self.code = code
        self.severity = severity
        self.message = message
        self.detail = detail
        self.suggestion = suggestion
        self.relatedFields = relatedFields
    }
}

/// Contrat des futurs validateurs (recette, matériel, eau…).
public protocol Validator: Sendable {
    associatedtype Subject
    func validate(_ subject: Subject) -> [ValidationIssue]
}
