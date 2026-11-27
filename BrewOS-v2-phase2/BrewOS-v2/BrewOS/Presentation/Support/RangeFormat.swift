import Foundation
import BrewCore

/// Mise en forme des plages de valeurs du catalogue (virgule décimale, bornes ouvertes).
enum RangeFormat {
    static func number(_ value: Double, fraction: ClosedRange<Int> = 0...2) -> String {
        value.formatted(.number.precision(.fractionLength(fraction)).locale(Locale(identifier: "fr_FR")))
    }

    static func text(_ range: ValueRange, format: (Double) -> String) -> String {
        switch (range.min, range.max) {
        case let (low?, high?): return low == high ? format(low) : "\(format(low)) à \(format(high))"
        case let (low?, nil): return "≥ " + format(low)
        case let (nil, high?): return "≤ " + format(high)
        default: return "—"
        }
    }

    static func plain(_ range: ValueRange, unit: String = "", fraction: ClosedRange<Int> = 0...2) -> String {
        let value = text(range) { number($0, fraction: fraction) }
        return unit.isEmpty ? value : value + QuantityFormatter.nbsp + unit
    }
}

/// Libellés de provenance, partagés par toutes les vues du catalogue.
enum ProvenanceText {
    static let dayStyle = Date.FormatStyle(date: .long, time: .none).locale(Locale(identifier: "fr_FR"))

    static func label(_ summary: ProvenanceSummary) -> String {
        let date = summary.verifiedOn.map { " · vérifié le " + $0.formatted(dayStyle) } ?? ""
        switch summary.reliability {
        case .manufacturer: return "Données du fabricant" + date
        case .bibliographic: return "Source bibliographique" + date
        case .userEntered: return "Saisie par l'utilisateur"
        case .indicative: return "Indicatif · non vérifié"
        }
    }
}
