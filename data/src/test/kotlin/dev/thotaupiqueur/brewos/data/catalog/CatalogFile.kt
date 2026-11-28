package dev.thotaupiqueur.brewos.data.catalog

import java.io.File

/** The catalogue shipped in the application. Gradle runs local tests from the module directory. */
internal object CatalogFile {
    val file = File("src/main/assets/${BundledCatalogRepository.ASSET_PATH}")

    fun repository() = BundledCatalogRepository { file.inputStream() }
}
