import SwiftUI
import PhotosUI

struct ProfileEditView: View {
    @Environment(ProfileStore.self) private var store

    var body: some View {
        ProfileEditContent(store: store)
    }
}

private struct ProfileEditContent: View {
    @State private var viewModel: ProfileEditViewModel
    @State private var pickerItem: PhotosPickerItem?
    @Environment(\.dismiss) private var dismiss
    private let hapticsEnabled: Bool

    init(store: ProfileStore) {
        _viewModel = State(initialValue: ProfileEditViewModel(store: store))
        hapticsEnabled = store.profile.hapticsEnabled
    }

    var body: some View {
        Form {
            Section("Photo") {
                HStack(spacing: Spacing.l) {
                    AvatarView(data: viewModel.avatarJPEG, name: viewModel.name, size: 64)
                    VStack(alignment: .leading, spacing: Spacing.s) {
                        PhotosPicker(selection: $pickerItem, matching: .images) {
                            Text("Choisir une photo")
                        }
                        if viewModel.avatarJPEG != nil {
                            Button("Supprimer la photo", role: .destructive) {
                                viewModel.removeAvatar()
                            }
                        }
                    }
                }
                if let error = viewModel.avatarError {
                    Text(error).font(.footnote).foregroundStyle(Palette.critical)
                }
            }

            Section {
                TextField("Nom ou pseudonyme", text: $viewModel.name)
                    .textInputAutocapitalization(.words)
                    .autocorrectionDisabled()
            } header: {
                Text("Nom")
            } footer: {
                if let error = viewModel.nameError {
                    Text(error).foregroundStyle(Palette.critical)
                }
            }

            Section {
                LabeledContent("Profil créé le") {
                    Text(viewModel.createdAt, format: Date.FormatStyle(date: .long, time: .none)
                        .locale(Locale(identifier: "fr_FR")))
                }
            } footer: {
                Text("Profil local : il est stocké uniquement sur cet appareil. Aucun compte en ligne n'existe.")
            }
        }
        .navigationTitle("Profil")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button("Enregistrer") {
                    if viewModel.save() {
                        Haptics.success(enabled: hapticsEnabled)
                        dismiss()
                    }
                }
                .disabled(!viewModel.canSave)
            }
        }
        .onChange(of: pickerItem) { _, item in
            guard let item else { return }
            Task {
                if let data = try? await item.loadTransferable(type: Data.self) {
                    viewModel.setAvatar(from: data)
                }
                pickerItem = nil
            }
        }
    }
}
