import SwiftUI
import BrewCore

/// Profil, unités, apparence, outils de développement et informations. Présenté en feuille depuis chaque onglet.
struct SettingsHubView: View {
    @Environment(ProfileStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                Section {
                    NavigationLink {
                        ProfileEditView()
                    } label: {
                        HStack(spacing: Spacing.m) {
                            AvatarView(data: store.profile.avatarJPEG, name: store.profile.displayName, size: 48)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(store.profile.displayName).font(.headline)
                                Text("Profil local, sur cet appareil")
                                    .font(.footnote)
                                    .foregroundStyle(.secondary)
                            }
                        }
                    }
                }

                Section("Affichage") {
                    NavigationLink("Unités") { UnitPreferencesView() }
                    NavigationLink("Apparence et retour haptique") { AppearanceView() }
                }

                Section("Développement") {
                    NavigationLink("Design system") { DesignSystemGalleryView() }
                }

                Section {
                    MeasureRow(title: "Application", value: AppInfo.appVersion)
                    MeasureRow(title: "BrewCore", value: BrewCore.version)
                    MeasureRow(title: "Schéma de données", value: AppInfo.schemaVersion)
                } header: {
                    Text("À propos")
                } footer: {
                    Text("Aucun compte en ligne : les données restent sur cet appareil. Matériel, catalogue et import/export arrivent dans les phases suivantes.")
                }
            }
            .navigationTitle("Profil et réglages")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Terminé") { dismiss() }
                }
            }
        }
        .preferredColorScheme(store.profile.appearance.colorScheme)
    }
}
