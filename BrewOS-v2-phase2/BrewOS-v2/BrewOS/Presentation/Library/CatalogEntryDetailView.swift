import SwiftUI

/// Fiche détaillée d'une entrée de catalogue ou d'un style : valeurs, données absentes, sources.
struct EntryDetailList: View {
    let detail: CatalogEntryDetail

    var body: some View {
        List {
            Section {
                if !detail.facts.isEmpty {
                    ForEach(detail.facts) { fact in
                        MeasureRow(title: fact.title, value: fact.value)
                    }
                }
                if !detail.descriptors.isEmpty {
                    LabeledContent("Arômes (fabricant)") {
                        Text(detail.descriptors.joined(separator: ", ")).multilineTextAlignment(.trailing)
                    }
                }
                if let usage = detail.usage {
                    Text(usage).font(.callout)
                }
            } header: {
                Text("Caractéristiques")
            } footer: {
                if !detail.missing.isEmpty {
                    Text("Non renseigné par la source (jamais estimé) : " + detail.missing.joined(separator: ", ") + ".")
                }
            }

            if let notes = detail.notes {
                Section("Notes sur les données") {
                    Text(notes).font(.callout)
                }
            }

            Section {
                ProvenanceBadge(summary: detail.provenance)
                SourceRows(sources: detail.sources)
            } header: {
                Text("Provenance")
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle(detail.title)
        .navigationBarTitleDisplayMode(.inline)
    }
}

struct CatalogEntryDetailView: View {
    let category: CatalogCategory
    let entryID: String
    @Environment(CatalogStore.self) private var catalogStore
    @Environment(ProfileStore.self) private var profileStore

    var body: some View {
        CatalogEntryDetailContent(category: category, entryID: entryID,
                                  catalogStore: catalogStore, formatter: profileStore.formatter)
    }
}

private struct CatalogEntryDetailContent: View {
    @State private var viewModel: CatalogEntryDetailViewModel

    init(category: CatalogCategory, entryID: String, catalogStore: CatalogStore, formatter: QuantityFormatter) {
        _viewModel = State(initialValue: CatalogEntryDetailViewModel(category: category, entryID: entryID,
                                                                    catalogStore: catalogStore, formatter: formatter))
    }

    var body: some View {
        if let detail = viewModel.detail {
            EntryDetailList(detail: detail)
        } else {
            ContentUnavailableView("Entrée introuvable", systemImage: "questionmark.folder",
                                   description: Text("Cette entrée n'existe plus dans la version actuelle du catalogue."))
        }
    }
}
