package dev.thotaupiqueur.brewos.ui.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.catalog.CatalogOrigin
import dev.thotaupiqueur.brewos.domain.catalog.LoadedCatalog
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.search.GlobalSearch
import dev.thotaupiqueur.brewos.domain.search.SearchTarget
import dev.thotaupiqueur.brewos.ui.AppSearchLabels
import dev.thotaupiqueur.brewos.ui.components.Disclosure
import dev.thotaupiqueur.brewos.ui.components.LinkRow
import dev.thotaupiqueur.brewos.ui.components.Notice
import dev.thotaupiqueur.brewos.ui.components.ReliabilityBadgeView
import dev.thotaupiqueur.brewos.ui.reliabilityBadge
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SearchField
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.title

@Composable
fun catalogNotice(origin: CatalogOrigin): String = stringResource(
    when (origin) {
        CatalogOrigin.BUNDLED -> R.string.catalog_notice_bundled
        CatalogOrigin.DOWNLOADED -> R.string.catalog_notice_downloaded
    },
)

/** What the catalogue values are worth, in one line, with the full notice one tap away. */
@Composable
fun CatalogReliability(origin: CatalogOrigin) {
    Disclosure(
        title = stringResource(R.string.catalog_reliability_title),
        summary = stringResource(R.string.catalog_reliability_summary),
    ) {
        SupportingText(catalogNotice(origin))
    }
}

@Composable
fun catalogVersionText(loaded: LoadedCatalog): String = stringResource(
    when (loaded.origin) {
        CatalogOrigin.BUNDLED -> R.string.catalog_bundled
        CatalogOrigin.DOWNLOADED -> R.string.catalog_downloaded
    },
    loaded.catalog.catalogVersion,
)

/** Categories and styles, or the results of a search over recipes, styles and ingredients. */
@Composable
fun CatalogScreen(
    loaded: LoadedCatalog,
    recipes: List<Recipe>,
    onOpenCategory: (CatalogCategory) -> Unit,
    onOpen: (SearchTarget) -> Unit,
    onOpenSync: () -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val catalog = loaded.catalog
    val results = remember(query, recipes, catalog) {
        GlobalSearch(AppSearchLabels).search(query, recipes, catalog)
    }
    val styles = remember(catalog) { styleGroups(catalog) }

    ScreenScaffold(title = stringResource(R.string.catalog_title), onBack = onBack) {
        SearchField(stringResource(R.string.search_label), query) { query = it }
        LazyColumn(Modifier.fillMaxSize()) {
            if (query.isNotBlank()) {
                if (results.isEmpty()) {
                    item { SupportingText(stringResource(R.string.search_no_result)) }
                }
                results.groupBy { it.kind }.toSortedMap().forEach { (kind, group) ->
                    item { SectionHeader(kind.title) }
                    items(group) { result ->
                        LinkRow(result.title, result.subtitle) { onOpen(result.target) }
                        HorizontalDivider()
                    }
                }
            } else {
                item { CatalogReliability(loaded.origin) }
                loaded.notice?.let { item { Notice(it) } }
                item { SectionHeader(stringResource(R.string.catalog_categories)) }
                items(CatalogCategory.entries) { category ->
                    LinkRow(category.title) { onOpenCategory(category) }
                }
                item { SectionHeader(stringResource(R.string.catalog_styles)) }
                styles.forEach { group ->
                    item { SupportingText(group.category) }
                    items(group.styles) { style ->
                        LinkRow("${style.code} · ${style.name}") { onOpen(SearchTarget.Style(style.id)) }
                    }
                }
                item {
                    HorizontalDivider()
                    SectionHeader(stringResource(R.string.catalog_data))
                    LinkRow(stringResource(R.string.sync_title), catalogVersionText(loaded), onOpenSync)
                }
            }
        }
    }
}

@Composable
fun CatalogCategoryScreen(
    loaded: LoadedCatalog,
    category: CatalogCategory,
    onOpenEntry: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val rows = remember(loaded.catalog, category, query) { categoryRows(loaded.catalog, category, query) }

    ScreenScaffold(title = category.title, onBack = onBack) {
        SearchField(stringResource(R.string.search_category_label), query) { query = it }
        LazyColumn(Modifier.fillMaxSize()) {
            if (rows.isEmpty()) {
                item { SupportingText(stringResource(R.string.search_no_result)) }
            }
            items(rows, key = { it.id }) { row ->
                ListItem(
                    headlineContent = { Text(row.title) },
                    supportingContent = { Text(row.subtitle) },
                    trailingContent = { ReliabilityBadgeView(reliabilityBadge(row.provenance)) },
                    modifier = Modifier.clickable(role = Role.Button) { onOpenEntry(row.id) },
                )
                HorizontalDivider()
            }
        }
    }
}
