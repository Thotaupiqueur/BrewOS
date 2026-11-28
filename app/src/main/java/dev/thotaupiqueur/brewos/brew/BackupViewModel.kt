package dev.thotaupiqueur.brewos.brew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thotaupiqueur.brewos.domain.backup.BackupData
import dev.thotaupiqueur.brewos.domain.backup.BackupException
import dev.thotaupiqueur.brewos.domain.backup.BackupRepository
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupState(
    val busy: Boolean = false,
    /** A backup that was read and waits for the confirmation to replace the data. */
    val pending: BackupData? = null,
    val message: String? = null,
)

class BackupViewModel(
    private val repository: BackupRepository,
    /** Makes the screens read the restored data. */
    private val onRestored: () -> Unit,
    private val now: () -> Instant = Instant::now,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val workScope = scope ?: viewModelScope
    private val mutableState = MutableStateFlow(BackupState())
    val state: StateFlow<BackupState> = mutableState.asStateFlow()

    /** The backup text, or null when it could not be produced. */
    suspend fun export(): String? = try {
        repository.export(now())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        report("La sauvegarde n'a pas pu être préparée.")
        null
    }

    /** Reads a backup without changing anything. */
    fun prepare(text: String) {
        mutableState.value = try {
            BackupState(pending = repository.read(text))
        } catch (error: BackupException) {
            BackupState(message = error.message)
        }
    }

    fun cancelRestore() = mutableState.update { it.copy(pending = null) }

    fun confirmRestore() {
        val data = mutableState.value.pending ?: return
        mutableState.value = BackupState(busy = true)
        workScope.launch {
            try {
                repository.restore(data)
                onRestored()
                report("Sauvegarde restaurée.")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                report("La restauration a échoué : rien n'a été modifié.")
            }
        }
    }

    fun report(message: String) {
        mutableState.value = BackupState(message = message)
    }
}
