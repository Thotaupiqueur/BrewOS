import Foundation
import BrewCore

/// Règles d'intégrité du catalogue. Un catalogue qui ne les respecte pas n'est pas chargé.
enum CatalogValidator {

    static func problems(in catalog: Catalog) -> [String] {
        var problems: [String] = []

        // Sources
        for (id, source) in catalog.sources.sorted(by: { $0.key < $1.key }) {
            if source.title.trimmingCharacters(in: .whitespaces).isEmpty {
                problems.append("Source \(id) : titre vide.")
            }
            let verifiedClass = source.reliability == .manufacturer || source.reliability == .bibliographic
            if verifiedClass && source.verifiedOn == nil {
                problems.append("Source \(id) : fiabilité « \(source.reliability.label) » sans date de vérification.")
            }
            if verifiedClass && source.url == nil {
                problems.append("Source \(id) : fiabilité « \(source.reliability.label) » sans URL.")
            }
        }

        // Identifiants uniques
        let allIDs: [String] = catalog.malts.map(\.id) + catalog.hops.map(\.id) + catalog.yeasts.map(\.id)
            + catalog.additives.map(\.id) + catalog.waterProfiles.map(\.id) + catalog.styles.map(\.id)
        let duplicates = Dictionary(grouping: allIDs, by: { $0 }).filter { $1.count > 1 }.keys.sorted()
        problems += duplicates.map { "Identifiant en double : \($0)." }

        // Provenance de chaque entrée
        func check(_ entry: some CatalogEntry) {
            if entry.name.trimmingCharacters(in: .whitespaces).isEmpty { problems.append("\(entry.id) : nom vide.") }
            if entry.sourceIds.isEmpty { problems.append("\(entry.id) : aucune source.") }
            for sourceId in entry.sourceIds where catalog.sources[sourceId] == nil {
                problems.append("\(entry.id) : source inconnue « \(sourceId) ».")
            }
            let provenance = catalog.provenance(of: entry)
            let note = entry.dataNotes?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            if provenance.isIndicative && note.isEmpty {
                problems.append("\(entry.id) : entrée indicative sans note expliquant l'origine des données.")
            }
        }
        catalog.malts.forEach(check)
        catalog.hops.forEach(check)
        catalog.yeasts.forEach(check)
        catalog.additives.forEach(check)
        catalog.waterProfiles.forEach(check)
        for style in catalog.styles {
            if style.sourceIds.isEmpty { problems.append("\(style.id) : aucune source.") }
            for sourceId in style.sourceIds where catalog.sources[sourceId] == nil {
                problems.append("\(style.id) : source inconnue « \(sourceId) ».")
            }
        }

        // Plages de valeurs
        func range(_ value: ValueRange?, _ field: String, _ id: String) {
            guard let value else { return }
            if !value.isValid { problems.append("\(id) : plage invalide pour « \(field) »."); return }
            if let min = value.min, min < 0 { problems.append("\(id) : « \(field) » négatif.") }
        }
        for m in catalog.malts {
            range(m.colorEBC, "couleur EBC", m.id)
            range(m.extractDryBasisPercent, "extrait", m.id)
            range(m.moisturePercent, "humidité", m.id)
            range(m.kolbachIndexPercent, "indice de Kolbach", m.id)
            range(m.diastaticPowerWK, "pouvoir diastasique", m.id)
        }
        for h in catalog.hops {
            range(h.alphaAcidPercent, "acides alpha", h.id)
            range(h.betaAcidPercent, "acides bêta", h.id)
            range(h.cohumulonePercentOfAlpha, "cohumulone", h.id)
            range(h.totalOilMlPer100g, "huiles totales", h.id)
        }
        for y in catalog.yeasts {
            range(y.apparentAttenuationPercent, "atténuation", y.id)
            range(y.dosageGramsPerHectoliter, "dosage", y.id)
            if let t = y.fermentationTemperatureC, !t.isValid { problems.append("\(y.id) : plage de température invalide.") }
        }
        for s in catalog.styles {
            for (field, value) in [("DI", s.originalGravity), ("DF", s.finalGravity), ("IBU", s.ibu),
                                   ("SRM", s.srm), ("ABV", s.abvPercent)] where !value.isValid {
                problems.append("\(s.id) : plage invalide pour « \(field) ».")
            }
        }
        return problems
    }
}
