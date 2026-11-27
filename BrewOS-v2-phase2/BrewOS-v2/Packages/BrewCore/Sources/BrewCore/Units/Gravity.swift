import Foundation

/// Densité d'un moût ou d'une bière, stockée en densité relative (SG).
public struct Gravity: Hashable, Codable, Comparable, Sendable {
    public var specificGravity: Double

    public init(specificGravity: Double) { self.specificGravity = specificGravity }

    /// Depuis des « points » de densité : 1.055 correspond à 55 points.
    public static func points(_ value: Double) -> Gravity { Gravity(specificGravity: 1 + value / 1000) }

    /// Depuis des degrés Plato, avec l'approximation ASBC :
    /// SG = 1 + P / (258,6 − (P / 258,2) × 227,1).
    public init(plato: Double) {
        specificGravity = 1 + plato / (258.6 - (plato / 258.2) * 227.1)
    }

    public var points: Double { (specificGravity - 1) * 1000 }

    /// Degrés Plato, polynôme ASBC :
    /// °P = −616,868 + 1111,14·SG − 630,272·SG² + 135,997·SG³.
    /// Les deux approximations s'accordent à ~0,01 °P près entre 5 et 20 °P.
    public var plato: Double {
        let sg = specificGravity
        return -616.868 + 1111.14 * sg - 630.272 * sg * sg + 135.997 * sg * sg * sg
    }

    public static func < (lhs: Gravity, rhs: Gravity) -> Bool { lhs.specificGravity < rhs.specificGravity }
}
