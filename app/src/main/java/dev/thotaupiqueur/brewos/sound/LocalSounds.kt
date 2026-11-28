package dev.thotaupiqueur.brewos.sound

import androidx.compose.runtime.staticCompositionLocalOf

/** The sound player of the application; silent unless the application provides one. */
val LocalSounds = staticCompositionLocalOf<SoundPlayer> { SoundPlayer.None }
