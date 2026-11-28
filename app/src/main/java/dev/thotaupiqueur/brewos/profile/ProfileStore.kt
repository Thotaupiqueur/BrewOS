package dev.thotaupiqueur.brewos.profile

import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.profile.UserProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface ProfileState {
    data object Loading : ProfileState

    /** The stored profile could not be read. No default replaces it, so nothing can overwrite it. */
    data object LoadFailed : ProfileState

    data class Ready(val profile: UserProfile, val saveFailed: Boolean = false) : ProfileState
}

/**
 * Shared state of the local profile. A change is stored before it is published. Reads and writes run
 * one at a time in [scope], which outlives the screens, so that leaving a screen cancels nothing.
 */
class ProfileStore(
    private val repository: UserProfileRepository,
    private val scope: CoroutineScope,
    private val onError: (Exception) -> Unit = {},
) {
    private val mutableState = MutableStateFlow<ProfileState>(ProfileState.Loading)
    val state: StateFlow<ProfileState> = mutableState.asStateFlow()

    private val mutex = Mutex()

    init {
        load()
    }

    /** Loads the profile, or retries after a failure. Does nothing once it is loaded. */
    fun load(): Job = scope.launch {
        mutex.withLock {
            if (mutableState.value is ProfileState.Ready) return@withLock
            mutableState.value = ProfileState.Loading
            mutableState.value = try {
                ProfileState.Ready(repository.loadOrCreate())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error)
                ProfileState.LoadFailed
            }
        }
    }

    /** Reads the profile again after a restore, without leaving the current screen. */
    fun reload(): Job = scope.launch {
        mutex.withLock {
            mutableState.value = try {
                ProfileState.Ready(repository.loadOrCreate())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error)
                ProfileState.LoadFailed
            }
        }
    }

    /**
     * Applies [change] to the latest profile. The result is `false` if the profile is not loaded or
     * could not be stored; the previous profile is then kept.
     */
    fun update(change: (UserProfile) -> UserProfile): Deferred<Boolean> = scope.async {
        mutex.withLock {
            val current = mutableState.value as? ProfileState.Ready ?: return@withLock false
            val changed = change(current.profile)
            if (changed == current.profile) return@withLock true
            try {
                repository.save(changed)
                mutableState.value = ProfileState.Ready(changed)
                true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error)
                mutableState.value = current.copy(saveFailed = true)
                false
            }
        }
    }

    fun dismissSaveError() {
        mutableState.update { if (it is ProfileState.Ready) it.copy(saveFailed = false) else it }
    }
}
