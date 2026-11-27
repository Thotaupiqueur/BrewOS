import SwiftUI

struct StyleDetailView: View {
    let styleID: String
    @Environment(CatalogStore.self) private var catalogStore
    @Environment(ProfileStore.self) private var profileStore

    var body: some View {
        StyleDetailContent(styleID: styleID, catalogStore: catalogStore, formatter: profileStore.formatter)
    }
}

private struct StyleDetailContent: View {
    @State private var viewModel: CatalogEntryDetailViewModel

    init(styleID: String, catalogStore: CatalogStore, formatter: QuantityFormatter) {
        _viewModel = State(initialValue: CatalogEntryDetailViewModel(styleID: styleID, catalogStore: catalogStore,
                                                                    formatter: formatter))
    }

    var body: some View {
        if let detail = viewModel.detail {
            EntryDetailList(detail: detail)
        } else {
            ContentUnavailableView("Style introuvable", systemImage: "questionmark.folder")
        }
    }
}
