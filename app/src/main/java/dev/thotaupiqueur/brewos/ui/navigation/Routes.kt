package dev.thotaupiqueur.brewos.ui.navigation

import android.net.Uri
import androidx.navigation.NavController
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.search.SearchTarget

/** Only delivered features have a destination. */
internal object Routes {
    const val RECIPES = "recipes"
    const val RECIPE = "recipes/view/{id}"
    const val ANALYSIS = "recipes/analysis/{id}"
    const val NEW_RECIPE = "recipes/new"
    const val EDIT_RECIPE = "recipes/edit/{id}"

    const val CATALOG = "catalog"
    const val CATEGORY = "catalog/category/{category}"
    const val ENTRY = "catalog/entry/{category}/{id}"
    const val STYLE = "catalog/style/{id}"
    const val SYNC = "catalog/sync"

    const val SETTINGS = "settings"
    const val PROFILE = "settings/profile"
    const val UNITS = "settings/units"
    const val APPEARANCE = "settings/appearance"

    // Identifiers are encoded: a downloaded catalogue may use any character.
    fun recipe(id: String) = "recipes/view/${Uri.encode(id)}"
    fun analysis(id: String) = "recipes/analysis/${Uri.encode(id)}"
    fun editRecipe(id: String) = "recipes/edit/${Uri.encode(id)}"
    fun category(category: CatalogCategory) = "catalog/category/${category.name}"
    fun entry(category: CatalogCategory, id: String) = "catalog/entry/${category.name}/${Uri.encode(id)}"
    fun style(id: String) = "catalog/style/${Uri.encode(id)}"

    fun target(target: SearchTarget): String = when (target) {
        is SearchTarget.Recipe -> recipe(target.id)
        is SearchTarget.Entry -> entry(target.category, target.id)
        is SearchTarget.Style -> style(target.id)
    }
}

internal fun NavController.open(route: String) = navigate(route) { launchSingleTop = true }

/** Closing a given destination is idempotent: a double tap cannot also remove the screen below. */
internal fun NavController.close(route: String) {
    popBackStack(route, inclusive = true)
}
