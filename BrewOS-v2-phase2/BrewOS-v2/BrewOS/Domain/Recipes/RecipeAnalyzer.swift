import Foundation
import BrewCore

/// Analyse d'une recette en phase 2.
///
/// Elle ne calcule ni densité, ni amertume, ni couleur (phase 3). Elle vérifie ce qui est vérifiable sans ces calculs :
/// complétude, cohérence des volumes, des objectifs, du procédé, et accord avec les données sourcées du catalogue.
///
/// Deux familles de règles, toujours distinguées dans le texte :
/// - **fondées sur une donnée** : la source est citée (catalogue, saisie de l'utilisateur) ;
/// - **règles empiriques** : usages courants de brasseurs, NON normatifs, signalés comme tels.
struct RecipeAnalyzer {

    /// Seuils des règles empiriques, regroupés ici pour être visibles et modifiables.
    struct Thresholds {
        /// Part maximale usuelle de malts spéciaux (caramel, torréfié, spécial) dans la céréale.
        var specialtyMaxShare = 0.20
        /// Part de céréales à risque de colmatage à partir de laquelle on conseille une aide à la filtration.
        var filtrationRiskMinShare = 0.25
    }

    var thresholds = Thresholds()

    func analyze(_ recipe: Recipe, catalog: Catalog) -> [ValidationIssue] {
        var issues: [ValidationIssue] = []
        issues += volumeIssues(recipe)
        issues += ingredientIssues(recipe, catalog)
        issues += hopIssues(recipe, catalog)
        issues += yeastIssues(recipe, catalog)
        issues += grainBillIssues(recipe, catalog)
        issues += targetIssues(recipe, catalog)
        return issues.sorted {
            $0.severity != $1.severity ? $0.severity > $1.severity : $0.code < $1.code
        }
    }

    // MARK: Volumes

    private func volumeIssues(_ recipe: Recipe) -> [ValidationIssue] {
        var issues: [ValidationIssue] = []
        if recipe.packagedVolumeLiters == nil {
            issues.append(ValidationIssue(
                code: "volume.packaged.missing", severity: .warning,
                message: "Volume conditionné non défini",
                detail: "Sans volume cible, les quantités par litre et les calculs de la phase 3 seront impossibles.",
                suggestion: "Renseigne le volume que tu veux conditionner.",
                relatedFields: ["packagedVolume"]))
        }
        if let packaged = recipe.packagedVolumeLiters, let fermenter = recipe.fermenterVolumeLiters, fermenter < packaged {
            issues.append(ValidationIssue(
                code: "volume.fermenter.belowPackaged", severity: .error,
                message: "Le volume fermenté est inférieur au volume conditionné",
                detail: "On ne peut pas conditionner plus de bière qu'on n'en fait fermenter : une partie est toujours perdue (dépôts, échantillons).",
                suggestion: "Augmente le volume fermenté ou diminue le volume conditionné.",
                relatedFields: ["fermenterVolume", "packagedVolume"]))
        }
        return issues
    }

    // MARK: Ingrédients

    private func ingredientIssues(_ recipe: Recipe, _ catalog: Catalog) -> [ValidationIssue] {
        var issues: [ValidationIssue] = []
        let malts = recipe.ingredients(of: .malt)
        if malts.isEmpty {
            issues.append(ValidationIssue(
                code: "ingredients.malt.none", severity: .error,
                message: "Aucun malt ni céréale",
                detail: "Sans céréale, il n'y a pas de sucre à fermenter.",
                suggestion: "Ajoute au moins un malt de base.",
                relatedFields: ["malts"]))
        } else {
            let categories = malts.map { line in line.catalogID.flatMap { catalog.malt(id: $0)?.category } }
            let hasBase = categories.contains(.base)
            let unknown = categories.filter { $0 == nil }.count
            if !hasBase {
                issues.append(ValidationIssue(
                    code: "ingredients.malt.noBase",
                    severity: unknown > 0 ? .info : .warning,
                    message: unknown > 0 ? "Malt de base non identifié" : "Aucun malt de base",
                    detail: unknown > 0
                        ? "Certaines lignes n'ont pas de catégorie connue (ingrédient personnalisé ou introuvable) : l'application ne peut pas vérifier la présence d'un malt de base."
                        : "Les enzymes qui transforment l'amidon en sucres viennent surtout des malts de base.",
                    suggestion: "Vérifie qu'un malt de base figure dans la recette.",
                    relatedFields: ["malts"]))
            }
        }

        for line in recipe.ingredients where line.amount == nil {
            let essential = line.kind == .malt || line.kind == .hop
            issues.append(ValidationIssue(
                code: "ingredient.amount.missing", severity: essential ? .warning : .info,
                message: "Quantité non renseignée : \(line.name)",
                detail: essential
                    ? "Sans quantité, cet ingrédient ne peut entrer dans aucun calcul."
                    : "La quantité reste à définir (par exemple selon un protocole de dosage ou par essais).",
                relatedFields: [line.name]))
        }

        for line in recipe.ingredients {
            if let id = line.catalogID, catalog.sources.isEmpty == false, entryExists(id, catalog) == false {
                issues.append(ValidationIssue(
                    code: "ingredient.catalog.notFound", severity: .warning,
                    message: "Ingrédient introuvable dans le catalogue : \(line.name)",
                    detail: "La ligne référence « \(id) », absent de la version actuelle du catalogue. Ses données techniques sont inconnues.",
                    suggestion: "Choisis un autre ingrédient du catalogue ou passe la ligne en ingrédient personnalisé.",
                    relatedFields: [line.name]))
            }
        }

        let custom = recipe.ingredients.filter { $0.catalogID == nil }.map(\.name)
        if !custom.isEmpty {
            issues.append(ValidationIssue(
                code: "ingredients.custom", severity: .info,
                message: "Ingrédients personnalisés : \(custom.joined(separator: ", "))",
                detail: "Aucune donnée technique du catalogue n'y est associée : seules tes saisies sont utilisées.",
                relatedFields: custom))
        }

        var indicative: [String] = []
        for line in recipe.ingredients {
            guard let id = line.catalogID, let provenance = provenance(of: id, catalog) else { continue }
            if provenance.isIndicative { indicative.append(line.name) }
        }
        if !indicative.isEmpty {
            issues.append(ValidationIssue(
                code: "data.indicative", severity: .info,
                message: "Données indicatives ou absentes : \(indicative.joined(separator: ", "))",
                detail: "Ces entrées du catalogue n'ont pas de donnée technique vérifiée. Les calculs de la phase 3 demanderont de les renseigner.",
                relatedFields: indicative))
        }
        return issues
    }

    // MARK: Houblons

    private func hopIssues(_ recipe: Recipe, _ catalog: Catalog) -> [ValidationIssue] {
        var issues: [ValidationIssue] = []
        for line in recipe.ingredients(of: .hop) {
            let catalogRange = line.catalogID.flatMap { catalog.hop(id: $0)?.alphaAcidPercent }

            if line.alphaAcidPercent == nil && line.stage != .dryHop {
                issues.append(ValidationIssue(
                    code: "hop.alpha.missing", severity: .info,
                    message: "Acide alpha non renseigné : \(line.name)",
                    detail: "L'amertume (IBU) ne pourra pas être calculée sans l'acide alpha réel du paquet." +
                        (catalogRange.map { " Plage du fabricant : \(format($0))." } ?? ""),
                    suggestion: "Relève le pourcentage d'acide alpha sur l'étiquette.",
                    relatedFields: [line.name]))
            }
            if let alpha = line.alphaAcidPercent, let range = catalogRange, !range.contains(alpha) {
                issues.append(ValidationIssue(
                    code: "hop.alpha.outsideCatalogRange", severity: .info,
                    message: "Acide alpha hors de la plage du catalogue : \(line.name)",
                    detail: "Tu as saisi \(format(alpha)) %, la plage du fabricant est \(format(range)) %. Les lots varient : la valeur de ton étiquette fait foi.",
                    relatedFields: [line.name]))
            }
            switch line.stage {
            case .boil, .firstWort:
                if line.stage == .boil && line.timingMinutes == nil {
                    issues.append(timingIssue(line, "Moment d'ajout non défini", "Indique à combien de minutes de la fin de l'ébullition le houblon est ajouté."))
                }
            case .whirlpool:
                if line.timingMinutes == nil {
                    issues.append(timingIssue(line, "Durée de whirlpool non définie", "Indique la durée du palier."))
                }
                if line.temperatureC == nil {
                    issues.append(ValidationIssue(
                        code: "hop.whirlpool.temperatureMissing", severity: .warning,
                        message: "Température de whirlpool non définie : \(line.name)",
                        detail: "L'amertume apportée par un ajout hors ébullition dépend fortement de sa température.",
                        suggestion: "Indique la température du palier.",
                        relatedFields: [line.name]))
                }
            case .dryHop:
                if line.durationDays == nil {
                    issues.append(ValidationIssue(
                        code: "hop.dryHop.durationMissing", severity: .info,
                        message: "Durée de dry hop non définie : \(line.name)",
                        relatedFields: [line.name]))
                }
            default:
                break
            }
        }
        return issues
    }

    private func timingIssue(_ line: RecipeIngredient, _ message: String, _ suggestion: String) -> ValidationIssue {
        ValidationIssue(code: "hop.timing.missing", severity: .warning,
                        message: "\(message) : \(line.name)",
                        detail: "Le temps d'infusion détermine l'amertume et les arômes extraits.",
                        suggestion: suggestion, relatedFields: [line.name])
    }

    // MARK: Levure

    private func yeastIssues(_ recipe: Recipe, _ catalog: Catalog) -> [ValidationIssue] {
        var issues: [ValidationIssue] = []
        let yeasts = recipe.ingredients(of: .yeast)
        if yeasts.isEmpty {
            issues.append(ValidationIssue(
                code: "yeast.none", severity: .warning,
                message: "Aucune levure",
                detail: "Sans levure, le moût ne fermente pas.",
                suggestion: "Ajoute une levure.", relatedFields: ["yeast"]))
        }
        if yeasts.count > 1 {
            issues.append(ValidationIssue(
                code: "yeast.multiple", severity: .info,
                message: "Plusieurs levures dans la recette",
                detail: "C'est possible (mélange de souches), mais les calculs de levure de la phase 3 considèrent une levure à la fois.",
                relatedFields: ["yeast"]))
        }
        let low = recipe.process.fermentationTemperatureMinC
        let high = recipe.process.fermentationTemperatureMaxC
        for line in yeasts {
            guard let entry = line.catalogID.flatMap({ catalog.yeast(id: $0) }),
                  let range = entry.fermentationTemperatureC else { continue }
            let outside = [low, high].compactMap { $0 }.filter { !range.contains($0) }
            if !outside.isEmpty {
                issues.append(ValidationIssue(
                    code: "yeast.temperature.outsideRange", severity: .warning,
                    message: "Température de fermentation hors de la plage de \(entry.name)",
                    detail: "Plage du fabricant : \(format(range)) °C. Ta recette prévoit \(format(low ?? high ?? 0))\(low != nil && high != nil ? " à \(format(high ?? 0))" : "") °C. Hors plage, la fermentation peut ralentir ou produire des arômes indésirables.",
                    suggestion: "Ajuste la température ou choisis une autre levure.",
                    relatedFields: ["fermentationTemperature", entry.name]))
            }
        }
        if let low, let high, low > high {
            issues.append(ValidationIssue(
                code: "process.fermentation.inverted", severity: .error,
                message: "Plage de température de fermentation inversée",
                detail: "Le minimum (\(format(low)) °C) dépasse le maximum (\(format(high)) °C).",
                relatedFields: ["fermentationTemperature"]))
        }
        return issues
    }

    // MARK: Composition des céréales (règles empiriques)

    private func grainBillIssues(_ recipe: Recipe, _ catalog: Catalog) -> [ValidationIssue] {
        var lines: [GrainBillLine] = []
        var specialtyMass = Mass.zero
        var riskMass = Mass.zero
        var hasFiltrationAid = false

        for line in recipe.ingredients(of: .malt) {
            let entry = line.catalogID.flatMap { catalog.malt(id: $0) }
            if entry?.category == .hulls {
                hasFiltrationAid = true
                continue
            }
            guard let mass = line.mass else { continue }
            lines.append(GrainBillLine(id: line.id.uuidString, name: line.name, mass: mass))
            if entry?.isSpecialtyCategory == true { specialtyMass = specialtyMass + mass }
            if entry?.tags.contains("filtration-risk") == true { riskMass = riskMass + mass }
        }
        guard let summary = try? GrainBillCalculator().calculate(GrainBillInput(lines: lines)).value else { return [] }

        var issues: [ValidationIssue] = []
        let specialtyShare = specialtyMass / summary.totalMass
        if specialtyShare > thresholds.specialtyMaxShare {
            issues.append(ValidationIssue(
                code: "grain.specialtyShare", severity: .warning,
                message: "Beaucoup de malts spéciaux (\(percent(specialtyShare)))",
                detail: "Règle empirique (non normative) : au-delà d'environ \(percent(thresholds.specialtyMaxShare)) de la céréale, caramel et torréfié dominent le profil et alourdissent la bière.",
                suggestion: "Réduis la part de malts spéciaux au profit du malt de base.",
                relatedFields: ["malts"]))
        }
        let riskShare = riskMass / summary.totalMass
        if riskShare >= thresholds.filtrationRiskMinShare && !hasFiltrationAid {
            issues.append(ValidationIssue(
                code: "grain.filtrationRisk", severity: .warning,
                message: "Risque de colmatage (\(percent(riskShare)) de céréales à risque, sans aide à la filtration)",
                detail: "Règle empirique (non normative) : blé et avoine forment une pâte gluante qui peut boucher le lit de grains. Le repère « risque de colmatage » du catalogue est indicatif.",
                suggestion: "Ajoute des balles de riz (aide à la filtration).",
                relatedFields: ["malts"]))
        }
        return issues
    }

    // MARK: Objectifs et style

    private func targetIssues(_ recipe: Recipe, _ catalog: Catalog) -> [ValidationIssue] {
        var issues: [ValidationIssue] = []
        let targets = recipe.targets
        if let min = targets.finalGravityMin, let max = targets.finalGravityMax, min > max {
            issues.append(ValidationIssue(
                code: "target.fg.inverted", severity: .error,
                message: "Plage de densité finale inversée",
                detail: "Le minimum (\(format(min, digits: 3))) dépasse le maximum (\(format(max, digits: 3))).",
                relatedFields: ["finalGravity"]))
        }
        if let og = targets.originalGravity, let fg = targets.finalGravityMax ?? targets.finalGravityMin, fg >= og {
            issues.append(ValidationIssue(
                code: "target.fg.aboveOG", severity: .error,
                message: "La densité finale visée n'est pas inférieure à la densité initiale",
                detail: "La fermentation consomme du sucre : la densité baisse. DI visée \(format(og, digits: 3)), DF visée \(format(fg, digits: 3)).",
                relatedFields: ["originalGravity", "finalGravity"]))
        }
        if let styleID = recipe.referenceStyleID {
            if let style = catalog.style(id: styleID) {
                if let og = targets.originalGravity, !style.originalGravity.contains(og) {
                    issues.append(ValidationIssue(
                        code: "target.og.outsideStyle", severity: .info,
                        message: "DI visée hors de la plage du style \(style.name)",
                        detail: "Valeur théorique saisie : \(format(og, digits: 3)). Plage BJCP : \(format(style.originalGravity, digits: 3)). Les plages d'un style sont des repères, pas des obligations.",
                        relatedFields: ["originalGravity"]))
                }
                for fg in [targets.finalGravityMin, targets.finalGravityMax].compactMap({ $0 })
                where !style.finalGravity.contains(fg) {
                    issues.append(ValidationIssue(
                        code: "target.fg.outsideStyle", severity: .info,
                        message: "DF visée hors de la plage du style \(style.name)",
                        detail: "Valeur théorique saisie : \(format(fg, digits: 3)). Plage BJCP : \(format(style.finalGravity, digits: 3)).",
                        relatedFields: ["finalGravity"]))
                    break
                }
                issues.append(ValidationIssue(
                    code: "style.comparison.pending", severity: .info,
                    message: "Comparaison complète au style disponible en phase 3",
                    detail: "La densité, l'amertume, la couleur et l'alcool de la recette seront calculés en phase 3. Seuls tes objectifs théoriques sont comparés ici.",
                    relatedFields: ["style"]))
            } else {
                issues.append(ValidationIssue(
                    code: "style.reference.notFound", severity: .warning,
                    message: "Style de référence introuvable dans le catalogue",
                    detail: "Le style « \(styleID) » n'existe plus dans la version actuelle du catalogue.",
                    relatedFields: ["style"]))
            }
        }
        return issues
    }

    // MARK: Utilitaires

    private func entryExists(_ id: String, _ catalog: Catalog) -> Bool {
        catalog.malt(id: id) != nil || catalog.hop(id: id) != nil || catalog.yeast(id: id) != nil
            || catalog.additive(id: id) != nil
    }

    private func provenance(of id: String, _ catalog: Catalog) -> ProvenanceSummary? {
        if let m = catalog.malt(id: id) { return catalog.provenance(of: m) }
        if let h = catalog.hop(id: id) { return catalog.provenance(of: h) }
        if let y = catalog.yeast(id: id) { return catalog.provenance(of: y) }
        if let a = catalog.additive(id: id) { return catalog.provenance(of: a) }
        return nil
    }

    private func percent(_ share: Double) -> String { String(format: "%.0f %%", share * 100) }

    private func format(_ value: Double, digits: Int = 1) -> String {
        value.formatted(.number.precision(.fractionLength(0...digits)).locale(Locale(identifier: "fr_FR")))
    }

    private func format(_ range: ValueRange, digits: Int = 1) -> String {
        switch (range.min, range.max) {
        case let (min?, max?): return min == max ? format(min, digits: digits) : "\(format(min, digits: digits)) à \(format(max, digits: digits))"
        case let (min?, nil): return "au moins \(format(min, digits: digits))"
        case let (nil, max?): return "au plus \(format(max, digits: digits))"
        default: return "non renseignée"
        }
    }
}

extension MaltEntry {
    /// Malts spéciaux au sens de la règle empirique : caramel, torréfié, spécial.
    var isSpecialtyCategory: Bool {
        category == .specialty || category == .crystal || category == .roasted
    }
}
