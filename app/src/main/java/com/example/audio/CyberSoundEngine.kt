package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class CyberSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var isEnabled: Boolean = true

    private val diceClickPcm by lazy { synthesizeSweep(startHz = 920.0, endHz = 440.0, durationMs = 36, gain = 0.25) }
    private val tokenHopPcm by lazy { synthesizeSweep(startHz = 560.0, endHz = 860.0, durationMs = 58, gain = 0.28) }
    private val uiTapPcm by lazy { synthesizeSweep(startHz = 740.0, endHz = 980.0, durationMs = 30, gain = 0.20) }
    private val buildSuccessPcm by lazy {
        synthesizeNotes(listOf(523.25 to 70, 659.25 to 70, 783.99 to 75, 1046.50 to 130), gain = 0.34)
    }
    private val marketTradePcm by lazy {
        synthesizeNotes(listOf(880.0 to 65, 1174.66 to 105), gain = 0.30)
    }
    private val positiveBonusPcm by lazy {
        synthesizeNotes(listOf(659.25 to 75, 987.77 to 125), gain = 0.32)
    }
    private val penaltyAlertPcm by lazy {
        synthesizeSweep(startHz = 410.0, endHz = 210.0, durationMs = 210, gain = 0.32)
    }
    private val victoryFanfarePcm by lazy {
        synthesizeNotes(listOf(523.25 to 95, 659.25 to 95, 783.99 to 100, 1046.50 to 240), gain = 0.38)
    }

    fun playDiceClick() = playPcm(diceClickPcm, 45L)
    fun playTokenHop() = playPcm(tokenHopPcm, 70L)
    fun playUiTap() = playPcm(uiTapPcm, 40L)
    fun playBuildSuccess() = playPcm(buildSuccessPcm, 360L)
    fun playMarketTrade() = playPcm(marketTradePcm, 190L)
    fun playPositiveBonus() = playPcm(positiveBonusPcm, 220L)
    fun playPenaltyAlert() = playPcm(penaltyAlertPcm, 230L)
    fun playVictoryFanfare() = playPcm(victoryFanfarePcm, 560L)

    private fun playPcm(samples: ShortArray, durationMs: Long) {
        if (!isEnabled) return
        scope.launch {
            runCatching {
                val byteCount = samples.size * 2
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
                    .setBufferSizeInBytes(byteCount)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                delay(durationMs + 40L)
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    private fun synthesizeSweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        gain: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i / count.toDouble()
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 35.0)) * exp(-t * 4.8)
            val wave = sin(phase) * 0.78 + sin(phase * 2.0) * 0.22
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeNotes(notes: List<Pair<Double, Int>>, gain: Double): ShortArray {
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val out = ShortArray(totalSamples)
        var offset = 0
        for ((freq, durMs) in notes) {
            val count = (sampleRate * durMs) / 1000
            var phase = 0.0
            for (i in 0 until count) {
                val t = i / count.toDouble()
                phase += 2.0 * PI * freq / sampleRate
                val env = (1.0 - exp(-t * 30.0)) * exp(-t * 3.6)
                val wave = sin(phase) * 0.72 + sin(phase * 1.5) * 0.16 + sin(phase * 2.0) * 0.12
                if (offset + i < out.size) {
                    out[offset + i] = (wave * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                }
            }
            offset += count
        }
        return out
    }
}
