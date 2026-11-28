package dev.thotaupiqueur.brewos.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SoundEffectsTest {
    private val allowed = DeviceSoundState(ringerNormal = true, doNotDisturb = false, animationsEnabled = true)

    @Test
    fun aSoundPlaysOnlyWhenTheBrewerAndTheDeviceAllowIt() {
        assertTrue(SoundPolicy.shouldPlay(userEnabled = true, allowed))
        assertFalse(SoundPolicy.shouldPlay(userEnabled = false, allowed))
        assertFalse("Silent or vibrate", SoundPolicy.shouldPlay(true, allowed.copy(ringerNormal = false)))
        assertFalse("Do not disturb", SoundPolicy.shouldPlay(true, allowed.copy(doNotDisturb = true)))
        assertFalse("Reduced motion", SoundPolicy.shouldPlay(true, allowed.copy(animationsEnabled = false)))
    }

    @Test
    fun everyEffectIsShortAndQuiet() {
        SoundEffect.entries.forEach { effect ->
            val samples = ToneSynth.render(effect)
            val seconds = samples.size.toDouble() / ToneSynth.SAMPLE_RATE
            assertTrue("$effect lasts $seconds s", seconds in 0.1..1.2)
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue("$effect peaks at $peak", peak in 1..(Short.MAX_VALUE * ToneSynth.MAX_LEVEL).toInt() + 1)
        }
    }

    @Test
    fun anEffectStartsAndEndsInSilenceSoThatItDoesNotClick() {
        SoundEffect.entries.forEach { effect ->
            val samples = ToneSynth.render(effect)
            assertTrue(effect.name, abs(samples.first().toInt()) < 200)
            assertTrue(effect.name, abs(samples.last().toInt()) < 200)
        }
    }

    @Test
    fun theEffectsSoundDifferent() {
        assertEquals(SoundEffect.entries.size, SoundEffect.entries.map { it.notes }.toSet().size)
    }

    @Test
    fun renderingIsRepeatable() {
        assertTrue(ToneSynth.render(SoundEffect.LEVEL_UP).contentEquals(ToneSynth.render(SoundEffect.LEVEL_UP)))
    }
}
