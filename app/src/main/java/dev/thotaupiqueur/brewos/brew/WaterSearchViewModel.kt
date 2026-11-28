package dev.thotaupiqueur.brewos.brew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thotaupiqueur.brewos.domain.water.WaterImport
import dev.thotaupiqueur.brewos.domain.water.WaterQualitySource
import dev.thotaupiqueur.brewos.domain.water.WaterSector
import dev.thotaupiqueur.brewos.domain.water.WaterSourceException
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WaterSearchState(
    val loading: Boolean = false,
    /** Null before any search; empty when the search found nothing. */
    val sectors: List<WaterSector>? = null,
    /** A downloaded analysis, not saved yet. */
    val preview: WaterImport? = null,
    val error: String? = null,
)

/** Search in the public water database. Requests are only sent on the user's action. */
class WaterSearchViewModel(
    private val source: WaterQualitySource,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val today: () -> LocalDate = LocalDate::now,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val requestScope = scope ?: viewModelScope
    private val mutableState = MutableStateFlow(WaterSearchState())
    val state: StateFlow<WaterSearchState> = mutableState.asStateFlow()
    private var request: Job? = null

    fun search(query: String) = run(WaterSearchState(loading = true)) {
        WaterSearchState(sectors = source.searchSectors(query))
    }

    fun select(sector: WaterSector) {
        val sectors = mutableState.value.sectors
        run(WaterSearchState(loading = true, sectors = sectors)) {
            WaterSearchState(sectors = sectors, preview = source.fetchProfile(sector, today(), newId()))
        }
    }

    fun closePreview() = mutableState.update { it.copy(preview = null) }

    private fun run(pending: WaterSearchState, call: () -> WaterSearchState) {
        request?.cancel()
        mutableState.value = pending
        request = requestScope.launch {
            mutableState.value = try {
                withContext(io) { call() }
            } catch (error: WaterSourceException) {
                pending.copy(loading = false, error = error.message)
            }
        }
    }
}
