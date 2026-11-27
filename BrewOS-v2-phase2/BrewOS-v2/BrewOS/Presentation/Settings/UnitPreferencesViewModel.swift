import Foundation
import Observation
import BrewCore

struct UnitPreviewRow: Identifiable, Equatable {
    let title: String
    let value: String
    var id: String { title }
}

@MainActor
@Observable
final class UnitPreferencesViewModel {
    private let store: ProfileStore

    init(store: ProfileStore) {
        self.store = store
    }

    var units: UnitPreferences { store.profile.units }
    var isMetric: Bool { store.profile.units == .metric }

    func set<Value>(_ keyPath: WritableKeyPath<UnitPreferences, Value>, to value: Value) {
        store.update { $0.units[keyPath: keyPath] = value }
    }

    func resetToMetric() {
        store.update { $0.units = .metric }
    }

    /// Valeurs d'exemple converties selon les unités choisies. Ce sont des exemples de conversion,
    /// pas des données de brassage.
    var previewRows: [UnitPreviewRow] {
        let f = store.formatter
        return [
            UnitPreviewRow(title: "Volume", value: f.volume(.liters(20.1))),
            UnitPreviewRow(title: "Masse (grain)", value: f.mass(.kilograms(3.69))),
            UnitPreviewRow(title: "Masse (houblon)", value: f.mass(.grams(10.8))),
            UnitPreviewRow(title: "Température", value: f.temperature(.celsius(66.5))),
            UnitPreviewRow(title: "Densité", value: f.gravity(Gravity(specificGravity: 1.055))),
            UnitPreviewRow(title: "Couleur", value: f.color(BeerColor(ebc: 8.6))),
            UnitPreviewRow(title: "Pression", value: f.pressure(.bars(0.75, .gauge), showsReference: true))
        ]
    }
}
