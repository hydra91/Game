package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

class CyberBgmPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private val sampleRate = 22050

    private var track: AudioTrack? = null
    private var cachedPcm: ShortArray? = null

    @Volatile
    private var wantPlay: Boolean = true

    @Volatile
    private var inForeground: Boolean = true

    fun updateState(bgmEnabled: Boolean, isForeground: Boolean) {
        wantPlay = bgmEnabled
        inForeground = isForeground
        scope.launch {
            mutex.withLock {
                if (wantPlay && inForeground) {
                    startInternal()
                } else {
                    pauseInternal()
                }
            }
        }
    }

    fun release() {
        scope.launch {
            mutex.withLock {
                runCatching { track?.stop() }
                runCatching { track?.release() }
                track = null
            }
        }
    }

    private fun startInternal() {
        runCatching {
            val pcm = cachedPcm ?: synthesizeEnergeticLoop().also { cachedPcm = it }
            val existing = track
            if (existing != null) {
                if (existing.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    existing.play()
                }
                return
            }

            val newTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
                .setBufferSizeInBytes(pcm.size * 2)
                .build()

            newTrack.write(pcm, 0, pcm.size)
            newTrack.setLoopPoints(0, pcm.size, -1)
            newTrack.play()
            track = newTrack
        }
    }

    private fun pauseInternal() {
        runCatching {
            val current = track ?: return
            if (current.playState == AudioTrack.PLAYSTATE_PLAYING) {
                current.pause()
            }
        }
    }

    private fun synthesizeEnergeticLoop(): ShortArray {
        // 125 BPM: 1 beat = 0.48s, 1 sixteenth step = 0.12s, 8 bars = 128 sixteenth steps
        val stepSamples = (sampleRate * 0.12).toInt()
        val totalSteps = 128
        val totalSamples = stepSamples * totalSteps
        val mix = DoubleArray(totalSamples)

        // 8-bar progression: Am (2 bars), F (2 bars), C (2 bars), G -> Em (2 bars)
        val bassNotes = doubleArrayOf(
            55.00, 55.00,   // Bars 1-2: A1
            43.65, 43.65,   // Bars 3-4: F1
            65.41, 65.41,   // Bars 5-6: C2
            49.00, 41.20    // Bars 7-8: G1, E1
        )
        val arpChords = arrayOf(
            doubleArrayOf(440.00, 523.25, 659.25, 880.00), // Am
            doubleArrayOf(440.00, 523.25, 659.25, 880.00),
            doubleArrayOf(349.23, 440.00, 523.25, 698.46), // F
            doubleArrayOf(349.23, 440.00, 523.25, 698.46),
            doubleArrayOf(261.63, 329.63, 392.00, 523.25), // C
            doubleArrayOf(261.63, 329.63, 392.00, 523.25),
            doubleArrayOf(392.00, 493.88, 587.33, 783.99), // G
            doubleArrayOf(329.63, 392.00, 493.88, 659.25)  // Em
        )
        val arpPattern = intArrayOf(0, 1, 2, 3, 2, 1, 3, 2, 0, 2, 3, 1, 2, 3, 2, 1)

        var lfsr = 0x5A3C

        for (step in 0 until totalSteps) {
            val bar = step / 16
            val stepInBar = step % 16
            val startIdx = step * stepSamples

            // 1. Punchy Four-on-the-Floor Electronic Kick
            if (stepInBar % 4 == 0) {
                val kickLen = (sampleRate * 0.14).toInt()
                var kPhase = 0.0
                for (i in 0 until kickLen) {
                    val t = i / sampleRate.toDouble()
                    val freq = 44.0 + 108.0 * exp(-t * 36.0)
                    kPhase += 2.0 * PI * freq / sampleRate
                    val env = exp(-t * 17.0)
                    val idx = (startIdx + i) % totalSamples
                    mix[idx] += sin(kPhase) * env * 0.38
                }
            }

            // 2. Snappy Cyber Snare on Beats 2 & 4
            if (stepInBar == 4 || stepInBar == 12) {
                val snareLen = (sampleRate * 0.11).toInt()
                var sPhase = 0.0
                for (i in 0 until snareLen) {
                    val t = i / sampleRate.toDouble()
                    sPhase += 2.0 * PI * 185.0 / sampleRate
                    lfsr = (lfsr ushr 1) xor (if ((lfsr and 1) != 0) 0xB400 else 0)
                    val noise = ((lfsr and 0xFF) / 127.5) - 1.0
                    val env = exp(-t * 24.0)
                    val idx = (startIdx + i) % totalSamples
                    mix[idx] += (sin(sPhase) * 0.45 + noise * 0.55) * env * 0.22
                }
            }

            // 3. Crisp Off-beat Hi-Hat
            if (stepInBar % 2 == 1 || stepInBar % 4 == 2) {
                val hatLen = (sampleRate * 0.045).toInt()
                val hatAmp = if (stepInBar % 4 == 2) 0.13 else 0.06
                for (i in 0 until hatLen) {
                    val t = i / sampleRate.toDouble()
                    lfsr = (lfsr ushr 1) xor (if ((lfsr and 1) != 0) 0xB400 else 0)
                    val noise = ((lfsr and 0xFF) / 127.5) - 1.0
                    val env = exp(-t * 62.0)
                    val idx = (startIdx + i) % totalSamples
                    mix[idx] += noise * env * hatAmp
                }
            }

            // 4. Driving Synth Bassline (offbeat & rolling 16ths with octave jump)
            if (stepInBar % 2 == 1 || stepInBar % 4 == 2) {
                val baseHz = bassNotes[bar] * if (stepInBar % 4 == 3) 2.0 else 1.0
                val bassLen = (stepSamples * 1.15).toInt()
                var bPhase = 0.0
                for (i in 0 until bassLen) {
                    val t = i / sampleRate.toDouble()
                    bPhase += 2.0 * PI * baseHz / sampleRate
                    val env = (1.0 - exp(-t * 95.0)) * exp(-t * 11.0)
                    val wave = sin(bPhase) * 0.65 + sin(bPhase * 2.0) * 0.25 + sin(bPhase * 3.0) * 0.10
                    val idx = (startIdx + i) % totalSamples
                    mix[idx] += wave * env * 0.24
                }
            }

            // 5. Energetic Neon Arpeggio Lead + Subtle Echo
            val chord = arpChords[bar]
            val noteHz = chord[arpPattern[stepInBar]]
            val leadLen = (stepSamples * 1.35).toInt()
            var lPhase = 0.0
            for (i in 0 until leadLen) {
                val t = i / sampleRate.toDouble()
                lPhase += 2.0 * PI * noteHz / sampleRate
                val env = (1.0 - exp(-t * 110.0)) * exp(-t * 10.5)
                val wave = sin(lPhase) * 0.72 + sin(lPhase * 2.0) * 0.20 + sin(lPhase * 3.0) * 0.08
                val sampleVal = wave * env * 0.13
                val idx = (startIdx + i) % totalSamples
                mix[idx] += sampleVal
                // Wrap-around 3-step echo for rich spatial depth
                val echoIdx = (startIdx + i + stepSamples * 3) % totalSamples
                mix[echoIdx] += sampleVal * 0.35
            }
        }

        // Soft limit & convert to 16-bit PCM kept at comfortable BGM level so SFX pop cleanly
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val shaped = tanh(mix[i] * 1.15) * 0.56
            out[i] = (shaped * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
