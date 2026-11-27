import SwiftUI
import BrewCore

struct UnitPreferencesView: View {
    @Environment(ProfileStore.self) private var store

    var body: some View {
        UnitPreferencesContent(store: store)
    }
}

private struct UnitPreferencesContent: View {
    @State private var viewModel: UnitPreferencesViewModel

    init(store: ProfileStore) {
        _viewModel = State(initialValue: UnitPreferencesViewModel(store: store))
    }

    private func binding<Value>(_ keyPath: WritableKeyPath<UnitPreferences, Value>) -> Binding<Value> {
        Binding(get: { viewModel.units[keyPath: keyPath] },
                set: { viewModel.set(keyPath, to: $0) })
    }

    var body: some View {
        Form {
            Section {
                Picker("Volume", selection: binding(\.volume)) {
                    Text("Litres (L)").tag(VolumeUnit.liters)
                    Text("Gallons US (gal)").tag(VolumeUnit.gallonsUS)
                }
                Picker("Masse", selection: binding(\.mass)) {
                    Text("Grammes et kilogrammes").tag(MassUnit.metric)
                    Text("Livres (lb)").tag(MassUnit.pounds)
                }
                Picker("Température", selection: binding(\.temperature)) {
                    Text("Celsius (°C)").tag(TemperatureUnit.celsius)
                    Text("Fahrenheit (°F)").tag(TemperatureUnit.fahrenheit)
                }
                Picker("Densité", selection: binding(\.gravity)) {
                    Text("Densité relative (SG)").tag(GravityUnit.specificGravity)
                    Text("Degrés Plato (°P)").tag(GravityUnit.plato)
                }
                Picker("Couleur", selection: binding(\.color)) {
                    Text("EBC").tag(ColorUnit.ebc)
                    Text("SRM").tag(ColorUnit.srm)
                }
                Picker("Pression", selection: binding(\.pressure)) {
                    Text("Bar").tag(PressureUnit.bar)
                    Text("PSI").tag(PressureUnit.psi)
                }
            } footer: {
                Text("Les unités ne changent que l'affichage : tous les calculs restent faits dans les unités de base.")
            }

            Section {
                ForEach(viewModel.previewRows) { row in
                    MeasureRow(title: row.title, value: row.value)
                }
            } header: {
                Text("Aperçu des conversions")
            } footer: {
                Text("Valeurs d'exemple, pour vérifier tes réglages.")
            }

            Section {
                Button("Revenir aux unités métriques") {
                    viewModel.resetToMetric()
                }
                .disabled(viewModel.isMetric)
            }
        }
        .navigationTitle("Unités")
        .navigationBarTitleDisplayMode(.inline)
    }
}
