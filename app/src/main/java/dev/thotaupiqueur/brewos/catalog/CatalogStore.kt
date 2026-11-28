package dev.thotaupiqueur.brewos.catalog

import dev.thotaupiqueur.brewos.domain.catalog.CatalogSyncResult
import dev.thotaupiqueur.brewos.domain.catalog.LoadedCatalog
import dev.thotaupiqueur.brewos.domain.catalog.SyncableCatalogRepository
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Running : SyncStatus
    data class Updated(val version: String) : SyncStatus
    data class NotNewer(val remoteVersion: String) : SyncStatus
    data class Failed(val reason: String) : SyncStatus
    data object Removed : SyncStatus
}

sealed interface CatalogState {
    data object Loading : CatalogState

    /** Not even the bundled catalogue could be loaded. No substitute is invented. */
    data class Failed(val reason: String) : CatalogState

    data class Ready(
        val loaded: LoadedCatalog,
        val syncUrl: String?,
        val sync: SyncStatus = SyncStatus.Idle,
    ) : CatalogState
}

/** Shared state of the catalogue. Loading is offline; only [synchronize] uses the network. */
class CatalogStore(
    private val repository: SyncableCatalogRepository,
    private val scope: CoroutineScope,
    private val io: CoroutineContext = Dispatchers.IO,
    private val onError: (Exception) -> Unit = {},
) {
    private val mutableState = MutableStateFlow<CatalogState>(CatalogState.Loading)
    val state: StateFlow<CatalogState> = mutableState.asStateFlow()

    private val mutex = Mutex()

    init {
        load()
    }

    fun load(): Job = scope.launch {
        mutex.withLock {
            if (mutableState.value is CatalogState.Ready) return@withLock
            mutableState.value = CatalogState.Loading
            mutableState.value = try {
                withContext(io) { CatalogState.Ready(repository.load(), repository.syncUrl()) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error)
                CatalogState.Failed(error.message.orEmpty())
            }
        }
    }

    fun synchronize(url: String): Job = operation(showProgress = true) { current ->
        val result = repository.synchronize(url)
        val ready = current.copy(syncUrl = repository.syncUrl())
        when (result) {
            is CatalogSyncResult.Updated ->
                ready.copy(loaded = result.loaded, sync = SyncStatus.Updated(result.loaded.catalog.catalogVersion))
            is CatalogSyncResult.NotNewer -> ready.copy(sync = SyncStatus.NotNewer(result.remoteVersion))
            is CatalogSyncResult.Failed -> ready.copy(sync = SyncStatus.Failed(result.reason))
        }
    }

    fun removeDownload(): Job = operation(showProgress = false) { current ->
        current.copy(loaded = repository.removeDownload(), sync = SyncStatus.Removed)
    }

    /** One storage or network operation at a time; a failure keeps the current catalogue. */
    private fun operation(showProgress: Boolean, run: (CatalogState.Ready) -> CatalogState.Ready): Job =
        scope.launch {
            mutex.withLock {
                val current = mutableState.value as? CatalogState.Ready ?: return@withLock
                if (showProgress) mutableState.value = current.copy(sync = SyncStatus.Running)
                mutableState.value = try {
                    withContext(io) { run(current) }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    onError(error)
                    current.copy(sync = SyncStatus.Failed(error.message.orEmpty()))
                }
            }
        }
}
