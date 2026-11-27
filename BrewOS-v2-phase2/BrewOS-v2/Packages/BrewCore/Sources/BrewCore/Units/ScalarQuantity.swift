import Foundation

/// Grandeur scalaire stockée dans une unité de base unique.
///
/// Chaque type concret (Volume, Mass…) documente son unité de base. Les conversions sont des
/// constantes exactes ou des définitions normalisées, jamais des valeurs « arrondies à la main ».
public protocol ScalarQuantity: Hashable, Codable, Comparable, Sendable {
    var baseValue: Double { get }
    init(baseValue: Double)
}

public extension ScalarQuantity {
    static var zero: Self { Self(baseValue: 0) }

    static func < (lhs: Self, rhs: Self) -> Bool { lhs.baseValue < rhs.baseValue }
    static func + (lhs: Self, rhs: Self) -> Self { Self(baseValue: lhs.baseValue + rhs.baseValue) }
    static func - (lhs: Self, rhs: Self) -> Self { Self(baseValue: lhs.baseValue - rhs.baseValue) }
    static func * (lhs: Self, rhs: Double) -> Self { Self(baseValue: lhs.baseValue * rhs) }
    static func / (lhs: Self, rhs: Double) -> Self { Self(baseValue: lhs.baseValue / rhs) }
    /// Rapport de deux grandeurs de même nature (sans dimension).
    static func / (lhs: Self, rhs: Self) -> Double { lhs.baseValue / rhs.baseValue }
}
