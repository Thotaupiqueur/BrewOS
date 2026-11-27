import Foundation

/// Nature d'une valeur manipulée par l'application. Ces quatre statuts ne doivent jamais être confondus.
public enum ReadingKind: String, Codable, CaseIterable, Sendable {
    /// Cible ou valeur prévue (par exemple la DI visée par la recette).
    case theoretical
    /// Résultat d'un calcul à partir d'autres valeurs.
    case calculated
    /// Valeur lue sur un instrument ou saisie par l'utilisateur.
    case measured
    /// Valeur mesurée puis corrigée (par exemple densité corrigée selon la température).
    case corrected

    public var label: String {
        switch self {
        case .theoretical: return "Théorique"
        case .calculated: return "Calculée"
        case .measured: return "Mesurée"
        case .corrected: return "Corrigée"
        }
    }
}

/// Une valeur accompagnée de sa nature, de sa date et d'une note.
public struct Reading<Value: Codable & Hashable & Sendable>: Codable, Hashable, Sendable {
    public var value: Value
    public var kind: ReadingKind
    public var recordedAt: Date?
    public var note: String?

    public init(value: Value, kind: ReadingKind, recordedAt: Date? = nil, note: String? = nil) {
        self.value = value
        self.kind = kind
        self.recordedAt = recordedAt
        self.note = note
    }

    public static func theoretical(_ value: Value, note: String? = nil) -> Reading<Value> {
        Reading(value: value, kind: .theoretical, note: note)
    }

    public static func calculated(_ value: Value, note: String? = nil) -> Reading<Value> {
        Reading(value: value, kind: .calculated, note: note)
    }

    public static func measured(_ value: Value, at date: Date = Date(), note: String? = nil) -> Reading<Value> {
        Reading(value: value, kind: .measured, recordedAt: date, note: note)
    }

    public static func corrected(_ value: Value, at date: Date = Date(), note: String? = nil) -> Reading<Value> {
        Reading(value: value, kind: .corrected, recordedAt: date, note: note)
    }
}
