package dev.thotaupiqueur.brewos

import android.app.Application
import android.content.Context
import android.util.Log
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.profile.ProfileStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency assembly: the only place that chooses the concrete implementations. */
class AppContainer(context: Context) {
    private val storage = BrewOsStorage(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val profileStore = ProfileStore(storage.userProfiles, scope) { error ->
        Log.e("BrewOS", "Profile storage failed", error)
    }
}

class BrewOsApplication : Application() {
    val container by lazy { AppContainer(this) }
}
