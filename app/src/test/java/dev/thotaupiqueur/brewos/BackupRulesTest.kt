package dev.thotaupiqueur.brewos

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

/**
 * BrewOS data must stay out of Android's automatic backup and device transfer: the official backup
 * will be an explicit export (decision A-022).
 */
class BackupRulesTest {
    private val excluded = setOf("database" to ".", "file" to ".", "external" to ".")

    /** Android 12 and later (`dataExtractionRules`). */
    @Test
    fun dataExtractionRulesExcludeLocalDataFromBothDestinations() {
        val root = parse("data_extraction_rules.xml")

        listOf("cloud-backup", "device-transfer").forEach { section ->
            val element = root.getElementsByTagName(section).item(0) as Element?
            assertEquals(section, excluded, element?.exclusions())
        }
        assertEquals(0, root.getElementsByTagName("include").length)
    }

    /** Android 11 and earlier (`fullBackupContent`). */
    @Test
    fun legacyBackupRulesExcludeLocalData() {
        val root = parse("backup_rules.xml")

        assertEquals(excluded, root.exclusions())
        assertEquals(0, root.getElementsByTagName("include").length)
    }

    private fun parse(name: String): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/xml/$name"))
            .documentElement

    private fun Element.exclusions(): Set<Pair<String, String>> {
        val nodes = getElementsByTagName("exclude")
        return (0 until nodes.length)
            .map { nodes.item(it) as Element }
            .map { it.getAttribute("domain") to it.getAttribute("path") }
            .toSet()
    }
}
