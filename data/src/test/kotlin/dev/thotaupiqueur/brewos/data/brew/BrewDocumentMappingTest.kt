package dev.thotaupiqueur.brewos.data.brew

import dev.thotaupiqueur.brewos.data.backup.BackupFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class BrewDocumentMappingTest {
    private val manual = BackupFixtures.data.brewing.waterProfiles.single()
    private val imported = manual.copy(importRecord = BackupFixtures.importRecord)

    private fun read(vararg entities: BrewDocumentEntity) =
        BrewDocumentMapping.data(entities.toList()).waterProfiles

    @Test
    fun anImportedWaterIsStoredInFormatTwoAndReadBack() {
        val entity = BrewDocumentMapping.entity(imported)
        assertEquals(2, entity.format)
        assertEquals(listOf(imported), read(entity))
    }

    /** A water without an import record keeps the shape published as format 1. */
    @Test
    fun aWaterWithoutAnImportRecordStaysInFormatOne() {
        val entity = BrewDocumentMapping.entity(manual)
        assertEquals(1, entity.format)
        assertFalse(entity.payload.contains("importRecord"))
        assertEquals(listOf(manual), read(entity))
    }

    @Test
    fun aFormatThatDoesNotMatchItsContentOrIsUnknownIsRefused() {
        val entity = BrewDocumentMapping.entity(imported)
        for (format in listOf(1, 3)) {
            assertThrows(IllegalStateException::class.java) { read(entity.copy(format = format)) }
        }
        assertThrows(IllegalStateException::class.java) {
            read(BrewDocumentMapping.entity(manual).copy(format = 2))
        }
    }

    @Test
    fun otherDocumentsHaveNoFormatTwo() {
        val equipment = BrewDocumentMapping.entity(BackupFixtures.data.brewing.equipment.single())
        assertThrows(IllegalStateException::class.java) {
            BrewDocumentMapping.data(listOf(equipment.copy(format = 2)))
        }
    }
}
