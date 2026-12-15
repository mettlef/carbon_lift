package com.carbonlift.app.ui.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.carbonlift.app.R
import com.carbonlift.app.data.model.SoundVolume
import com.carbonlift.app.data.model.TimerSound
import com.carbonlift.app.data.model.UserPreferences
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

internal object SoundSynthesizer {
    const val SAMPLE_RATE = 44_100

    private data class TonePartial(
        val startSec: Double,
        val durationSec: Double,
        val freqHz: Double,
        val harmonics: List<Pair<Double, Double>>,
        val amplitude: Double = 1.0,
        val attackSec: Double = 0.006,
        val decayRate: Double = 5.0
    )

    fun synthesizeSetChecked(volumePercent: Int): ShortArray {
        val gain = volumeToScale(volumePercent)
        if (gain <= 0.0) return ShortArray(0)
        // Warm, subtle two-note wooden tap (G5 -> D6)
        val partials = listOf(
            TonePartial(
                startSec = 0.0,
                durationSec = 0.065,
                freqHz = 783.99,
                harmonics = listOf(1.0 to 1.0, 2.0 to 0.16, 3.0 to 0.04),
                amplitude = 0.9,
                attackSec = 0.004,
                decayRate = 7.5
            ),
            TonePartial(
                startSec = 0.036,
                durationSec = 0.070,
                freqHz = 1174.66,
                harmonics = listOf(1.0 to 1.0, 2.0 to 0.12),
                amplitude = 0.55,
                attackSec = 0.004,
                decayRate = 7.5
            )
        )
        return renderPartials(totalDurationSec = 0.12, partials = partials, scale = gain)
    }

    fun synthesizeLivePr(volumePercent: Int): ShortArray {
        val gain = volumeToScale(volumePercent)
        if (gain <= 0.0) return ShortArray(0)
        // Bright ascending C-major shimmer arpeggio (C5 -> E5 -> G5 -> C6)
        val chimeHarmonics = listOf(1.0 to 1.0, 2.0 to 0.24, 3.0 to 0.07)
        val partials = listOf(
            TonePartial(0.000, 0.20, 523.25, chimeHarmonics, amplitude = 0.72, attackSec = 0.006, decayRate = 5.5),
            TonePartial(0.070, 0.22, 659.25, chimeHarmonics, amplitude = 0.78, attackSec = 0.006, decayRate = 5.5),
            TonePartial(0.140, 0.24, 783.99, chimeHarmonics, amplitude = 0.86, attackSec = 0.006, decayRate = 5.0),
            TonePartial(0.215, 0.34, 1046.50, chimeHarmonics, amplitude = 1.00, attackSec = 0.007, decayRate = 4.2)
        )
        return renderPartials(totalDurationSec = 0.56, partials = partials, scale = gain)
    }

    fun synthesizeTimer(sound: TimerSound, volumePercent: Int): ShortArray {
        val gain = volumeToScale(volumePercent)
        if (gain <= 0.0) return ShortArray(0)
        return when (sound) {
            TimerSound.DEFAULT -> {
                // Clean dual chime (A5 -> E6)
                val harmonics = listOf(1.0 to 1.0, 2.0 to 0.20, 3.0 to 0.05)
                renderPartials(
                    totalDurationSec = 0.58,
                    partials = listOf(
                        TonePartial(0.00, 0.26, 880.00, harmonics, amplitude = 0.85, attackSec = 0.007, decayRate = 5.0),
                        TonePartial(0.14, 0.44, 1318.51, harmonics, amplitude = 1.00, attackSec = 0.007, decayRate = 4.6)
                    ),
                    scale = gain
                )
            }
            TimerSound.BEEP -> {
                // Soft triple smartwatch pulse (no harsh square edges)
                val harmonics = listOf(1.0 to 1.0, 2.0 to 0.08)
                renderPartials(
                    totalDurationSec = 0.44,
                    partials = listOf(
                        TonePartial(0.00, 0.085, 880.0, harmonics, amplitude = 0.9, attackSec = 0.008, decayRate = 2.0),
                        TonePartial(0.13, 0.085, 880.0, harmonics, amplitude = 0.9, attackSec = 0.008, decayRate = 2.0),
                        TonePartial(0.26, 0.130, 880.0, harmonics, amplitude = 1.0, attackSec = 0.008, decayRate = 2.4)
                    ),
                    scale = gain
                )
            }
            TimerSound.BELL -> {
                // Resonant gym / boxing bell partials
                val bellHarmonics = listOf(1.0 to 1.0, 2.0 to 0.42, 2.76 to 0.26, 4.07 to 0.12)
                renderPartials(
                    totalDurationSec = 0.85,
                    partials = listOf(
                        TonePartial(0.00, 0.72, 659.25, bellHarmonics, amplitude = 1.00, attackSec = 0.004, decayRate = 4.2),
                        TonePartial(0.20, 0.65, 659.25, bellHarmonics, amplitude = 0.65, attackSec = 0.004, decayRate = 4.4)
                    ),
                    scale = gain
                )
            }
            TimerSound.CHIME -> {
                // Airy major-ninth bell chord (E5 -> G#5 -> B5 -> E6)
                val harmonics = listOf(1.0 to 1.0, 2.0 to 0.18, 3.0 to 0.04)
                renderPartials(
                    totalDurationSec = 0.76,
                    partials = listOf(
                        TonePartial(0.00, 0.56, 659.25, harmonics, amplitude = 0.75, attackSec = 0.008, decayRate = 4.0),
                        TonePartial(0.08, 0.52, 830.61, harmonics, amplitude = 0.75, attackSec = 0.008, decayRate = 4.2),
                        TonePartial(0.16, 0.50, 987.77, harmonics, amplitude = 0.82, attackSec = 0.008, decayRate = 4.4),
                        TonePartial(0.24, 0.52, 1318.51, harmonics, amplitude = 0.95, attackSec = 0.008, decayRate = 4.5)
                    ),
                    scale = gain
                )
            }
        }
    }

    private fun volumeToScale(volumePercent: Int): Double {
        val clamped = volumePercent.coerceIn(0, 100)
        if (clamped == 0) return 0.0
        // Slight perceptual curve so Low is gentle without disappearing and High is clear
        return 0.15 + 0.70 * (clamped / 100.0)
    }

    private fun renderPartials(
        totalDurationSec: Double,
        partials: List<TonePartial>,
        scale: Double
    ): ShortArray {
        val totalSamples = (totalDurationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        val fadeOutSec = 0.012

        for (p in partials) {
            val startIdx = (p.startSec * SAMPLE_RATE).roundToInt().coerceIn(0, totalSamples)
            val lenSamples = (p.durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
            val endIdx = (startIdx + lenSamples).coerceAtMost(totalSamples)
            val twoPiFreq = 2.0 * PI * p.freqHz
            val harmonicSum = p.harmonics.sumOf { abs(it.second) }.coerceAtLeast(1.0)

            for (idx in startIdx until endIdx) {
                val t = (idx - startIdx).toDouble() / SAMPLE_RATE
                val attackEnv = if (t < p.attackSec) t / p.attackSec else 1.0
                val decayEnv = exp(-p.decayRate * (t / p.durationSec))
                val releaseEnv = if (p.durationSec - t < fadeOutSec) {
                    val rem = ((p.durationSec - t) / fadeOutSec).coerceIn(0.0, 1.0)
                    0.5 * (1.0 - cos(PI * rem))
                } else {
                    1.0
                }
                var wave = 0.0
                for ((mult, relAmp) in p.harmonics) {
                    wave += relAmp * sin(twoPiFreq * mult * t)
                }
                mix[idx] += (wave / harmonicSum) * p.amplitude * attackEnv * decayEnv * releaseEnv
            }
        }

        val maxAbs = mix.maxOfOrNull { abs(it) }?.coerceAtLeast(1.0) ?: 1.0
        val normScale = (scale * Short.MAX_VALUE) / maxAbs
        return ShortArray(totalSamples) { i ->
            (mix[i] * normScale).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}

object SoundFeedbackHelper {
    private const val CHANNEL_ID = "rest_timer_channel"
    private val audioExecutor = Executors.newSingleThreadScheduledExecutor()
    private val lock = Any()
    private var activeTrack: AudioTrack? = null
    private var releaseFuture: ScheduledFuture<*>? = null

    fun playSetChecked(prefs: UserPreferences) {
        if (prefs.checkSetVolume == SoundVolume.OFF) return
        playSamplesAsync { SoundSynthesizer.synthesizeSetChecked(prefs.checkSetVolume.gain) }
    }

    fun playLivePr(prefs: UserPreferences) {
        if (!prefs.livePrNotificationEnabled || prefs.livePrVolume == SoundVolume.OFF) return
        playSamplesAsync { SoundSynthesizer.synthesizeLivePr(prefs.livePrVolume.gain) }
    }

    fun playTimerFinished(context: Context, prefs: UserPreferences) {
        if (prefs.timerVolume != SoundVolume.OFF) {
            playSamplesAsync { SoundSynthesizer.synthesizeTimer(prefs.timerSound, prefs.timerVolume.gain) }
        }
        vibrate(context)
        if (prefs.restTimerNotificationEnabled) {
            postTimerNotification(context)
        }
    }

    fun previewTimerSound(sound: TimerSound, volume: SoundVolume) {
        val effectiveVolume = if (volume == SoundVolume.OFF) SoundVolume.MEDIUM else volume
        playSamplesAsync { SoundSynthesizer.synthesizeTimer(sound, effectiveVolume.gain) }
    }

    fun previewSetChecked(volume: SoundVolume) {
        if (volume == SoundVolume.OFF) return
        playSamplesAsync { SoundSynthesizer.synthesizeSetChecked(volume.gain) }
    }

    fun previewLivePr(volume: SoundVolume) {
        if (volume == SoundVolume.OFF) return
        playSamplesAsync { SoundSynthesizer.synthesizeLivePr(volume.gain) }
    }

    private fun playSamplesAsync(producer: () -> ShortArray) {
        audioExecutor.execute {
            runCatching {
                val samples = producer()
                if (samples.isEmpty()) return@runCatching
                val minBuf = AudioTrack.getMinBufferSize(
                    SoundSynthesizer.SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val byteCount = maxOf(samples.size * 2, minBuf.coerceAtLeast(samples.size * 2))
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SoundSynthesizer.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteCount)
                    .build()

                track.write(samples, 0, samples.size)

                synchronized(lock) {
                    releaseFuture?.cancel(false)
                    activeTrack?.let { prev ->
                        runCatching { prev.stop() }
                        runCatching { prev.release() }
                    }
                    activeTrack = track
                }

                track.play()
                val durationMs = ((samples.size.toDouble() / SoundSynthesizer.SAMPLE_RATE) * 1000.0).roundToInt() + 250L
                val future = audioExecutor.schedule({
                    synchronized(lock) {
                        if (activeTrack === track) {
                            activeTrack = null
                        }
                    }
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }, durationMs, TimeUnit.MILLISECONDS)

                synchronized(lock) {
                    if (activeTrack === track) {
                        releaseFuture = future
                    }
                }
            }
        }
    }

    private fun vibrate(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun postTimerNotification(context: Context) {
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.rest_timer),
                    NotificationManager.IMPORTANCE_HIGH
                )
                nm.createNotificationChannel(channel)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(context.getString(R.string.rest_timer_finished))
                .setContentText(context.getString(R.string.time_for_your_next_set))
                .setAutoCancel(true)
                .build()
            nm.notify(1001, notification)
        }
    }
}
