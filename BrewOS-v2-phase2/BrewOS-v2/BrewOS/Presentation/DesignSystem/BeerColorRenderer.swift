import SwiftUI
import BrewCore

/// Estimation VISUELLE de la couleur d'une bière à partir de son EBC (interpolation sur une table SRM → RGB).
/// Ce rendu est indicatif : il ne remplace pas une mesure réelle.
enum BeerColorRenderer {
    private struct Stop {
        let srm: Double
        let red: Double
        let green: Double
        let blue: Double
    }

    private static let stops: [Stop] = [
        Stop(srm: 2, red: 248, green: 247, blue: 83), Stop(srm: 3, red: 246, green: 245, blue: 19),
        Stop(srm: 4, red: 236, green: 230, blue: 26), Stop(srm: 6, red: 213, green: 188, blue: 38),
        Stop(srm: 8, red: 191, green: 146, blue: 59), Stop(srm: 10, red: 191, green: 129, blue: 58),
        Stop(srm: 13, red: 188, green: 103, blue: 51), Stop(srm: 17, red: 141, green: 76, blue: 50),
        Stop(srm: 20, red: 93, green: 52, blue: 26), Stop(srm: 24, red: 38, green: 23, blue: 22),
        Stop(srm: 30, red: 15, green: 11, blue: 10), Stop(srm: 40, red: 8, green: 7, blue: 7)
    ]

    static func color(for beerColor: BeerColor) -> Color {
        let first = stops[0]
        let last = stops[stops.count - 1]
        let srm = min(max(beerColor.srm, first.srm), last.srm)
        for index in 0..<(stops.count - 1) {
            let a = stops[index]
            let b = stops[index + 1]
            if srm >= a.srm && srm <= b.srm {
                let t = (srm - a.srm) / (b.srm - a.srm)
                return Color(.sRGB,
                             red: (a.red + (b.red - a.red) * t) / 255,
                             green: (a.green + (b.green - a.green) * t) / 255,
                             blue: (a.blue + (b.blue - a.blue) * t) / 255,
                             opacity: 1)
            }
        }
        return Color(.sRGB, red: last.red / 255, green: last.green / 255, blue: last.blue / 255, opacity: 1)
    }
}
