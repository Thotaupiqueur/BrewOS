package dev.thotaupiqueur.brewos.ui.navigation

import android.net.Uri
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.domain.search.SearchTarget

/** Only delivered features have a destination. */
internal object Routes {
    const val HOME = "home"
    const val ME = "me"

    const val IMPORT = "import"

    const val RECIPES = "recipes"
    const val RECIPE = "recipes/view/{id}"
    const val ANALYSIS = "recipes/analysis/{id}"
    const val NEW_RECIPE = "recipes/new"
    const val EDIT_RECIPE = "recipes/edit/{id}"

    const val CALCULATIONS = "recipes/calculations/{id}"
    const val SALTS = "recipes/salts/{id}"

    const val BREW = "brew"
    const val SESSION = "brew/session/{id}"
    const val EQUIPMENT_LIST = "brew/equipment"
    const val EQUIPMENT = "brew/equipment/{id}"
    const val WATER_LIST = "brew/water"
    const val WATER = "brew/water/edit/{id}"
    const val WATER_SEARCH = "brew/water/search"
    const val BACKUP = "settings/backup"
    const val PROGRESS = "settings/progress"
    const val EXCHANGE ="settings/exchange?recipe={recipe}"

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
    fun calculations(id: String) = "recipes/calculations/${Uri.encode(id)}"
    fun salts(id: String) = "recipes/salts/${Uri.encode(id)}"
    fun session(id: String) = "brew/session/${Uri.encode(id)}"
    fun equipment(id: String) = "brew/equipment/${Uri.encode(id)}"
    fun water(id: String) = "brew/water/edit/${Uri.encode(id)}"
    fun category(category: CatalogCategory) = "catalog/category/${category.name}"
    fun entry(category: CatalogCategory, id: String) = "catalog/entry/${category.name}/${Uri.encode(id)}"
    fun style(id: String) = "catalog/style/${Uri.encode(id)}"

    /** With [recipeId], only that recipe is chosen for export. */
    fun exchange(recipeId: String? = null) =
        if (recipeId == null) "settings/exchange" else "settings/exchange?recipe=${Uri.encode(recipeId)}"

    fun target(target: SearchTarget): String = when (target) {
        is SearchTarget.Recipe -> recipe(target.id)
        is SearchTarget.Entry -> entry(target.category, target.id)
        is SearchTarget.Style -> style(target.id)
    }
}

internal fun NavController.open(route: String) = navigate(route) { launchSingleTop = true }

/** Shows a section of the tab bar, keeping the state of each section, as a tap on its tab does. */
internal fun NavController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Closing a given destination is idempotent: a double tap cannot also remove the screen below. */
internal fun NavController.close(route: String) {
    popBackStack(route, inclusive = true)
}
