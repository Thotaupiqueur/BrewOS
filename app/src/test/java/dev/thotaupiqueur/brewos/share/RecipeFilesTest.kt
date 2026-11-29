package dev.thotaupiqueur.brewos.share

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class RecipeFilesTest {

    @Test
    fun theFileNameKeepsTheRecipeNameInSafeCharacters() {
        assertEquals("brewos-recette-yuzu-haze.json", recipeFileName("Yuzu Haze"))
        assertEquals("brewos-recette-biere-d-ete-n-2.json", recipeFileName("  Bière d'été n°2 "))
    }

    /** A name cannot lead outside the shared folder. */
    @Test
    fun aNameNeverBecomesAPath() {
        assertEquals("brewos-recette-databases-brewos.json", recipeFileName("../databases/brewos"))
        assertEquals("brewos-recette.json", recipeFileName("../.."))
        assertEquals("brewos-recette.json", recipeFileName(""))
    }

    @Test
    fun aLongNameIsShortened() {
        val name = recipeFileName("a".repeat(39) + " " + "b".repeat(100))

        assertEquals("brewos-recette-" + "a".repeat(39) + ".json", name)
    }

    /** The file provider gives access to the shared folder of the cache, and to nothing else. */
    @Test
    fun theFileProviderExposesOnlyTheSharedFolder() {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/xml/shared_paths.xml"))
            .documentElement
        val children = (0 until root.childNodes.length).mapNotNull { root.childNodes.item(it) as? Element }

        assertEquals(1, children.size)
        assertTrue(children.single().tagName == "cache-path")
        assertEquals("shared/", children.single().getAttribute("path"))
    }
}
