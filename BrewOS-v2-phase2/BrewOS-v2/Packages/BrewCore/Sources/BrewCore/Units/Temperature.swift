import Foundation

/// Température (échelle absolue en degrés Celsius).
///
/// Une température n'est pas une grandeur additive : on ne somme pas deux températures.
/// On manipule des écarts (en °C, identiques en kelvins) via `-` et `adding(degrees:)`.
public struct Temperature: Hashable, Codable, Comparable, Sendable {
    public var celsius: Double

    public init(celsius: Double) { self.celsius = celsius }

    public static func celsius(_ value: Double) -> Temperature { Temperature(celsius: value) }
    public static func fahrenheit(_ value: Double) -> Temperature { Temperature(celsius: (value - 32) * 5 / 9) }

    public var fahrenheit: Double { celsius * 9 / 5 + 32 }

    public static func < (lhs: Temperature, rhs: Temperature) -> Bool { lhs.celsius < rhs.celsius }

    /// Écart entre deux températures, en degrés Celsius (= kelvins).
    public static func - (lhs: Temperature, rhs: Temperature) -> Double { lhs.celsius - rhs.celsius }

    public func adding(degrees: Double) -> Temperature { Temperature(celsius: celsius + degrees) }
}
