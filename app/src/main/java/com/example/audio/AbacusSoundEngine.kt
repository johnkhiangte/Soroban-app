package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural wood-bead sound synthesizer using PCM AudioTrack.
 * Produces authentic crisp Soroban clicks without external media files or permissions.
 */
class AbacusSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22_050

    @Volatile
    var isEnabled: Boolean = true

    private val snapSamples: ShortArray by lazy { generateWoodClick(baseFreq = 1120.0, decay = 0.011, gain = 0.55) }
    private val slideSamples: ShortArray by lazy { generateWoodClick(baseFreq = 760.0, decay = 0.014, gain = 0.34) }
    private val sweepSamples: ShortArray by lazy { generateSweep() }
    private val chimeSamples: ShortArray by lazy { generateSuccessChime() }

    fun playBeadSnap(isActivating: Boolean) {
        if (!isEnabled) return
        val pcm = if (isActivating) snapSamples else slideSamples
        scope.launch { playPcm(pcm) }
    }

    fun playSweep() {
        if (!isEnabled) return
        scope.launch { playPcm(sweepSamples) }
    }

    fun playChallengeSuccess() {
        if (!isEnabled) return
        scope.launch { playPcm(chimeSamples) }
    }

    fun playButtonTick() {
        if (!isEnabled) return
        scope.launch {
            playPcm(slideSamples)
            delay(10)
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun generateWoodClick(baseFreq: Double, decay: Double, gain: Double): ShortArray {
        val durationSec = 0.055
        val count = (sampleRate * durationSec).toInt()
        val data = ShortArray(count)
        val rng = Random(baseFreq.toInt())
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Layered hollow wood body resonances + brief woody transient noise
            val env = exp(-t / decay)
            val body1 = sin(2.0 * PI * baseFreq * t)
            val body2 = 0.45 * sin(2.0 * PI * (baseFreq * 2.13) * t)
            val body3 = 0.25 * sin(2.0 * PI * (baseFreq * 0.58) * t)
            val transient = exp(-t / 0.0022) * (rng.nextDouble() * 2.0 - 1.0) * 0.35
            val sample = (body1 * 0.55 + body2 + body3 + transient) * env * gain
            data[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return data
    }

    private fun generateSweep(): ShortArray {
        val clickLen = (sampleRate * 0.042).toInt()
        val gap = (sampleRate * 0.028).toInt()
        val hits = 5
        val total = hits * (clickLen + gap)
        val out = ShortArray(total)
        val freqs = listOf(880.0, 960.0, 1050.0, 1140.0, 1260.0)
        for (h in 0 until hits) {
            val start = h * (clickLen + gap)
            val click = generateWoodClick(baseFreq = freqs[h], decay = 0.009, gain = 0.30)
            for (i in 0 until minOf(clickLen, click.size)) {
                out[start + i] = click[i]
            }
        }
        return out
    }

    private fun generateSuccessChime(): ShortArray {
        val noteDur = 0.14
        val noteCount = 3
        val freqs = listOf(523.25, 659.25, 783.99) // C5 - E5 - G5 marimba triad
        val overlap = (sampleRate * 0.09).toInt()
        val noteLen = (sampleRate * 0.36).toInt()
        val total = overlap * (noteCount - 1) + noteLen
        val buffer = DoubleArray(total)

        freqs.forEachIndexed { idx, freq ->
            val offset = idx * overlap
            for (i in 0 until noteLen) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.004).coerceAtMost(1.0)
                val env = attack * exp(-t / noteDur)
                val fundamental = sin(2.0 * PI * freq * t)
                val overtone = 0.22 * sin(2.0 * PI * (freq * 3.0) * t) * exp(-t / 0.045)
                buffer[offset + i] += (fundamental + overtone) * env * 0.32
            }
        }

        return ShortArray(total) { i ->
            (buffer[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun playPcm(samples: ShortArray) {
        try {
            val byteSize = samples.size * 2
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(byteSize)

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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuffer, byteSize))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.setNotificationMarkerPosition(samples.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    try {
                        t?.stop()
                        t?.release()
                    } catch (_: IllegalStateException) {
                    }
                }

                override fun onPeriodicNotification(t: AudioTrack?) = Unit
            })
            track.play()
        } catch (_: Throwable) {
            // Silently ignore if audio output is unavailable in headless/test environment
        }
    }
}
