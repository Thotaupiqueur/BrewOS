package dev.thotaupiqueur.brewos.data.backup

import dev.thotaupiqueur.brewos.domain.exchange.ExchangeData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeException
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExchangeCodecTest {
    private val backup = BackupFixtures.data
    private val now = Instant.parse("2026-11-28T12:00:00Z")

    private val everything = ExchangeData(
        createdAt = now,
        modules = ExchangeModule.entries.toSet(),
        profile = backup.profile,
        recipes = backup.recipes,
        equipment = backup.brewing.equipment,
        waterProfiles = backup.brewing.waterProfiles,
        sessions = backup.brewing.sessions,
    )

    private fun refused(text: String): String =
        checkNotNull(assertThrows(ExchangeException::class.java) { ExchangeCodec.decode(text) }.message)

    @Test
    fun everyModuleSurvivesARoundTrip() {
        assertEquals(everything, ExchangeCodec.decode(ExchangeCodec.encode(everything)))
    }

    @Test
    fun aRecipeFileHoldsOnlyItsRecipes() {
        val recipes = ExchangeData(now, setOf(ExchangeModule.RECIPES), recipes = backup.recipes)
        val text = ExchangeCodec.encode(recipes)

        assertEquals(recipes, ExchangeCodec.decode(text))
        assertTrue(!text.contains("\"sessions\""))
        assertTrue(!text.contains("\"profile\""))
    }

    @Test
    fun anEmptyModuleIsKeptAsSuch() {
        val empty = ExchangeData(now, setOf(ExchangeModule.EQUIPMENT))

        assertEquals(empty, ExchangeCodec.decode(ExchangeCodec.encode(empty)))
    }

    @Test
    fun aFullBackupCanBeImportedAsAnExchangeOfEveryModule() {
        val read = ExchangeCodec.decode(BackupCodec.encode(backup))

        assertEquals(everything.copy(createdAt = backup.createdAt), read)
    }

    @Test
    fun theModulesMustMatchTheSections() {
        val text = ExchangeCodec.encode(ExchangeData(now, setOf(ExchangeModule.RECIPES), recipes = backup.recipes))

        refused(text.replace("\"RECIPES\"", "\"WATERS\""))
        refused(text.replace("\"modules\": [\n        \"RECIPES\"\n    ]", "\"modules\": []"))
    }

    @Test
    fun otherFilesNewerVersionsAndUnknownKeysAreRefused() {
        val text = ExchangeCodec.encode(everything)

        assertTrue(refused("{}").contains("n'est pas un fichier BrewOS"))
        assertTrue(refused(text.replace("\"version\": 1", "\"version\": 2")).contains("plus récente"))
        refused(text.replace("\"modules\"", "\"inconnu\": 1, \"modules\""))
        refused(text.dropLast(40))
    }

    @Test
    fun aDuplicatedIdentifierIsRefused() {
        val twice = ExchangeData(now, setOf(ExchangeModule.RECIPES), recipes = backup.recipes + backup.recipes)

        assertTrue(refused(ExchangeCodec.encode(twice)).contains("double"))
    }

    @Test
    fun anUnreadableBackupIsReportedAsAnExchangeError() {
        refused(BackupCodec.encode(backup).replace("\"version\": ${BackupCodec.VERSION}", "\"version\": 99"))
    }
}
