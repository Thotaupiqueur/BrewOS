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
import dev.thotaupiqueur.brewos.profile.AvatarDraft
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import java.time.Instant
import kotlinx.coroutines.launch

/** Draft of the names and picture. Nothing is stored before [save]. Requires a loaded profile. */
class ProfileEditViewModel(private val store: ProfileStore) : ViewModel() {
    private val storedProfile: UserProfile
        get() = checkNotNull(store.state.value as? ProfileState.Ready) { "The profile is not loaded." }.profile

    val createdAt: Instant = storedProfile.createdAt

    var name by mutableStateOf(storedProfile.displayName)
        private set
    var breweryName by mutableStateOf(storedProfile.breweryName)
        private set
    val picture = AvatarDraft(storedProfile.avatar) { viewModelScope }
    val avatar: Avatar? get() = picture.avatar
    val avatarFailed: Boolean get() = picture.failed
    val isImportingAvatar: Boolean get() = picture.isImporting
    private var isSaving by mutableStateOf(false)

    /** Becomes true once the draft is stored; the screen can then close. */
    var isSaved by mutableStateOf(false)
        private set

    val nameResult: ProfileNameResult
        get() = ProfileNameValidator.validate(name)

    val breweryResult: ProfileNameResult
        get() = ProfileNameValidator.validateBrewery(breweryName)

    val canSave: Boolean
        get() {
            val result = nameResult
            val brewery = breweryResult
            return result is ProfileNameResult.Valid && brewery is ProfileNameResult.Valid &&
                !isImportingAvatar && !isSaving &&
                (result.name != storedProfile.displayName || brewery.name != storedProfile.breweryName ||
                    avatar != storedProfile.avatar)
        }

    fun onNameChange(value: String) {
        name = value
    }

    fun onBreweryNameChange(value: String) {
        breweryName = value
    }

    /** [load] returns `null` when the chosen file cannot be read as an image. */
    fun importAvatar(load: suspend () -> Avatar?) = picture.import(load)

    fun removeAvatar() = picture.remove()

    fun save() {
        if (!canSave) return
        val cleaned = (nameResult as ProfileNameResult.Valid).name
        val brewery = (breweryResult as ProfileNameResult.Valid).name
        val draftAvatar = avatar
        isSaving = true
        viewModelScope.launch {
            if (store.update { it.copy(displayName = cleaned, breweryName = brewery, avatar = draftAvatar) }.await()) {
                name = cleaned
                breweryName = brewery
                isSaved = true
            }
            isSaving = false
        }
    }
}
