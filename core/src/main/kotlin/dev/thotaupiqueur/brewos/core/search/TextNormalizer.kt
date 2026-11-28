package dev.thotaupiqueur.brewos.core.search

import java.text.Normalizer
import java.util.Locale

/** Normalises text for search: ignores case, accents, apostrophe variants and extra spaces. */
object TextNormalizer {
    // Replaced before decomposition, which would otherwise split U+00B4 into a space and an accent.
    private val apostrophes = Regex("[\u2019\u2018\u02BC\u00B4`\u2032\uFF07]")
    private val combiningMarks = Regex("\\p{Mn}+")

    fun fold(text: String): String {
        // Compatibility decomposition also maps full-width characters and no-break spaces.
        val decomposed = Normalizer.normalize(apostrophes.replace(text, "'"), Normalizer.Form.NFKD)
        return splitWords(combiningMarks.replace(decomposed, "").lowercase(Locale.ROOT)).joinToString(" ")
    }

    /** Normalised words of a query. A blank query has none. */
    fun tokens(query: String): List<String> = splitWords(fold(query))

    private fun splitWords(text: String): List<String> {
        val words = mutableListOf<String>()
        val word = StringBuilder()
        for (char in text) {
            if (!char.isWhitespace()) {
                word.append(char)
            } else if (word.isNotEmpty()) {
                words.add(word.toString())
                word.clear()
            }
        }
        if (word.isNotEmpty()) words.add(word.toString())
        return words
    }
}
