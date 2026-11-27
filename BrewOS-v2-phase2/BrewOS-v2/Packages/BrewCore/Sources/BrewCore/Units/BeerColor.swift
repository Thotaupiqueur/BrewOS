import Foundation

/// Couleur d'une bière, stockée en EBC.
///
/// Conversions usuelles : EBC = SRM × 1,97 ; SRM = 1,3546 × °Lovibond − 0,76 (relation de Daniels).
public struct BeerColor: Hashable, Codable, Comparable, Sendable {
    public var ebc: Double

    public init(ebc: Double) { self.ebc = ebc }

    public static let ebcPerSRM = 1.97

    public static func ebc(_ value: Double) -> BeerColor { BeerColor(ebc: value) }
    public static func srm(_ value: Double) -> BeerColor { BeerColor(ebc: value * ebcPerSRM) }
    public static func lovibond(_ value: Double) -> BeerColor { srm(1.3546 * value - 0.76) }

    public var srm: Double { ebc / BeerColor.ebcPerSRM }
    public var lovibond: Double { (srm + 0.76) / 1.3546 }

    public static func < (lhs: BeerColor, rhs: BeerColor) -> Bool { lhs.ebc < rhs.ebc }
}
