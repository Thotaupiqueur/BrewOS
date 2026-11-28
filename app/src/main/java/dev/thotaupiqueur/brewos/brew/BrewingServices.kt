package dev.thotaupiqueur.brewos.brew

import dev.thotaupiqueur.brewos.domain.backup.BackupRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.water.WaterQualitySource

/** What the brewing screens depend on. */
class BrewingServices(
    val store: BrewingStore,
    val water: WaterQualitySource,
    val backups: BackupRepository,
    val exchanges: ExchangeRepository,
    /** Makes every store read the restored data. */
    val onRestored: () -> Unit,
)
