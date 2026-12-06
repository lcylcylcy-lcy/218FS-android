package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class RetroSynthAudio(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }.getOrNull()

    fun click() {
        if (soundEnabled) playTone(660f, 45, 0.14f)
        haptic(14L)
    }

    fun hit() {
        if (soundEnabled) playTone(210f, 38, 0.10f, square = true)
    }

    fun hurt() {
        if (soundEnabled) playTone(135f, 110, 0.22f, square = true)
        haptic(45L)
    }

    fun levelUp() {
        if (soundEnabled) playArpeggio(listOf(523f, 659f, 784f, 1046f), 75)
        hapticPulse("level_up")
    }

    fun buy() {
        if (soundEnabled) playArpeggio(listOf(784f, 1175f), 65)
        hapticPulse("event_reward")
    }

    fun gachaReveal(isHighRarity: Boolean) {
        if (soundEnabled) {
            if (isHighRarity) playArpeggio(listOf(523f, 659f, 784f, 988f, 1318f), 90)
            else playArpeggio(listOf(440f, 554f, 659f), 70)
        }
        hapticPulse(if (isHighRarity) "gacha_ur" else "medium")
    }

    fun bossWarning() {
        if (soundEnabled) playArpeggio(listOf(220f, 196f, 220f, 196f), 110)
        hapticPulse("boss_warning")
    }

    fun victory() {
        if (soundEnabled) playArpeggio(listOf(523f, 659f, 784f, 1046f, 1318f), 100)
        hapticPulse("victory")
    }

    fun hapticPulse(style: String) {
        if (!hapticsEnabled) return
        when (style) {
            "gacha_ur" -> hapticWaveform(
                timings = longArrayOf(0, 22, 42, 34, 42, 78),
                amplitudes = intArrayOf(0, 140, 0, 200, 0, 255),
                fallbackMs = 95L
            )
            "gacha_ssr" -> hapticWaveform(
                timings = longArrayOf(0, 24, 48, 46),
                amplitudes = intArrayOf(0, 160, 0, 225),
                fallbackMs = 60L
            )
            "boss_warning" -> hapticWaveform(
                timings = longArrayOf(0, 58, 72, 58, 105, 85),
                amplitudes = intArrayOf(0, 210, 0, 235, 0, 255),
                fallbackMs = 110L
            )
            "level_up" -> hapticWaveform(
                timings = longArrayOf(0, 18, 42, 32),
                amplitudes = intArrayOf(0, 150, 0, 220),
                fallbackMs = 45L
            )
            "victory" -> hapticWaveform(
                timings = longArrayOf(0, 28, 45, 28, 45, 72),
                amplitudes = intArrayOf(0, 175, 0, 195, 0, 255),
                fallbackMs = 85L
            )
            "event_reward" -> hapticWaveform(
                timings = longArrayOf(0, 20, 38, 36),
                amplitudes = intArrayOf(0, 155, 0, 215),
                fallbackMs = 42L
            )
            "hurt" -> haptic(40L, amplitude = 210)
            "heavy" -> haptic(55L, amplitude = 240)
            "medium" -> haptic(26L, amplitude = 170)
            else -> haptic(11L, amplitude = 110)
        }
    }

    private fun haptic(durationMs: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
        if (!hapticsEnabled) return
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val safeAmp = if (amplitude == VibrationEffect.DEFAULT_AMPLITUDE || vib.hasAmplitudeControl()) {
                    amplitude
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                vib.vibrate(VibrationEffect.createOneShot(durationMs, safeAmp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private fun hapticWaveform(timings: LongArray, amplitudes: IntArray, fallbackMs: Long) {
        if (!hapticsEnabled) return
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vib.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(fallbackMs)
            }
        }
    }

    private fun playTone(freqHz: Float, durationMs: Int, gain: Float, square: Boolean = false) {
        scope.launch {
            playSamples(generateTone(freqHz, durationMs, gain, square))
        }
    }

    private fun playArpeggio(freqs: List<Float>, noteMs: Int) {
        scope.launch {
            val sampleRate = 22050
            val samplesPerNote = (sampleRate * noteMs) / 1000
            val out = ShortArray(samplesPerNote * freqs.size)
            freqs.forEachIndexed { idx, freq ->
                val note = generateTone(freq, noteMs, 0.18f, false)
                val offset = idx * samplesPerNote
                note.copyInto(out, offset, 0, minOf(note.size, samplesPerNote))
            }
            playSamples(out)
        }
    }

    private fun generateTone(freqHz: Float, durationMs: Int, gain: Float, square: Boolean): ShortArray {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-5.0 * i / count.coerceAtLeast(1)).toFloat()
            val wave = if (square) {
                if (sin(2.0 * PI * freqHz * t) >= 0.0) 1f else -1f
            } else {
                sin(2.0 * PI * freqHz * t).toFloat()
            }
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun playSamples(samples: ShortArray) {
        if (samples.isEmpty()) return
        runCatching {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samples.size * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(minBuf)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
            track.stop()
            track.release()
        }
    }
}
