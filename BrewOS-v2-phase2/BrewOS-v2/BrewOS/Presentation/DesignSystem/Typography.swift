import SwiftUI

/// Typographie : SF Pro via les styles de texte système (Dynamic Type automatique).
/// Les valeurs mesurées utilisent des chiffres tabulaires pour que les colonnes restent alignées.
enum Typography {
    static let measurement = Font.system(.body, design: .default, weight: .semibold).monospacedDigit()
    static let measurementLarge = Font.system(.largeTitle, design: .default, weight: .semibold).monospacedDigit()
    static let sectionLabel = Font.footnote.weight(.semibold)
    static let supporting = Font.subheadline
}
