package dev.thotaupiqueur.brewos.data.catalog

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Checks on a device that the asset is packaged and that Android can read and decode it. */
@RunWith(AndroidJUnit4::class)
class PackagedCatalogTest {

    @Test
    fun loadsTheCatalogFromTheApplicationAssets() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val catalog = BundledCatalogRepository.fromAssets(assets).loadCatalog()
        assertEquals("2026-11-20.1", catalog.catalogVersion)
        assertEquals(15, catalog.entries.size)
    }

    @Test
    fun loadsTheOpenDataHopsFromTheApplicationAssets() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val hops = BundledCatalogRepository.fromAssets(assets, BundledCatalogRepository.OPEN_HOPS_ASSET_PATH)
            .loadCatalog().hops
        assertEquals(319, hops.size)
    }

    @Test
    fun loadsTheCrossCheckedOpenBrewingDataFromTheApplicationAssets() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val catalog = BundledCatalogRepository.fromAssets(assets, BundledCatalogRepository.OPEN_BREWING_DATA_ASSET_PATH)
            .loadCatalog()
        assertEquals(2, catalog.malts.size)
        assertEquals(2, catalog.yeasts.size)
    }
}
