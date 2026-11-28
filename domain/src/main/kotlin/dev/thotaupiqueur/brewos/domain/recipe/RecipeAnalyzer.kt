package dev.thotaupiqueur.brewos.domain.recipe

import dev.thotaupiqueur.brewos.core.calculation.CalculationResult
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.TemperatureUnit
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity.ERROR
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity.INFO
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity.WARNING
import dev.thotaupiqueur.brewos.domain.catalog.BeerStyle
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory

/**
 * Explainable checks of a recipe. It computes neither gravity, bitterness, colour nor alcohol: it
 * checks what can be checked without them (completeness, consistency, agreement with the catalogue).
 *
 * Two families of rules, always told apart in the text: those based on data (catalogue or user
 * input) and empirical rules, which are common brewing habits, **not standards**.
 */
class RecipeAnalyzer(
    private val formatter: QuantityFormatter = QuantityFormatter(),
    private val thresholds: Thresholds = Thresholds(),
) {
    /** Limits of the empirical rules, from the iOS reference. No source backs them. */
    data class Thresholds(
        /** Usual largest share of crystal, roasted and specialty malts in the grain. */
        val specialtyMaxShare: Double = 0.20,
        /** Share of cereals at risk of a stuck sparge from which a filtering aid is advised. */
        val filtrationRiskMinShare: Double = 0.25,
    )

    /** Most severe first, then by code. */
    fun analyze(recipe: Recipe, catalog: Catalog): List<ValidationIssue> = buildList {
        volumes(recipe)
        ingredients(recipe, catalog)
        hops(recipe, catalog)
        yeasts(recipe, catalog)
        grainBill(recipe, catalog)
        targets(recipe, catalog)
    }.sortedWith(compareByDescending<ValidationIssue> { it.severity }.thenBy { it.code })

    private fun MutableList<ValidationIssue>.report(
        code: String,
        severity: ValidationSeverity,
        message: String,
        detail: String? = null,
        suggestion: String? = null,
        fields: List<String> = emptyList(),
    ) {
        add(ValidationIssue(code, severity, message, detail, suggestion, fields))
    }

    private fun MutableList<ValidationIssue>.volumes(recipe: Recipe) {
        val packaged = recipe.packagedVolumeLiters
        val fermenter = recipe.fermenterVolumeLiters
        if (packaged == null) {
            report(
                "volume.packaged.missing", WARNING,
                message = "Volume conditionné non défini",
                detail = "Sans volume conditionné, les quantités par litre ne peuvent pas être calculées.",
                suggestion = "Renseignez le volume que vous voulez conditionner.",
                fields = listOf("packagedVolume"),
            )
        }
        if (packaged != null && fermenter != null && fermenter < packaged) {
            report(
                "volume.fermenter.belowPackaged", ERROR,
                message = "Le volume fermenté est inférieur au volume conditionné",
                detail = "On ne peut pas conditionner plus de bière qu'on n'en fait fermenter : une partie " +
                    "est toujours perdue (dépôts, échantillons).",
                suggestion = "Augmentez le volume fermenté ou diminuez le volume conditionné.",
                fields = listOf("fermenterVolume", "packagedVolume"),
            )
        }
    }

    private fun MutableList<ValidationIssue>.ingredients(recipe: Recipe, catalog: Catalog) {
        baseMalt(recipe, catalog)

        for (line in recipe.ingredients.filter { it.amount == null }) {
            val essential = line.kind == IngredientKind.MALT || line.kind == IngredientKind.HOP
            report(
                "ingredient.amount.missing", if (essential) WARNING else INFO,
                message = "Quantité non renseignée : ${line.name}",
                detail = if (essential) {
                    "Sans quantité, cet ingrédient ne peut entrer dans aucun calcul."
                } else {
                    "La quantité reste à définir (par exemple selon un protocole de dosage ou par essais)."
                },
                fields = listOf(line.name),
            )
        }

        for (line in recipe.ingredients.filter { it.catalogId != null && catalog.entryFor(it) == null }) {
            report(
                "ingredient.catalog.notFound", WARNING,
                message = "Ingrédient introuvable dans le catalogue : ${line.name}",
                detail = "La ligne référence « ${line.catalogId} », absent de la version actuelle du " +
                    "catalogue. Ses données techniques sont inconnues.",
                suggestion = "Choisissez un autre ingrédient du catalogue ou faites-en un ingrédient personnalisé.",
                fields = listOf(line.name),
            )
        }

        val custom = recipe.ingredients.filter { it.catalogId == null }.map { it.name }
        if (custom.isNotEmpty()) {
            report(
                "ingredients.custom", INFO,
                message = "Ingrédients personnalisés : ${custom.joinToString(", ")}",
                detail = "Aucune donnée technique du catalogue n'y est associée : seules vos saisies sont utilisées.",
                fields = custom,
            )
        }

        val indicative = recipe.ingredients
            .filter { line -> catalog.entryFor(line)?.let { catalog.provenanceOf(it).isIndicative } == true }
            .map { it.name }
        if (indicative.isNotEmpty()) {
            report(
                "data.indicative", INFO,
                message = "Données indicatives ou absentes : ${indicative.joinToString(", ")}",
                detail = "Ces entrées du catalogue reposent sur une source non vérifiée. À recouper avec les " +
                    "fiches techniques des produits utilisés.",
                fields = indicative,
            )
        }
    }

    private fun MutableList<ValidationIssue>.baseMalt(recipe: Recipe, catalog: Catalog) {
        val malts = recipe.ingredientsOf(IngredientKind.MALT)
        if (malts.isEmpty()) {
            report(
                "ingredients.malt.none", ERROR,
                message = "Aucun malt ni céréale",
                detail = "Sans céréale, il n'y a pas de sucre à fermenter.",
                suggestion = "Ajoutez au moins un malt de base.",
                fields = listOf("malts"),
            )
            return
        }
        val categories = malts.map { catalog.maltCategoryOf(it) }
        if (MaltCategory.BASE in categories) return
        val someUnknown = null in categories
        report(
            "ingredients.malt.noBase", if (someUnknown) INFO else WARNING,
            message = if (someUnknown) "Malt de base non identifié" else "Aucun malt de base",
            detail = if (someUnknown) {
                "Certaines lignes n'ont pas de catégorie connue (ingrédient personnalisé ou introuvable) : " +
                    "BrewOS ne peut pas vérifier la présence d'un malt de base."
            } else {
                "Les enzymes qui transforment l'amidon en sucres viennent surtout des malts de base."
            },
            suggestion = "Vérifiez qu'un malt de base figure dans la recette.",
            fields = listOf("malts"),
        )
    }

    private fun MutableList<ValidationIssue>.hops(recipe: Recipe, catalog: Catalog) {
        for (line in recipe.ingredientsOf(IngredientKind.HOP)) {
            val entry = line.catalogId?.let { catalog.hop(it) }
            val catalogRange = entry?.alphaAcidPercent
            val rangeLabel = entry?.let(catalog::rangeLabel).orEmpty()
            val alpha = line.alphaAcidPercent
            val fields = listOf(line.name)

            if (alpha == null && line.stage != IngredientStage.DRY_HOP) {
                val hint = catalogRange
                    ?.let {
                        " ${rangeLabel.replaceFirstChar(Char::uppercase)}, à titre de repère : ${percentRange(it)}."
                    }
                    .orEmpty()
                report(
                    "hop.alpha.missing", INFO,
                    message = "Acide alpha non renseigné : ${line.name}",
                    detail = "L'amertume ne pourra pas être calculée sans l'acide alpha réel du paquet.$hint",
                    suggestion = "Relevez le pourcentage d'acide alpha sur l'étiquette.",
                    fields = fields,
                )
            }
            if (alpha != null && catalogRange != null && alpha !in catalogRange) {
                report(
                    "hop.alpha.outsideCatalogRange", INFO,
                    message = "Acide alpha hors de la plage du catalogue : ${line.name}",
                    detail = "Vous avez saisi ${formatter.measure(alpha, "%", 1)}, la $rangeLabel est " +
                        "${percentRange(catalogRange)}. Les lots varient : la valeur de votre étiquette fait foi.",
                    fields = fields,
                )
            }
            when (line.stage) {
                IngredientStage.BOIL -> if (line.timingMinutes == null) {
                    missingTiming(line, "Moment d'ajout non défini", "Indiquez à combien de minutes de la fin de " +
                        "l'ébullition le houblon est ajouté.")
                }
                IngredientStage.WHIRLPOOL -> {
                    if (line.timingMinutes == null) {
                        missingTiming(line, "Durée de whirlpool non définie", "Indiquez la durée du palier.")
                    }
                    if (line.temperatureC == null) {
                        report(
                            "hop.whirlpool.temperatureMissing", WARNING,
                            message = "Température de whirlpool non définie : ${line.name}",
                            detail = "L'amertume apportée par un ajout hors ébullition dépend fortement de sa température.",
                            suggestion = "Indiquez la température du palier.",
                            fields = fields,
                        )
                    }
                }
                IngredientStage.DRY_HOP -> if (line.durationDays == null) {
                    report(
                        "hop.dryHop.durationMissing", INFO,
                        message = "Durée de dry hop non définie : ${line.name}",
                        fields = fields,
                    )
                }
                else -> Unit
            }
        }
    }

    private fun MutableList<ValidationIssue>.missingTiming(line: RecipeIngredient, message: String, suggestion: String) {
        report(
            "hop.timing.missing", WARNING,
            message = "$message : ${line.name}",
            detail = "Le temps d'infusion détermine l'amertume et les arômes extraits.",
            suggestion = suggestion,
            fields = listOf(line.name),
        )
    }

    private fun MutableList<ValidationIssue>.yeasts(recipe: Recipe, catalog: Catalog) {
        val yeasts = recipe.ingredientsOf(IngredientKind.YEAST)
        if (yeasts.isEmpty()) {
            report(
                "yeast.none", WARNING,
                message = "Aucune levure",
                detail = "Sans levure ajoutée, la fermentation n'est pas prévue.",
                suggestion = "Ajoutez une levure.",
                fields = listOf("yeast"),
            )
        }
        if (yeasts.size > 1) {
            report(
                "yeast.multiple", INFO,
                message = "Plusieurs levures dans la recette",
                detail = "C'est possible (mélange de souches). Chaque levure est vérifiée séparément.",
                fields = listOf("yeast"),
            )
        }
        val low = recipe.process.fermentationTemperatureMinC
        val high = recipe.process.fermentationTemperatureMaxC
        val planned = listOfNotNull(low, high)
        for (line in yeasts) {
            val entry = line.catalogId?.let { catalog.yeast(it) } ?: continue
            val range = entry.fermentationTemperatureC ?: continue
            if (planned.all { it in range }) continue
            report(
                "yeast.temperature.outsideRange", WARNING,
                message = "Température de fermentation hors de la plage de ${entry.name}",
                detail = "Plage du fabricant : ${temperatureRange(range)}. Votre recette prévoit " +
                    "${planned.distinct().joinToString(" à ") { temperature(it) }}. Hors plage, la fermentation " +
                    "peut ralentir ou produire des arômes indésirables.",
                suggestion = "Ajustez la température ou choisissez une autre levure.",
                fields = listOf("fermentationTemperature", entry.name),
            )
        }
        if (low != null && high != null && low > high) {
            report(
                "process.fermentation.inverted", ERROR,
                message = "Plage de température de fermentation inversée",
                detail = "Le minimum (${temperature(low)}) dépasse le maximum (${temperature(high)}).",
                fields = listOf("fermentationTemperature"),
            )
        }
    }

    private fun MutableList<ValidationIssue>.grainBill(recipe: Recipe, catalog: Catalog) {
        val lines = RecipeGrainBill.lines(recipe, catalog)
        if (lines.isEmpty()) return
        val summary = when (val result = RecipeGrainBill.calculate(recipe, catalog, formatter)) {
            is CalculationResult.Computed -> result.value
            is CalculationResult.NonCalculable -> {
                report(
                    "grain.composition.notCalculable", INFO,
                    message = "Composition des céréales non calculable",
                    detail = "Il manque : ${result.missing.joinToString(", ") { it.label }}. Les règles sur la " +
                        "composition des céréales ne sont pas évaluées.",
                    fields = listOf("malts"),
                )
                return
            }
        }

        fun share(selected: (RecipeIngredient) -> Boolean): Double {
            val mass = lines.filter(selected).fold(Mass.ZERO) { sum, line -> sum + checkNotNull(line.mass) }
            return mass / summary.totalMass
        }

        val specialty = share { catalog.maltCategoryOf(it) in SPECIALTY_CATEGORIES }
        if (specialty > thresholds.specialtyMaxShare) {
            report(
                "grain.specialtyShare", WARNING,
                message = "Beaucoup de malts spéciaux (${share(specialty)})",
                detail = "Règle empirique (non normative) : au-delà d'environ ${share(thresholds.specialtyMaxShare)} " +
                    "de la céréale, caramel et torréfié dominent le profil et alourdissent la bière.",
                suggestion = "Réduisez la part de malts spéciaux au profit du malt de base.",
                fields = listOf("malts"),
            )
        }
        val hasFiltrationAid =
            recipe.ingredientsOf(IngredientKind.MALT).any { catalog.maltCategoryOf(it) == MaltCategory.HULLS }
        val risk = share { line -> line.catalogId?.let { catalog.malt(it) }?.tags?.contains(FILTRATION_RISK) == true }
        if (risk >= thresholds.filtrationRiskMinShare && !hasFiltrationAid) {
            report(
                "grain.filtrationRisk", WARNING,
                message = "Risque de colmatage (${share(risk)} de céréales à risque, sans aide à la filtration)",
                detail = "Règle empirique (non normative) : blé et avoine forment une pâte gluante qui peut " +
                    "boucher le lit de grains. Le repère « risque de colmatage » du catalogue est indicatif.",
                suggestion = "Ajoutez des balles de riz (aide à la filtration).",
                fields = listOf("malts"),
            )
        }
    }

    private fun MutableList<ValidationIssue>.targets(recipe: Recipe, catalog: Catalog) {
        val (og, fgMin, fgMax) = recipe.targets
        if (fgMin != null && fgMax != null && fgMin > fgMax) {
            report(
                "target.fg.inverted", ERROR,
                message = "Plage de densité finale inversée",
                detail = "Le minimum (${gravity(fgMin)}) dépasse le maximum (${gravity(fgMax)}).",
                fields = listOf("finalGravity"),
            )
        }
        val highestFg = fgMax ?: fgMin
        if (og != null && highestFg != null && highestFg >= og) {
            report(
                "target.fg.aboveOG", ERROR,
                message = "La densité finale visée n'est pas inférieure à la densité initiale",
                detail = "La fermentation consomme du sucre : la densité baisse. DI visée ${gravity(og)}, " +
                    "DF visée ${gravity(highestFg)}.",
                fields = listOf("originalGravity", "finalGravity"),
            )
        }
        val styleId = recipe.referenceStyleId ?: return
        val style = catalog.style(styleId)
        if (style == null) {
            report(
                "style.reference.notFound", WARNING,
                message = "Style de référence introuvable dans le catalogue",
                detail = "Le style « $styleId » est absent de la version actuelle du catalogue.",
                fields = listOf("style"),
            )
            return
        }
        compareWithStyle(recipe.targets, style)
    }

    private fun MutableList<ValidationIssue>.compareWithStyle(targets: RecipeTargets, style: BeerStyle) {
        val og = targets.originalGravity
        if (og != null && og !in style.originalGravity) {
            report(
                "target.og.outsideStyle", INFO,
                message = "DI visée hors de la plage du style ${style.name}",
                detail = "Valeur théorique saisie : ${gravity(og)}. Plage BJCP : " +
                    "${gravityRange(style.originalGravity)}. Les plages d'un style sont des repères, pas des obligations.",
                fields = listOf("originalGravity"),
            )
        }
        val outside = listOfNotNull(targets.finalGravityMin, targets.finalGravityMax)
            .firstOrNull { it !in style.finalGravity }
        if (outside != null) {
            report(
                "target.fg.outsideStyle", INFO,
                message = "DF visée hors de la plage du style ${style.name}",
                detail = "Valeur théorique saisie : ${gravity(outside)}. Plage BJCP : " +
                    "${gravityRange(style.finalGravity)}.",
                fields = listOf("finalGravity"),
            )
        }
        report(
            "style.comparison.pending", INFO,
            message = "Comparaison au style limitée à vos objectifs",
            detail = "Cette analyse compare vos objectifs théoriques au style, pas les estimations " +
                "calculées de la recette.",
            fields = listOf("style"),
        )
    }

    private fun share(value: Double) = formatter.measure(value * 100, "%", 0)

    private fun percentRange(range: ValueRange) = formatter.numberRange(range, "%", maxDecimals = 1)

    private fun temperature(celsius: Double) = formatter.temperature(Temperature.celsius(celsius))

    private fun temperatureRange(celsius: ValueRange): String = when (formatter.preferences.temperature) {
        TemperatureUnit.CELSIUS -> formatter.numberRange(celsius, "°C", maxDecimals = 1)
        TemperatureUnit.FAHRENHEIT -> {
            fun convert(value: Double) = Temperature.celsius(value).fahrenheit
            val converted = ValueRange(celsius.min?.let(::convert), celsius.max?.let(::convert))
            formatter.numberRange(converted, "°F", maxDecimals = 1)
        }
    }

    private fun gravity(value: Double) = formatter.gravity(Gravity.specificGravity(value))

    private fun gravityRange(range: ValueRange) = formatter.range(range, ::gravity)

    private companion object {
        const val FILTRATION_RISK = "filtration-risk"
        val SPECIALTY_CATEGORIES = setOf(MaltCategory.SPECIALTY, MaltCategory.CRYSTAL, MaltCategory.ROASTED)
    }
}
