package dev.thotaupiqueur.brewos.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The picture being chosen in a form. Nothing is stored here. */
class AvatarDraft(initial: Avatar?, private val scope: () -> CoroutineScope) {
    var avatar by mutableStateOf(initial)
        private set
    var failed by mutableStateOf(false)
        private set
    var isImporting by mutableStateOf(false)
        private set

    private var request: Job? = null

    /** [load] returns `null` when the chosen file cannot be read as an image. */
    fun import(load: suspend () -> Avatar?) {
        request?.cancel()
        isImporting = true
        failed = false
        request = scope().launch {
            val imported = load()
            if (imported == null) failed = true else avatar = imported
            isImporting = false
        }
    }

    fun remove() = reset(null)

    /** Cancels any import and shows [value]. */
    fun reset(value: Avatar?) {
        request?.cancel()
        isImporting = false
        failed = false
        avatar = value
    }
}
