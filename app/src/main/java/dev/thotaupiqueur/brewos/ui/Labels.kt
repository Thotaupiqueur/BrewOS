package dev.thotaupiqueur.brewos.ui

import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.ProvenanceSummary
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import dev.thotaupiqueur.brewos.domain.recipe.AmountUnit
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.IngredientStage
import dev.thotaupiqueur.brewos.domain.recipe.RecipeDifficulty
import dev.thotaupiqueur.brewos.domain.search.SearchLabels
import dev.thotaupiqueur.brewos.domain.search.SearchResultKind
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/* French names of the enumerations (decision A-010), kept in Kotlin so that they are testable. */

val RecipeDifficulty.label: String
    get() = when (this) {
        RecipeDifficulty.BEGINNER -> "Débutant"
        RecipeDifficulty.INTERMEDIATE -> "Intermédiaire"
        RecipeDifficulty.ADVANCED -> "Avancé"
    }

val IngredientKind.label: String
    get() = when (this) {
        IngredientKind.MALT -> "Malt ou céréale"
        IngredientKind.HOP -> "Houblon"
        IngredientKind.YEAST -> "Levure"
        IngredientKind.ADDITIVE -> "Autre ingrédient"
    }

val IngredientKind.pluralLabel: String
    get() = when (this) {
        IngredientKind.MALT -> "Malts et céréales"
        IngredientKind.HOP -> "Houblons"
        IngredientKind.YEAST -> "Levure"
        IngredientKind.ADDITIVE -> "Autres ingrédients"
    }

val IngredientStage.label: String
    get() = when (this) {
        IngredientStage.MASH -> "Empâtage"
        IngredientStage.FIRST_WORT -> "First wort hopping"
        IngredientStage.BOIL -> "Ébullition"
        IngredientStage.WHIRLPOOL -> "Whirlpool"
        IngredientStage.DRY_HOP -> "Dry hop"
        IngredientStage.FERMENTATION -> "Fermentation"
        IngredientStage.PACKAGING -> "Conditionnement"
    }

val AmountUnit.symbol: String
    get() = when (this) {
        AmountUnit.GRAMS -> "g"
        AmountUnit.KILOGRAMS -> "kg"
        AmountUnit.MILLILITERS -> "mL"
        AmountUnit.LITERS -> "L"
    }

val CatalogCategory.title: String
    get() = when (this) {
        CatalogCategory.MALTS -> "Malts et céréales"
        CatalogCategory.HOPS -> "Houblons"
        CatalogCategory.YEASTS -> "Levures"
        CatalogCategory.ADDITIVES -> "Autres ingrédients"
        CatalogCategory.WATERS -> "Profils d'eau"
    }

val SearchResultKind.title: String
    get() = when (this) {
        SearchResultKind.RECIPE -> "Recettes"
        SearchResultKind.STYLE -> "Styles"
        SearchResultKind.MALT -> "Malts et céréales"
        SearchResultKind.HOP -> "Houblons"
        SearchResultKind.YEAST -> "Levures"
        SearchResultKind.ADDITIVE -> "Autres ingrédients"
        SearchResultKind.WATER -> "Profils d'eau"
    }

val MaltCategory.label: String
    get() = when (this) {
        MaltCategory.BASE -> "Malt de base"
        MaltCategory.SPECIALTY -> "Malt spécial"
        MaltCategory.CRYSTAL -> "Malt caramel"
        MaltCategory.ROASTED -> "Malt torréfié"
        MaltCategory.ADJUNCT -> "Céréale non maltée"
        MaltCategory.SUGAR -> "Sucre"
        MaltCategory.HULLS -> "Aide à la filtration"
    }

val YeastForm.label: String
    get() = when (this) {
        YeastForm.DRY -> "Sèche"
        YeastForm.LIQUID -> "Liquide"
    }

object AppSearchLabels : SearchLabels {
    override fun maltCategory(category: MaltCategory) = category.label
    override fun yeastForm(form: YeastForm) = form.label
}

val Reliability.label: String
    get() = when (this) {
        Reliability.MANUFACTURER -> "Données du fabricant"
        Reliability.BIBLIOGRAPHIC -> "Source bibliographique"
        Reliability.USER_ENTERED -> "Saisie par l'utilisateur"
        Reliability.INDICATIVE -> "Indicatif · non vérifié"
    }

val ValidationSeverity.label: String
    get() = when (this) {
        ValidationSeverity.INFO -> "Information"
        ValidationSeverity.WARNING -> "Avertissement"
        ValidationSeverity.ERROR -> "Erreur"
    }

private val longDay = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRANCE)

fun longDate(day: LocalDate): String = day.format(longDay)

/** The weakest reliability of an entry, with the oldest check date when it claims a document. */
fun provenanceText(summary: ProvenanceSummary): String {
    val checked = summary.reliability == Reliability.MANUFACTURER ||
        summary.reliability == Reliability.BIBLIOGRAPHIC
    val date = summary.verifiedOn?.takeIf { checked }?.let { " · vérifié le ${longDate(it)}" }.orEmpty()
    return summary.reliability.label + date
}
