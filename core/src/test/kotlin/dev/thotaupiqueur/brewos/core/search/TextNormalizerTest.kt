package dev.thotaupiqueur.brewos.core.search

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {
    @Test
    fun ignoresCaseAndAccents() {
        assertEquals("peche eclatee", TextNormalizer.fold("Pêche Éclatée"))
        assertEquals("hallertauer magnum", TextNormalizer.fold("Hallertauer Magnum"))
        assertEquals("ca francais", TextNormalizer.fold("Ça FRANÇAIS"))
    }

    @Test
    fun decomposedAndPrecomposedAccentsAreEquivalent() {
        assertEquals(TextNormalizer.fold("pêche"), TextNormalizer.fold("pe\u0302che"))
    }

    @Test
    fun unifiesApostrophes() {
        for (apostrophe in listOf("'", "\u2019", "\u2018", "\u02BC", "\u00B4", "`", "\u2032", "\uFF07")) {
            assertEquals(
                "apostrophe U+%04X".format(apostrophe[0].code),
                "flocons d'avoine",
                TextNormalizer.fold("Flocons d${apostrophe}AVOINE"),
            )
        }
    }

    @Test
    fun trimsAndCollapsesEveryKindOfSpace() {
        assertEquals("peche eclatee", TextNormalizer.fold("  Pêche \t\n  Éclatée "))
        assertEquals("20 l de mout", TextNormalizer.fold("20\u00A0L\u202Fde\u2009moût"))
        assertEquals("", TextNormalizer.fold(" \u00A0 "))
    }

    @Test
    fun ignoresCharacterWidth() {
        assertEquals("citra", TextNormalizer.fold("\uFF23\uFF29\uFF34\uFF32\uFF21"))
    }

    @Test
    fun doesNotDependOnTheDeviceLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals("citra pils", TextNormalizer.fold("CITRA PILS"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun tokens() {
        assertEquals(listOf("citra", "houblon"), TextNormalizer.tokens("  Citra   hOUblon "))
        assertTrue(TextNormalizer.tokens("   ").isEmpty())
    }
}
