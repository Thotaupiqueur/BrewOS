import Foundation

/// Plage de valeurs dont une borne peut être absente (« ≥ 80,5 », « ≤ 4,5 »).
/// Une valeur unique s'écrit avec `min == max`.
public struct ValueRange: Hashable, Codable, Sendable {
    public var min: Double?
    public var max: Double?

    public init(min: Double? = nil, max: Double? = nil) {
        self.min = min
        self.max = max
    }

    public static func exactly(_ value: Double) -> ValueRange { ValueRange(min: value, max: value) }

    /// Cohérente : au moins une borne, et `min ≤ max` si les deux existent.
    public var isValid: Bool {
        if min == nil && max == nil { return false }
        if let min, let max { return min <= max }
        return true
    }

    /// `true` si la valeur respecte les bornes présentes.
    public func contains(_ value: Double) -> Bool {
        if let min, value < min { return false }
        if let max, value > max { return false }
        return true
    }
}
