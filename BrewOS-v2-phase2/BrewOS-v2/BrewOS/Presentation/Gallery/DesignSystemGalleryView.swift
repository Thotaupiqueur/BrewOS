import SwiftUI
import Charts
import BrewCore

/// Galerie du design system : permet de juger visuellement les tokens et les composants.
/// Les valeurs affichées ici sont des EXEMPLES destinés à montrer le rendu, pas des données de brassage.
struct DesignSystemGalleryView: View {
    @Environment(ProfileStore.self) private var store
    @State private var sampleTemperature = 66.5

    private struct SamplePoint: Identifiable {
        let day: Int
        let gravity: Double
        var id: Int { day }
    }

    private static let samplePoints: [SamplePoint] = [
        SamplePoint(day: 0, gravity: 1.055), SamplePoint(day: 1, gravity: 1.054),
        SamplePoint(day: 2, gravity: 1.046), SamplePoint(day: 3, gravity: 1.034),
        SamplePoint(day: 4, gravity: 1.024), SamplePoint(day: 5, gravity: 1.017),
        SamplePoint(day: 6, gravity: 1.013), SamplePoint(day: 7, gravity: 1.012)
    ]

    private struct ColorSample: Identifiable {
        let name: String
        let color: Color
        var id: String { name }
    }

    private struct SpacingSample: Identifiable {
        let name: String
        let value: CGFloat
        var id: String { name }
    }

    private let colorSamples: [ColorSample] = [
        ColorSample(name: "Accent (ambre)", color: Palette.accent),
        ColorSample(name: "Positif", color: Palette.positive),
        ColorSample(name: "Attention", color: Palette.caution),
        ColorSample(name: "Critique", color: Palette.critical),
        ColorSample(name: "Fond", color: Palette.background),
        ColorSample(name: "Surface", color: Palette.surface)
    ]

    private let spacingSamples: [SpacingSample] = [
        SpacingSample(name: "xs", value: Spacing.xs), SpacingSample(name: "s", value: Spacing.s),
        SpacingSample(name: "m", value: Spacing.m), SpacingSample(name: "l", value: Spacing.l),
        SpacingSample(name: "xl", value: Spacing.xl), SpacingSample(name: "xxl", value: Spacing.xxl)
    ]

    private let beerSamples: [Double] = [4, 8, 15, 30, 60]

    var body: some View {
        let formatter = store.formatter
        List {
            Section {
                Text("Cette galerie sert à juger le rendu. Les valeurs sont des exemples d'illustration.")
                    .font(.callout)
                    .foregroundStyle(.secondary)
            }

            Section("Couleurs") {
                ForEach(colorSamples) { sample in
                    HStack(spacing: Spacing.m) {
                        RoundedRectangle(cornerRadius: Radius.small, style: .continuous)
                            .fill(sample.color)
                            .frame(width: 28, height: 28)
                            .overlay(
                                RoundedRectangle(cornerRadius: Radius.small, style: .continuous)
                                    .strokeBorder(Palette.separator, lineWidth: 0.5)
                            )
                        Text(sample.name)
                    }
                    .accessibilityElement(children: .combine)
                }
            }

            Section("Typographie") {
                Text("Titre large").font(.largeTitle.weight(.semibold))
                Text("Titre de section").font(.title3.weight(.semibold))
                Text("Titre de ligne").font(.headline)
                Text("Texte courant : explication d'une étape de brassage.").font(.body)
                Text("Texte secondaire : précision ou unité.").font(.callout).foregroundStyle(.secondary)
                Text("Note de bas de section").font(.footnote).foregroundStyle(.secondary)
                Text(formatter.gravity(Gravity(specificGravity: 1.055)))
                    .font(Typography.measurementLarge)
            }

            Section("Espacements") {
                ForEach(spacingSamples) { sample in
                    HStack {
                        Text("\(sample.name) · \(Int(sample.value)) pt")
                            .font(.footnote.monospacedDigit())
                            .frame(width: 90, alignment: .leading)
                        Rectangle()
                            .fill(Palette.accent)
                            .frame(width: sample.value * 4, height: 8)
                    }
                    .accessibilityElement(children: .combine)
                }
            }

            Section("Mesures") {
                MeasureRow(title: "Volume au fermenteur", value: formatter.volume(.liters(20.1)))
                MeasureRow(title: "Pilsner", value: formatter.mass(.kilograms(3.69)), detail: "Exemple de détail secondaire")
                MeasureRow(title: "Température d'empâtage", value: formatter.temperature(.celsius(66.5)))
                MeasureRow(title: "Pression de service", value: formatter.pressure(.bars(0.75, .gauge), showsReference: true))
            }

            Section("Couleur de bière (estimation visuelle)") {
                HStack(spacing: Spacing.m) {
                    ForEach(beerSamples, id: \.self) { ebc in
                        VStack(spacing: Spacing.xs) {
                            BeerSwatch(color: BeerColor(ebc: ebc))
                            Text(formatter.color(BeerColor(ebc: ebc)))
                                .font(.caption2.monospacedDigit())
                                .foregroundStyle(.secondary)
                        }
                    }
                }
                .padding(.vertical, Spacing.xs)
            }

            Section {
                RangeScale(title: "Température",
                           value: sampleTemperature,
                           range: 55...75,
                           target: 64...68,
                           valueText: formatter.temperature(.celsius(sampleTemperature)),
                           minText: formatter.temperature(.celsius(55), fraction: 0...0),
                           maxText: formatter.temperature(.celsius(75), fraction: 0...0))
                Slider(value: $sampleTemperature, in: 55...75, step: 0.5) {
                    Text("Température d'exemple")
                }
            } header: {
                Text("Instrument")
            } footer: {
                Text("Déplace le curseur pour voir l'animation du repère. Elle est désactivée si « Réduire les animations » est actif dans iOS.")
            }

            Section("Explication pédagogique") {
                Callout(title: "Pourquoi cette température ?",
                        text: "À 66 °C, l'empâtage favorise un moût plus riche en sucres non fermentescibles : la bière garde plus de corps.")
            }

            Section {
                Chart(Self.samplePoints) { point in
                    LineMark(x: .value("Jour", point.day), y: .value("Densité", point.gravity))
                    PointMark(x: .value("Jour", point.day), y: .value("Densité", point.gravity))
                }
                .foregroundStyle(Palette.accent)
                .chartYScale(domain: 1.005...1.060)
                .chartYAxis {
                    AxisMarks(position: .leading) { value in
                        AxisGridLine()
                        AxisValueLabel {
                            if let gravity = value.as(Double.self) {
                                Text(String(format: "%.3f", gravity))
                            }
                        }
                    }
                }
                .frame(height: 160)
                .accessibilityLabel("Exemple de courbe de densité sur sept jours")
            } header: {
                Text("Graphique")
            } footer: {
                Text("Exemple de rendu : données d'illustration, jamais utilisées dans les écrans de production.")
            }

            Section("Interaction") {
                Button("Tester le retour haptique") {
                    Haptics.success(enabled: store.profile.hapticsEnabled)
                }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("Design system")
        .navigationBarTitleDisplayMode(.inline)
    }
}
