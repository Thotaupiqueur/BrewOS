package dev.thotaupiqueur.brewos.ui

import dev.thotaupiqueur.brewos.data.catalog.BundledCatalogRepository
import java.io.File

/** The catalogue really shipped. Gradle runs local tests from the module directory. */
object TestCatalog {
    val catalog by lazy {
        val file = File("../data/src/main/assets/${BundledCatalogRepository.ASSET_PATH}")
        BundledCatalogRepository { file.inputStream() }.loadCatalog()
    }
}
