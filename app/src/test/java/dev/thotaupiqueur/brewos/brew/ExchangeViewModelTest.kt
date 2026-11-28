package dev.thotaupiqueur.brewos.brew

import dev.thotaupiqueur.brewos.domain.exchange.ExchangeData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeException
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExistingIds
import dev.thotaupiqueur.brewos.domain.exchange.ExportRequest
import dev.thotaupiqueur.brewos.domain.exchange.ImportPlan
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeExchangeRepository : ExchangeRepository {
    var exported: ExportRequest? = null
    var imported: ImportPlan? = null
    var existing = ExistingIds()
    var failImport = false
    var incoming: ExchangeData? = null

    override suspend fun export(request: ExportRequest, now: Instant): String {
        exported = request
        return "texte"
    }

    override fun read(text: String): ExchangeData = incoming ?: throw ExchangeException("Fichier illisible.")

    override suspend fun existingIds() = existing

    override suspend fun import(plan: ImportPlan) {
        if (failImport) error("disque plein")
        imported = plan
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExchangeViewModelTest {
    private val now = Instant.parse("2026-11-28T12:00:00Z")
    private val yuzu = BuiltInRecipes.yuzuHaze(now)
    private val repository = FakeExchangeRepository()
    private var reloaded = 0

    private fun TestScope.model(preselected: String? = null): ExchangeViewModel {
        var ids = 0
        return ExchangeViewModel(repository, { reloaded++ }, preselected, now = { now }, newId = { "n${ids++}" }, scope = this)
    }

    @Test
    fun recipesAreSelectedByDefaultAndTheProfileIsNot() = runTest {
        val state = model().state.value

        assertEquals(setOf(ExchangeModule.RECIPES), state.modules)
        assertNull(state.recipeIds)
    }

    @Test
    fun aRecipeOpenedFromItsSheetIsExportedAlone() = runTest {
        val model = model(preselected = yuzu.id)

        assertEquals(setOf(yuzu.id), model.state.value.recipeIds)
        model.export()

        assertEquals(ExportRequest(setOf(ExchangeModule.RECIPES), setOf(yuzu.id)), repository.exported)
    }

    @Test
    fun theModulesAndTheRecipesCanBeChosen() = runTest {
        val model = model()
        model.toggleModule(ExchangeModule.EQUIPMENT)
        model.toggleModule(ExchangeModule.RECIPES)
        model.export()
        assertEquals(ExportRequest(setOf(ExchangeModule.EQUIPMENT), null), repository.exported)

        model.toggleModule(ExchangeModule.RECIPES)
        model.toggleRecipe("a", all = listOf("a", "b"))
        assertEquals(setOf("b"), model.state.value.recipeIds)
        model.toggleRecipe("a", all = listOf("a", "b"))
        assertNull("Every recipe chosen again means all, new ones included.", model.state.value.recipeIds)
    }

    @Test
    fun nothingIsExportedWithoutAModule() = runTest {
        val model = model()
        model.toggleModule(ExchangeModule.RECIPES)

        assertFalse(model.state.value.canExport)
        assertNull(model.export())
    }

    @Test
    fun theFileNameSaysWhatItHolds() = runTest {
        assertEquals("brewos-recettes-2026-11-28.json", model().fileName())
        val model = model()
        model.toggleModule(ExchangeModule.WATERS)
        assertEquals("brewos-donnees-2026-11-28.json", model.fileName())
    }

    @Test
    fun aFileIsReadThenImportedOnlyAfterConfirmation() = runTest {
        repository.incoming = ExchangeData(now, setOf(ExchangeModule.RECIPES), recipes = listOf(yuzu))
        repository.existing = ExistingIds(recipes = setOf(yuzu.id))
        val model = model()

        model.prepare("fichier")
        advanceUntilIdle()
        val pending = checkNotNull(model.state.value.pending)
        assertEquals(1, pending.plan.copies)
        assertNull(repository.imported)

        model.confirmImport()
        advanceUntilIdle()

        assertEquals("Yuzu Haze (importée)", repository.imported?.recipes?.single()?.name)
        assertEquals(1, reloaded)
        assertEquals("Ajouté : 1 recette(s), 0 matériel(s), 0 eau(x), 0 brassin(s). 1 copie(s) à cause d'identifiants déjà utilisés.", model.state.value.message)
    }

    @Test
    fun theProfileOfTheFileReplacesTheCurrentOneOnlyWhenChosen() = runTest {
        repository.incoming = ExchangeData(
            now, setOf(ExchangeModule.PROFILE), profile = UserProfile.default(now).copy(displayName = "Autre"),
        )
        val model = model()
        model.prepare("fichier")
        advanceUntilIdle()
        assertNull(model.state.value.pending?.plan?.profile)
        assertTrue(model.state.value.pending!!.offersProfile)

        model.setIncludeProfile(true)
        advanceUntilIdle()
        assertEquals("Autre", model.state.value.pending?.plan?.profile?.displayName)
    }

    @Test
    fun anUnreadableFileOrAFailedImportSaysSoAndChangesNothing() = runTest {
        val model = model()
        model.prepare("n'importe quoi")
        advanceUntilIdle()
        assertEquals("Fichier illisible.", model.state.value.message)

        repository.incoming = ExchangeData(now, setOf(ExchangeModule.RECIPES), recipes = listOf(yuzu))
        repository.failImport = true
        model.prepare("fichier")
        advanceUntilIdle()
        model.confirmImport()
        advanceUntilIdle()

        assertEquals("L'import a échoué : rien n'a été ajouté.", model.state.value.message)
        assertEquals(0, reloaded)
    }
}
