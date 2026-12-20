package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, zero-dependency offline PCM synthesizer for tactile puzzle sound effects.
 * Plays crisp marimba/pop notes, shimmering line-clear chords, new-best fanfare, and UI clicks.
 */
class SoundEffectsManager {

    private val sampleRate = 22050
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    var soundEnabled: Boolean = true

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun playPickup() {
        if (!soundEnabled) return
        playAsync {
            // Soft ascending glass pop
            synthesizeSweep(startHz = 360.0, endHz = 560.0, durationMs = 55, volume = 0.24)
        }
    }

    fun playPlace() {
        if (!soundEnabled) return
        playAsync {
            // Snappy warm marimba thud + subtle harmonic click
            val thud = synthesizeTone(freqHz = 220.0, durationMs = 85, decay = 26.0, volume = 0.36, harmonic = 0.22)
            val snap = synthesizeSweep(startHz = 520.0, endHz = 300.0, durationMs = 45, volume = 0.16)
            mix(thud, snap)
        }
    }

    fun playInvalidDrop() {
        if (!soundEnabled) return
        playAsync {
            synthesizeSweep(startHz = 210.0, endHz = 140.0, durationMs = 95, volume = 0.22)
        }
    }

    fun playLineClear(linesCleared: Int, combo: Int) {
        if (!soundEnabled) return
        playAsync {
            // Ascending pentatonic sparkle chord scaled by combo & multi-line count
            val semitoneBoost = (combo - 1).coerceIn(0, 6)
            val baseMultiplier = Math.pow(2.0, semitoneBoost / 12.0)
            val notes = when {
                linesCleared >= 4 -> listOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
                linesCleared == 3 -> listOf(523.25, 659.25, 783.99, 1046.50)
                linesCleared == 2 -> listOf(493.88, 659.25, 880.0)
                else -> listOf(440.0, 587.33, 783.99)
            }.map { it * baseMultiplier }

            val stepMs = 48
            val noteDurationMs = 260
            val totalSamples = ((notes.size * stepMs + noteDurationMs) * sampleRate) / 1000
            val output = DoubleArray(totalSamples)

            notes.forEachIndexed { idx, freq ->
                val startSample = (idx * stepMs * sampleRate) / 1000
                val wave = synthesizeTone(
                    freqHz = freq,
                    durationMs = noteDurationMs,
                    decay = 8.5,
                    volume = 0.24,
                    harmonic = 0.35
                )
                for (i in wave.indices) {
                    val pos = startSample + i
                    if (pos < output.size) {
                        output[pos] += wave[i]
                    }
                }
            }
            output
        }
    }

    fun playAllClear() {
        if (!soundEnabled) return
        playAsync {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98)
            val stepMs = 60
            val noteDurationMs = 420
            val totalSamples = ((notes.size * stepMs + noteDurationMs) * sampleRate) / 1000
            val output = DoubleArray(totalSamples)
            notes.forEachIndexed { idx, freq ->
                val startSample = (idx * stepMs * sampleRate) / 1000
                val wave = synthesizeTone(freq, noteDurationMs, decay = 5.5, volume = 0.22, harmonic = 0.4)
                for (i in wave.indices) {
                    val pos = startSample + i
                    if (pos < output.size) output[pos] += wave[i]
                }
            }
            output
        }
    }

    fun playNewBest() {
        if (!soundEnabled) return
        playAsync {
            val notes = listOf(587.33, 739.99, 880.0, 1174.66)
            val stepMs = 75
            val noteDurationMs = 340
            val totalSamples = ((notes.size * stepMs + noteDurationMs) * sampleRate) / 1000
            val output = DoubleArray(totalSamples)
            notes.forEachIndexed { idx, freq ->
                val startSample = (idx * stepMs * sampleRate) / 1000
                val wave = synthesizeTone(freq, noteDurationMs, decay = 6.5, volume = 0.24, harmonic = 0.3)
                for (i in wave.indices) {
                    val pos = startSample + i
                    if (pos < output.size) output[pos] += wave[i]
                }
            }
            output
        }
    }

    fun playTrayRefill() {
        if (!soundEnabled) return
        playAsync {
            val a = synthesizeTone(392.0, 75, decay = 20.0, volume = 0.16, harmonic = 0.2)
            val b = synthesizeTone(523.25, 95, decay = 18.0, volume = 0.18, harmonic = 0.2)
            val gap = (45 * sampleRate) / 1000
            val out = DoubleArray(maxOf(a.size, gap + b.size))
            for (i in a.indices) out[i] += a[i]
            for (i in b.indices) out[gap + i] += b[i]
            out
        }
    }

    fun playGameOver() {
        if (!soundEnabled) return
        playAsync {
            val notes = listOf(392.0, 349.23, 311.13, 261.63)
            val stepMs = 115
            val noteDurationMs = 300
            val totalSamples = ((notes.size * stepMs + noteDurationMs) * sampleRate) / 1000
            val output = DoubleArray(totalSamples)
            notes.forEachIndexed { idx, freq ->
                val startSample = (idx * stepMs * sampleRate) / 1000
                val wave = synthesizeTone(freq, noteDurationMs, decay = 6.0, volume = 0.24, harmonic = 0.18)
                for (i in wave.indices) {
                    val pos = startSample + i
                    if (pos < output.size) output[pos] += wave[i]
                }
            }
            output
        }
    }

    fun playClick() {
        if (!soundEnabled) return
        playAsync {
            synthesizeSweep(startHz = 620.0, endHz = 440.0, durationMs = 38, volume = 0.18)
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun playAsync(generator: () -> DoubleArray) {
        if (executor.isShutdown) return
        try {
            executor.execute {
                try {
                    val samples = generator()
                    val pcm = ShortArray(samples.size) { i ->
                        val clamped = samples[i].coerceIn(-0.98, 0.98)
                        (clamped * Short.MAX_VALUE).toInt().toShort()
                    }
                    val bufferBytes = pcm.size * 2
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(audioAttributes)
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(bufferBytes.coerceAtLeast(1024))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()

                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val sleepMs = (samples.size * 1000L / sampleRate) + 35L
                    Thread.sleep(sleepMs)
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                    // Fail silently if audio hardware is unavailable (e.g., unit tests / muted VM)
                }
            }
        } catch (_: Throwable) {
            // Ignore rejected executions during shutdown
        }
    }

    private fun synthesizeTone(
        freqHz: Double,
        durationMs: Int,
        decay: Double,
        volume: Double,
        harmonic: Double = 0.25
    ): DoubleArray {
        val count = (sampleRate * durationMs) / 1000
        return DoubleArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
            val env = attack * exp(-decay * t)
            val fundamental = sin(2.0 * PI * freqHz * t)
            val overtone = sin(2.0 * PI * freqHz * 2.0 * t) * harmonic
            (fundamental + overtone) * env * volume
        }
    }

    private fun synthesizeSweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        volume: Double
    ): DoubleArray {
        val count = (sampleRate * durationMs) / 1000
        var phase = 0.0
        return DoubleArray(count) { i ->
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val freq = startHz + (endHz - startHz) * progress
            phase += 2.0 * PI * freq / sampleRate
            val attack = (i / (sampleRate * 0.003)).coerceAtMost(1.0)
            val fadeOut = 1.0 - progress
            sin(phase) * attack * fadeOut * fadeOut * volume
        }
    }

    private fun mix(a: DoubleArray, b: DoubleArray): DoubleArray {
        val out = DoubleArray(maxOf(a.size, b.size))
        for (i in a.indices) out[i] += a[i]
        for (i in b.indices) out[i] += b[i]
        return out
    }
}
