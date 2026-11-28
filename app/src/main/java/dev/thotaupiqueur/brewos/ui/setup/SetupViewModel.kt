package dev.thotaupiqueur.brewos.ui.setup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameResult
import dev.thotaupiqueur.brewos.domain.profile.ProfileNameValidator
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.profile.AvatarDraft
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.ui.brew.EquipmentDraft
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.launch

/** In the order of the screens. */
enum class SetupStep(val canBeSkipped: Boolean) {
    WELCOME(false),
    IDENTITY(true),
    UNITS(true),
    WATER(true),
    EQUIPMENT(true),
    SUMMARY(false),
}

/** What could not be stored. */
enum class SetupFailure { BREWING_DATA, PROFILE }

/**
 * Draft of the first launch setup. Nothing is stored before [finish] or [skipSetup]. The profile is
 * stored last: until it is, the setup stays pending and the attempt can be repeated. Requires a loaded
 * profile.
 */
class SetupViewModel(
    private val profiles: ProfileStore,
    private val brewing: BrewingStore,
    private val equipmentId: String = UUID.randomUUID().toString(),
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val initial: UserProfile =
        checkNotNull(profiles.state.value as? ProfileState.Ready) { "The profile is not loaded." }.profile

    /** Empty while the profile keeps the default name. */
    private val initialName = initial.displayName.takeIf { it != UserProfile.DEFAULT_NAME }.orEmpty()

    var step by mutableStateOf(SetupStep.WELCOME)
        private set
    var name by mutableStateOf(initialName)
        private set
    var breweryName by mutableStateOf(initial.breweryName)
        private set
    val picture = AvatarDraft(initial.avatar) { viewModelScope }
    var units by mutableStateOf(initial.units)
        private set
    var water by mutableStateOf<WaterProfile?>(null)
        private set
    var equipment by mutableStateOf(EquipmentDraft.new(equipmentId))
        private set
    var isSaving by mutableStateOf(false)
        private set
    var failure by mutableStateOf<SetupFailure?>(null)
        private set

    /** What a failed attempt has already written, to be removed if the user gives it up. */
    private var storedWaterId: String? = null
    private var isEquipmentStored = false

    /** A blank name is accepted: the default name is then kept. */
    val nameError: ProfileNameResult.TooLong?
        get() = ProfileNameValidator.validate(name) as? ProfileNameResult.TooLong

    val breweryError: ProfileNameResult.TooLong?
        get() = ProfileNameValidator.validateBrewery(breweryName) as? ProfileNameResult.TooLong

    val canContinue: Boolean
        get() = when (step) {
            SetupStep.IDENTITY -> nameError == null && breweryError == null && !picture.isImporting
            SetupStep.EQUIPMENT -> equipment.isBlank || equipment.errors().isEmpty()
            else -> true
        }

    fun onNameChange(value: String) {
        name = value
    }

    fun onBreweryNameChange(value: String) {
        breweryName = value
    }

    fun onUnitsChange(change: (UnitPreferences) -> UnitPreferences) {
        units = change(units)
    }

    fun chooseWater(profile: WaterProfile) {
        water = profile
    }

    fun removeWater() {
        water = null
    }

    fun onEquipmentChange(draft: EquipmentDraft) {
        equipment = draft
    }

    fun next() {
        if (!isSaving && canContinue) move(1)
    }

    fun back() {
        if (!isSaving) move(-1)
    }

    /** Leaves the current step as if nothing had been entered on it. */
    fun skipStep() {
        if (isSaving || !step.canBeSkipped) return
        when (step) {
            SetupStep.IDENTITY -> {
                name = initialName
                breweryName = initial.breweryName
                picture.reset(initial.avatar)
            }
            SetupStep.UNITS -> units = initial.units
            SetupStep.WATER -> water = null
            SetupStep.EQUIPMENT -> equipment = EquipmentDraft.new(equipmentId)
            SetupStep.WELCOME, SetupStep.SUMMARY -> Unit
        }
        move(1)
    }

    private fun move(offset: Int) {
        val target = SetupStep.entries.getOrNull(step.ordinal + offset) ?: return
        failure = null
        step = target
    }

    fun dismissFailure() {
        failure = null
    }

    /** Ends the setup from the welcome screen without applying the draft. */
    fun skipSetup() {
        if (step != SetupStep.WELCOME) return
        store(water = null, equipment = null) { it.copy(setupPending = false) }
    }

    fun finish() {
        if (step != SetupStep.SUMMARY || nameError != null || breweryError != null) return
        val profile = if (equipment.isBlank) null else equipment.toProfile(now()) ?: return
        val displayName = (ProfileNameValidator.validate(name) as? ProfileNameResult.Valid)?.name
        val brewery = breweryName.trim()
        val avatar = picture.avatar
        val chosenUnits = units
        store(water, profile) {
            it.copy(
                displayName = displayName ?: it.displayName,
                breweryName = brewery,
                avatar = avatar,
                units = chosenUnits,
                setupPending = false,
            )
        }
    }

    private fun store(water: WaterProfile?, equipment: EquipmentProfile?, change: (UserProfile) -> UserProfile) {
        if (isSaving) return
        isSaving = true
        failure = null
        viewModelScope.launch {
            if (!storeBrewingData(water, equipment)) {
                // The error is shown by the setup: the brewing screens must not repeat it later.
                brewing.dismissError()
                failure = SetupFailure.BREWING_DATA
            } else if (!profiles.update(change).await()) {
                profiles.dismissSaveError()
                failure = SetupFailure.PROFILE
            }
            isSaving = false
        }
    }

    /** Makes the storage hold exactly what is asked among what this setup writes. */
    private suspend fun storeBrewingData(water: WaterProfile?, equipment: EquipmentProfile?): Boolean {
        val obsoleteWaterId = storedWaterId?.takeIf { it != water?.id }
        val isEquipmentObsolete = isEquipmentStored && equipment == null
        if (water == null && equipment == null && obsoleteWaterId == null && !isEquipmentObsolete) return true

        // Reads the data again if its loading had failed; writing is refused until it is read.
        brewing.load()
        if (obsoleteWaterId != null) {
            if (!brewing.deleteWaterProfile(obsoleteWaterId).await()) return false
            storedWaterId = null
        }
        if (isEquipmentObsolete) {
            if (!brewing.deleteEquipment(equipmentId).await()) return false
            isEquipmentStored = false
        }
        if (water != null) {
            if (!brewing.saveWaterProfile(water).await()) return false
            storedWaterId = water.id
        }
        if (equipment != null) {
            if (!brewing.saveEquipment(equipment).await()) return false
            isEquipmentStored = true
        }
        return true
    }
}
