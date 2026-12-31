package com.carbonlift.app

import com.carbonlift.app.data.model.SoundVolume
import com.carbonlift.app.data.model.TimerSound
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.ui.util.SoundSynthesizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SoundSynthesizerTest {

    @Test
    fun muteOverridesEveryVolumeWithoutReplacingSavedLevels() {
        val muted = UserPreferences(
            soundsMuted = true, timerVolume = SoundVolume.LOW, checkSetVolume = SoundVolume.OFF
        )
        val unmuted = muted.copy(soundsMuted = false)
        for (volume in SoundVolume.entries) {
            assertEquals(SoundVolume.OFF, muted.playbackVolume(volume))
            assertEquals(volume, unmuted.playbackVolume(volume))
        }
        assertEquals(SoundVolume.LOW, unmuted.timerVolume)
        assertEquals(SoundVolume.OFF, unmuted.checkSetVolume)
        assertEquals(SoundVolume.HIGH, unmuted.livePrVolume)
    }

    @Test
    fun zeroVolumeProducesSilentEmptyBuffers() {
        assertEquals(0, SoundSynthesizer.synthesizeSetChecked(0).size)
        assertEquals(0, SoundSynthesizer.synthesizeLivePr(0).size)
        TimerSound.entries.forEach { sound ->
            assertEquals(0, SoundSynthesizer.synthesizeTimer(sound, 0).size)
        }
    }

    @Test
    fun allSynthesizedSoundsAreNonEmptyAndClickFreeAtEdges() {
        val clips = listOf(
            SoundSynthesizer.synthesizeSetChecked(70),
            SoundSynthesizer.synthesizeLivePr(70)
        ) + TimerSound.entries.map { SoundSynthesizer.synthesizeTimer(it, 70) }

        for (samples in clips) {
            assertTrue("Expected non-empty audio buffer", samples.size > SoundSynthesizer.SAMPLE_RATE / 20)
            // First and last samples fade smoothly near zero to prevent pop/click artifacts
            assertTrue("Expected smooth attack start", abs(samples.first().toInt()) < 50)
            assertTrue("Expected smooth tail fade", abs(samples.last().toInt()) < 50)
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible waveform peak", peak > 1000)
        }
    }

    @Test
    fun higherVolumeProducesHigherPeakAmplitude() {
        val low = SoundSynthesizer.synthesizeLivePr(35)
        val high = SoundSynthesizer.synthesizeLivePr(100)
        val lowPeak = low.maxOf { abs(it.toInt()) }
        val highPeak = high.maxOf { abs(it.toInt()) }
        assertTrue("High volume ($highPeak) should exceed low volume ($lowPeak)", highPeak > lowPeak)
    }
}
