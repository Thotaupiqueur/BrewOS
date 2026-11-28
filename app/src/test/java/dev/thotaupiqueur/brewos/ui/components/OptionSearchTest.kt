package dev.thotaupiqueur.brewos.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class OptionSearchTest {
    private val options = listOf(1 to "East Kent Golding", 2 to "Élan", 3 to "Saaz")

    private fun search(query: String) = matchingOptions(options, query).map { it.first }

    @Test
    fun theSearchIgnoresAccentsAndCaseAndRequiresEveryWord() {
        assertEquals(listOf(1, 2, 3), search(""))
        assertEquals(listOf(2), search("elan"))
        assertEquals(listOf(1), search("gold KENT"))
        assertEquals(emptyList<Int>(), search("saaz kent"))
    }
}
