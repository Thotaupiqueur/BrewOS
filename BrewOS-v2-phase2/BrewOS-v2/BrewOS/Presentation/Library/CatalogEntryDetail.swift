import Foundation
import BrewCore

struct FactRow: Identifiable, Hashable {
    let title: String
    let value: String
    var id: String { title }
}

/// Fiche d'une entrée du catalogue, prête à afficher : valeurs formatées, valeurs absentes listées, sources.
struct CatalogEntryDetail {
    var title: String
    var subtitle: String?
    var facts: [FactRow]
    var descriptors: [String]
    var usage: String?
    var notes: String?
    /// Données que la source ne fournit pas : elles ne sont jamais estimées.
    var missing: [String]
    var sources: [DataSource]
    var provenance: ProvenanceSummary
}

/// Construit les fiches à partir du catalogue. Aucune valeur n'est calculée ni complétée.
struct CatalogEntryDetailBuilder {
    let catalog: Catalog
    let formatter: QuantityFormatter

    // MARK: Entrée du catalogue

    func detail(category: CatalogCategory, id: String) -> CatalogEntryDetail? {
        switch category {
        case .malts: return catalog.malt(id: id).map(malt)
        case .hops: return catalog.hop(id: id).map(hop)
        case .yeasts: return catalog.yeast(id: id).map(yeast)
        case .additives: return catalog.additive(id: id).map(additive)
        case .waters: return catalog.water(id: id).map(water)
        }
    }

    func styleDetail(id: String) -> CatalogEntryDetail? {
        guard let style = catalog.style(id: id) else { return nil }
        let fg = RangeFormat.text(style.finalGravity) { formatter.gravity(Gravity(specificGravity: $0)) }
        let og = RangeFormat.text(style.originalGravity) { formatter.gravity(Gravity(specificGravity: $0)) }
        return CatalogEntryDetail(
            title: style.name,
            subtitle: "BJCP 2021 · \(style.code) · \(style.category)",
            facts: [
                FactRow(title: "Densité initiale (DI)", value: og),
                FactRow(title: "Densité finale (DF)", value: fg),
                FactRow(title: "Amertume", value: RangeFormat.plain(style.ibu, unit: "IBU")),
                FactRow(title: "Couleur", value: colorRange(style.ebc)),
                FactRow(title: "Alcool", value: RangeFormat.plain(style.abvPercent, unit: "%", fraction: 0...1))
            ],
            descriptors: [], usage: nil,
            notes: "Ces plages sont des repères de référence, pas des obligations. La description complète du style est dans la source.",
            missing: [], sources: catalog.sources(for: style), provenance: catalog.provenance(of: style))
    }

    // MARK: Par catégorie

    private func malt(_ m: MaltEntry) -> CatalogEntryDetail {
        var facts = [FactRow(title: "Catégorie", value: m.category.label)]
        var missing: [String] = []
        if let maker = m.maker { facts.append(FactRow(title: "Fabricant", value: maker)) } else { missing.append("fabricant") }
        add(&facts, &missing, "Couleur", m.colorEBC.map(colorRange))
        add(&facts, &missing, "Extrait (sur sec)", m.extractDryBasisPercent.map { RangeFormat.plain($0, unit: "%", fraction: 0...1) })
        add(&facts, &missing, "Humidité", m.moisturePercent.map { RangeFormat.plain($0, unit: "%", fraction: 0...1) })
        add(&facts, &missing, "Indice de Kolbach", m.kolbachIndexPercent.map { RangeFormat.plain($0, unit: "%", fraction: 0...1) })
        add(&facts, &missing, "Pouvoir diastasique", m.diastaticPowerWK.map { RangeFormat.plain($0, unit: "°WK") })
        for tag in m.tags {
            switch tag {
            case "filtration-risk": facts.append(FactRow(title: "Repère indicatif", value: "Risque de colmatage"))
            case "filtration-aid": facts.append(FactRow(title: "Repère indicatif", value: "Aide à la filtration"))
            default: break
            }
        }
        return CatalogEntryDetail(title: m.name, subtitle: m.maker, facts: facts, descriptors: [], usage: m.usageNotes,
                                  notes: m.dataNotes, missing: missing, sources: catalog.sources(for: m),
                                  provenance: catalog.provenance(of: m))
    }

    private func hop(_ h: HopEntry) -> CatalogEntryDetail {
        var facts: [FactRow] = []
        var missing: [String] = []
        add(&facts, &missing, "Origine", h.origin)
        add(&facts, &missing, "Acides alpha", h.alphaAcidPercent.map { RangeFormat.plain($0, unit: "%", fraction: 0...1) })
        add(&facts, &missing, "Acides bêta", h.betaAcidPercent.map { RangeFormat.plain($0, unit: "%", fraction: 0...1) })
        add(&facts, &missing, "Cohumulone (part de l'alpha)", h.cohumulonePercentOfAlpha.map { RangeFormat.plain($0, unit: "%", fraction: 0...1) })
        add(&facts, &missing, "Huiles totales", h.totalOilMlPer100g.map { RangeFormat.plain($0, unit: "mL/100 g", fraction: 0...2) })
        if h.aromaDescriptors.isEmpty { missing.append("descripteurs d'arôme") }
        return CatalogEntryDetail(title: h.name, subtitle: h.origin, facts: facts, descriptors: h.aromaDescriptors,
                                  usage: nil, notes: h.dataNotes, missing: missing, sources: catalog.sources(for: h),
                                  provenance: catalog.provenance(of: h))
    }

    private func yeast(_ y: YeastEntry) -> CatalogEntryDetail {
        var facts = [FactRow(title: "Type", value: y.type), FactRow(title: "Forme", value: y.form.label)]
        var missing: [String] = []
        add(&facts, &missing, "Fabricant", y.maker)
        add(&facts, &missing, "Température de fermentation", y.fermentationTemperatureC.map(temperatureRange))
        add(&facts, &missing, "Atténuation apparente", y.apparentAttenuationPercent.map { RangeFormat.plain($0, unit: "%", fraction: 0...1) })
        add(&facts, &missing, "Floculation", y.flocculation)
        add(&facts, &missing, "Dosage fabricant", y.dosageGramsPerHectoliter.map { RangeFormat.plain($0, unit: "g/hL") })
        missing.append("tolérance à l'alcool")
        return CatalogEntryDetail(title: y.name, subtitle: y.maker, facts: facts, descriptors: [], usage: nil,
                                  notes: y.dataNotes, missing: missing, sources: catalog.sources(for: y),
                                  provenance: catalog.provenance(of: y))
    }

    private func additive(_ a: AdditiveEntry) -> CatalogEntryDetail {
        CatalogEntryDetail(title: a.name, subtitle: a.category, facts: [FactRow(title: "Catégorie", value: a.category)],
                           descriptors: [], usage: a.usageNotes, notes: a.dataNotes,
                           missing: ["toute donnée technique"], sources: catalog.sources(for: a),
                           provenance: catalog.provenance(of: a))
    }

    private func water(_ w: WaterProfileEntry) -> CatalogEntryDetail {
        var facts: [FactRow] = []
        var missing: [String] = []
        func mgL(_ label: String, _ value: Double?) {
            add(&facts, &missing, label, value.map { RangeFormat.number($0) + QuantityFormatter.nbsp + "mg/L" })
        }
        mgL("Calcium (Ca²⁺)", w.calciumMgPerL)
        mgL("Magnésium (Mg²⁺)", w.magnesiumMgPerL)
        mgL("Sodium (Na⁺)", w.sodiumMgPerL)
        mgL("Sulfates (SO₄²⁻)", w.sulfateMgPerL)
        mgL("Chlorures (Cl⁻)", w.chlorideMgPerL)
        mgL("Bicarbonates (HCO₃⁻)", w.bicarbonateMgPerL)
        add(&facts, &missing, "pH", w.ph.map { RangeFormat.number($0, fraction: 0...2) })
        add(&facts, &missing, "Dureté totale", w.totalHardnessFrenchDegrees.map { RangeFormat.number($0, fraction: 0...1) + QuantityFormatter.nbsp + "°f" })
        add(&facts, &missing, "Alcalinité (TAC)", w.alkalinityFrenchDegrees.map { RangeFormat.number($0, fraction: 0...1) + QuantityFormatter.nbsp + "°f" })
        add(&facts, &missing, "Chlore résiduel", w.residualChlorineMgPerL.map { RangeFormat.plain($0, unit: "mg/L") })
        return CatalogEntryDetail(title: w.name, subtitle: "Profil d'eau", facts: facts, descriptors: [], usage: nil,
                                  notes: w.dataNotes, missing: missing, sources: catalog.sources(for: w),
                                  provenance: catalog.provenance(of: w))
    }

    // MARK: Helpers

    private func add(_ facts: inout [FactRow], _ missing: inout [String], _ title: String, _ value: String?) {
        if let value { facts.append(FactRow(title: title, value: value)) } else { missing.append(title.lowercased()) }
    }

    private func colorRange(_ ebc: ValueRange) -> String {
        switch formatter.preferences.color {
        case .ebc: return RangeFormat.plain(ebc, unit: "EBC", fraction: 0...1)
        case .srm:
            let srm = ValueRange(min: ebc.min.map { BeerColor(ebc: $0).srm }, max: ebc.max.map { BeerColor(ebc: $0).srm })
            return RangeFormat.plain(srm, unit: "SRM", fraction: 0...1)
        }
    }

    private func temperatureRange(_ celsius: ValueRange) -> String {
        switch formatter.preferences.temperature {
        case .celsius: return RangeFormat.plain(celsius, unit: "°C", fraction: 0...1)
        case .fahrenheit:
            let f = ValueRange(min: celsius.min.map { Temperature.celsius($0).fahrenheit },
                               max: celsius.max.map { Temperature.celsius($0).fahrenheit })
            return RangeFormat.plain(f, unit: "°F", fraction: 0...1)
        }
    }
}
