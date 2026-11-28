package dev.thotaupiqueur.brewos.domain.search

import dev.thotaupiqueur.brewos.core.search.TextNormalizer
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.catalog.MaltCategory
import dev.thotaupiqueur.brewos.domain.catalog.YeastForm
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.text.Collator
import java.util.Locale

/** The declaration order is the display order of equally relevant results. */
enum class SearchResultKind { RECIPE, STYLE, MALT, HOP, YEAST, ADDITIVE, WATER }

/** What a result points to; the interface turns it into a destination. */
sealed interface SearchTarget {
    data class Recipe(val id: String) : SearchTarget
    data class Entry(val category: CatalogCategory, val id: String) : SearchTarget
    data class Style(val id: String) : SearchTarget
}

data class SearchResult(
    val kind: SearchResultKind,
    val title: String,
    val subtitle: String,
    val target: SearchTarget,
)

/** French names of the catalogue enumerations, supplied by the interface; they are searchable. */
interface SearchLabels {
    fun maltCategory(category: MaltCategory): String
    fun yeastForm(form: YeastForm): String
}

/**
 * Search over recipes, styles and the catalogue. It ignores case and accents, and every word of the
 * query must be present.
 */
class GlobalSearch(private val labels: SearchLabels, private val maxResultsPerKind: Int = 20) {

    private class Scored(val score: Int, val result: SearchResult)

    /** Titles starting with the first word come first, then titles holding every word. */
    fun search(query: String, recipes: List<Recipe>, catalog: Catalog): List<SearchResult> {
        val tokens = TextNormalizer.tokens(query)
        if (tokens.isEmpty()) return emptyList()
        val found = mutableListOf<Scored>()

        fun consider(
            kind: SearchResultKind,
            title: String,
            subtitle: String,
            target: SearchTarget,
            fields: List<String?>,
        ) {
            val name = TextNormalizer.fold(title)
            val haystack = (listOf(name) + fields.filterNotNull().map(TextNormalizer::fold)).joinToString(" ")
            if (!tokens.all { it in haystack }) return
            val score = when {
                name.startsWith(tokens.first()) -> 0
                tokens.all { it in name } -> 1
                else -> 2
            }
            found += Scored(score, SearchResult(kind, title, subtitle, target))
        }

        fun entry(category: CatalogCategory, id: String) = SearchTarget.Entry(category, id)

        for (recipe in recipes) {
            consider(
                SearchResultKind.RECIPE, recipe.name, recipe.styleLabel.ifBlank { "Recette" },
                SearchTarget.Recipe(recipe.id),
                listOf(recipe.styleLabel, recipe.summary, recipe.notes) + recipe.ingredients.map { it.name },
            )
        }
        for (style in catalog.styles) {
            consider(
                SearchResultKind.STYLE, style.name, "BJCP ${style.code} · ${style.category}",
                SearchTarget.Style(style.id), listOf(style.code, style.category),
            )
        }
        for (malt in catalog.malts) {
            val category = labels.maltCategory(malt.category)
            consider(
                SearchResultKind.MALT, malt.name, listOfNotNull(malt.maker, category).joinToString(" · "),
                entry(CatalogCategory.MALTS, malt.id), listOf(malt.maker, category, malt.usageNotes) + malt.tags,
            )
        }
        for (hop in catalog.hops) {
            consider(
                SearchResultKind.HOP, hop.name, hop.origin ?: "Houblon",
                entry(CatalogCategory.HOPS, hop.id), listOf(hop.origin) + hop.aromaDescriptors,
            )
        }
        for (yeast in catalog.yeasts) {
            val form = labels.yeastForm(yeast.form)
            consider(
                SearchResultKind.YEAST, yeast.name, listOfNotNull(yeast.maker, form).joinToString(" · "),
                entry(CatalogCategory.YEASTS, yeast.id), listOf(yeast.maker, yeast.type, yeast.flocculation, form),
            )
        }
        for (additive in catalog.additives) {
            consider(
                SearchResultKind.ADDITIVE, additive.name, additive.category,
                entry(CatalogCategory.ADDITIVES, additive.id), listOf(additive.category, additive.usageNotes),
            )
        }
        for (water in catalog.waterProfiles) {
            consider(
                SearchResultKind.WATER, water.name, "Profil d'eau",
                entry(CatalogCategory.WATERS, water.id), emptyList(),
            )
        }

        val collator = Collator.getInstance(Locale.FRANCE)
        val kept = mutableMapOf<SearchResultKind, Int>()
        return found
            .sortedWith(
                compareBy<Scored> { it.score }
                    .thenBy { it.result.kind }
                    .then { a, b -> collator.compare(a.result.title, b.result.title) },
            )
            .map { it.result }
            .filter { kept.merge(it.kind, 1, Int::plus)!! <= maxResultsPerKind }
    }
}
