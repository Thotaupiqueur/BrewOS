package dev.thotaupiqueur.brewos.sound

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.edit
import dev.thotaupiqueur.brewos.ui.components.animationsEnabled
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One note of an effect: frequency, start and length. */
data class Note(val frequencyHz: Double, val startMs: Int, val durationMs: Int)

/** The few sounds of BrewOS: short, soft chimes synthesized on the device, no audio file. */
enum class SoundEffect(val notes: List<Note>) {
    /** A badge was obtained, so the level went up: a rising arpeggio (C, E, G, C). */
    LEVEL_UP(listOf(Note(523.25, 0, 260), Note(659.25, 110, 260), Note(783.99, 220, 260), Note(1046.5, 330, 420))),

    /** A brew step was confirmed: two notes, a fifth apart (G then C). */
    STEP_DONE(listOf(Note(783.99, 0, 180), Note(1046.5, 120, 300))),

    /** A step timer reached zero: a bell struck twice (A). */
    TIMER_DONE(listOf(Note(880.0, 0, 380), Note(880.0, 420, 480))),
}

/** What the screens use: playing an effect, and the brewer's choice. */
interface SoundPlayer {
    val enabled: StateFlow<Boolean>
    fun setEnabled(value: Boolean)
    fun play(effect: SoundEffect)

    /** For tests and previews: never makes a sound. */
    object None : SoundPlayer {
        override val enabled: StateFlow<Boolean> = MutableStateFlow(false)
        override fun setEnabled(value: Boolean) = Unit
        override fun play(effect: SoundEffect) = Unit
    }
}

/** What the device allows right now. */
data class DeviceSoundState(val ringerNormal: Boolean, val doNotDisturb: Boolean, val animationsEnabled: Boolean)

object SoundPolicy {
    /**
     * A sound plays only when the brewer enabled sounds, the phone rings normally, Do not disturb is
     * off, and animations are not removed: someone who asked for less motion is spared sounds too.
     */
    fun shouldPlay(userEnabled: Boolean, device: DeviceSoundState): Boolean =
        userEnabled && device.ringerNormal && !device.doNotDisturb && device.animationsEnabled
}

/** Renders an effect as 16-bit mono samples: sines with a soft harmonic, short attack and decay. */
object ToneSynth {
    const val SAMPLE_RATE = 22_050

    /** Peak level, as a share of full scale: these are discreet sounds. */
    const val MAX_LEVEL = 0.3

    private const val ATTACK_MS = 6.0
    private const val FADE_MS = 25.0

    fun render(effect: SoundEffect): ShortArray {
        val lengthMs = effect.notes.maxOf { it.startMs + it.durationMs }
        val count = SAMPLE_RATE * lengthMs / 1000
        val mix = DoubleArray(count)
        for (note in effect.notes) {
            val start = SAMPLE_RATE * note.startMs / 1000
            val length = SAMPLE_RATE * note.durationMs / 1000
            for (i in 0 until length) {
                val index = start + i
                if (index >= count) break
                val t = i.toDouble() / SAMPLE_RATE
                val ms = t * 1000
                val attack = min(1.0, ms / ATTACK_MS)
                val release = min(1.0, (note.durationMs - ms) / FADE_MS).coerceAtLeast(0.0)
                val decay = exp(-3.0 * ms / note.durationMs)
                val wave = sin(2 * PI * note.frequencyHz * t) + 0.25 * sin(4 * PI * note.frequencyHz * t)
                mix[index] += wave * attack * release * decay
            }
        }
        val peak = mix.maxOf { kotlin.math.abs(it) }.takeIf { it > 0 } ?: 1.0
        val scale = Short.MAX_VALUE * MAX_LEVEL / peak
        return ShortArray(count) { (mix[it] * scale).toInt().toShort() }
    }
}

/**
 * Plays the effects when allowed. The choice of the brewer is a setting of this device, kept with
 * the other Android preferences of the app; it is not part of BrewOS backups.
 */
class SoundEffects(context: Context) : SoundPlayer {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val mutableEnabled = MutableStateFlow(preferences.getBoolean(KEY_ENABLED, true))
    override val enabled: StateFlow<Boolean> = mutableEnabled.asStateFlow()
    private val handler = Handler(Looper.getMainLooper())
    private val rendered = mutableMapOf<SoundEffect, ShortArray>()

    override fun setEnabled(value: Boolean) {
        preferences.edit { putBoolean(KEY_ENABLED, value) }
        mutableEnabled.value = value
    }

    override fun play(effect: SoundEffect) {
        if (!SoundPolicy.shouldPlay(enabled.value, deviceState())) return
        val samples = rendered.getOrPut(effect) { ToneSynth.render(effect) }
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(ToneSynth.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            val millis = samples.size * 1000L / ToneSynth.SAMPLE_RATE
            handler.postDelayed({ track.release() }, millis + 200)
        }
    }

    private fun deviceState(): DeviceSoundState {
        val audio = appContext.getSystemService(AudioManager::class.java)
        val notifications = appContext.getSystemService(NotificationManager::class.java)
        val scale = Settings.Global.getFloat(appContext.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val filter = notifications?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        return DeviceSoundState(
            ringerNormal = audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL,
            // Unknown when the service cannot tell: only a known filter other than "all" silences.
            doNotDisturb = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            animationsEnabled = animationsEnabled(scale),
        )
    }

    private companion object {
        const val PREFERENCES = "brewos_device"
        const val KEY_ENABLED = "sounds_enabled"
    }
}
