import SwiftUI

/// Instrument de mesure : une échelle graduée avec zone cible et repère de valeur.
/// Le texte de valeur est fourni par l'appelant (déjà formaté selon les unités de l'utilisateur).
struct RangeScale: View {
    let title: String
    let value: Double
    let range: ClosedRange<Double>
    var target: ClosedRange<Double>? = nil
    let valueText: String
    let minText: String
    let maxText: String
    var tickCount = 10

    private func fraction(_ v: Double) -> CGFloat {
        let span = range.upperBound - range.lowerBound
        guard span > 0 else { return 0 }
        return CGFloat(min(max((v - range.lowerBound) / span, 0), 1))
    }

    var body: some View {
        VStack(alignment: .leading, spacing: Spacing.s) {
            HStack(alignment: .firstTextBaseline) {
                Text(title).font(Typography.supporting).foregroundStyle(.secondary)
                Spacer()
                Text(valueText).font(Typography.measurement)
            }
            GeometryReader { geometry in
                let width = geometry.size.width
                ZStack(alignment: .topLeading) {
                    Rectangle()
                        .fill(Palette.separator)
                        .frame(height: 1)
                        .offset(y: 15)
                    if let target {
                        Rectangle()
                            .fill(Palette.accent.opacity(0.25))
                            .frame(width: width * (fraction(target.upperBound) - fraction(target.lowerBound)), height: 12)
                            .offset(x: width * fraction(target.lowerBound), y: 4)
                    }
                    ForEach(0...tickCount, id: \.self) { index in
                        Rectangle()
                            .fill(Palette.separator)
                            .frame(width: 1, height: index % 5 == 0 ? 12 : 7)
                            .offset(x: width * CGFloat(index) / CGFloat(tickCount), y: 10)
                    }
                    Rectangle()
                        .fill(Palette.accent)
                        .frame(width: 3, height: 24)
                        .offset(x: width * fraction(value) - 1.5, y: 3)
                        .brewAnimation(value: value)
                }
            }
            .frame(height: 28)
            HStack {
                Text(minText)
                Spacer()
                Text(maxText)
            }
            .font(.caption.monospacedDigit())
            .foregroundStyle(.secondary)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(title)
        .accessibilityValue("\(valueText), échelle de \(minText) à \(maxText)")
    }
}
