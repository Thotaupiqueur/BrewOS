package dev.thotaupiqueur.brewos.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameResult
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameValidator
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import java.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Draft of the name and picture. Nothing is stored before [save]. Requires a loaded profile. */
class ProfileEditViewModel(private val store: ProfileStore) : ViewModel() {
    private val storedProfile: UserProfile
        get() = checkNotNull(store.state.value as? ProfileState.Ready) { "The profile is not loaded." }.profile

    val createdAt: Instant = storedProfile.createdAt

    var name by mutableStateOf(storedProfile.displayName)
        private set
    var avatar by mutableStateOf(storedProfile.avatar)
        private set
    var avatarFailed by mutableStateOf(false)
        private set
    var isImportingAvatar by mutableStateOf(false)
        private set
    private var isSaving by mutableStateOf(false)

    /** Becomes true once the draft is stored; the screen can then close. */
    var isSaved by mutableStateOf(false)
        private set

    private var avatarImport: Job? = null

    val nameResult: ProfileNameResult
        get() = ProfileNameValidator.validate(name)

    val canSave: Boolean
        get() {
            val result = nameResult
            return result is ProfileNameResult.Valid && !isImportingAvatar && !isSaving &&
                (result.name != storedProfile.displayName || avatar != storedProfile.avatar)
        }

    fun onNameChange(value: String) {
        name = value
    }

    /** [load] returns `null` when the chosen file cannot be read as an image. */
    fun importAvatar(load: suspend () -> Avatar?) {
        avatarImport?.cancel()
        isImportingAvatar = true
        avatarFailed = false
        avatarImport = viewModelScope.launch {
            val imported = load()
            if (imported == null) avatarFailed = true else avatar = imported
            isImportingAvatar = false
        }
    }

    fun removeAvatar() {
        avatarImport?.cancel()
        isImportingAvatar = false
        avatarFailed = false
        avatar = null
    }

    fun save() {
        if (!canSave) return
        val cleaned = (nameResult as ProfileNameResult.Valid).name
        val draftAvatar = avatar
        isSaving = true
        viewModelScope.launch {
            if (store.update { it.copy(displayName = cleaned, avatar = draftAvatar) }.await()) {
                name = cleaned
                isSaved = true
            }
            isSaving = false
        }
    }
}
