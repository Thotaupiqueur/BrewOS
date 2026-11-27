import SwiftUI

struct AppearanceView: View {
    @Environment(ProfileStore.self) private var store
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Form {
            Section {
                Picker("Apparence", selection: Binding(
                    get: { store.profile.appearance },
                    set: { newValue in store.update { $0.appearance = newValue } })) {
                    ForEach(AppearancePreference.allCases) { option in
                        Text(option.label).tag(option)
                    }
                }
                .pickerStyle(.segmented)
            } footer: {
                Text("« Système » suit le réglage clair ou sombre de l'iPhone.")
            }

            Section {
                Toggle("Retours haptiques", isOn: Binding(
                    get: { store.profile.hapticsEnabled },
                    set: { newValue in store.update { $0.hapticsEnabled = newValue } }))
                MeasureRow(title: "Réduire les animations (iOS)", value: reduceMotion ? "Activé" : "Désactivé")
            } footer: {
                Text("BrewOS respecte le réglage « Réduire les animations » d'iOS : il se modifie dans Réglages ▸ Accessibilité ▸ Animation réduite.")
            }
        }
        .navigationTitle("Apparence")
        .navigationBarTitleDisplayMode(.inline)
    }
}
