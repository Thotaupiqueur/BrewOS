import SwiftUI
import UIKit

/// Couleurs sémantiques. On s'appuie au maximum sur les couleurs système (clair/sombre automatiques).
/// Une seule couleur d'accent : l'ambre de la bière.
enum Palette {
    /// Ambre. Clair : #9A5B14 (contraste ≥ 4,5:1 sur blanc). Sombre : #E0A04A.
    static let accent = Color(UIColor { traits in
        traits.userInterfaceStyle == .dark
            ? UIColor(red: 0.878, green: 0.627, blue: 0.290, alpha: 1)
            : UIColor(red: 0.604, green: 0.357, blue: 0.078, alpha: 1)
    })

    static let background = Color(uiColor: .systemGroupedBackground)
    static let surface = Color(uiColor: .secondarySystemGroupedBackground)
    static let separator = Color(uiColor: .separator)

    static let positive = Color(uiColor: .systemGreen)
    static let caution = Color(uiColor: .systemOrange)
    static let critical = Color(uiColor: .systemRed)
}
