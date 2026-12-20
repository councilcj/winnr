package com.winnr.app.feature.panic

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

/** Offline synthesized sine chimes. No audio assets and no network. */
class ChimePlayer {
    suspend fun play(frequencyHz: Double, durationMs: Int = 280, volume: Float = 0.3f) = withContext(Dispatchers.Default) {
        val sampleRate = 22_050
        val count = sampleRate * durationMs / 1000
        val buffer = ShortArray(count) { i ->
            val t = i / sampleRate.toDouble()
            val attack = minOf(1.0, i / (sampleRate * 0.02))
            val release = minOf(1.0, (count - i) / (sampleRate * 0.12))
            (sin(2 * PI * frequencyHz * t) * minOf(attack, release) * volume * Short.MAX_VALUE).toInt().toShort()
        }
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
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(buffer, 0, buffer.size)
            track.play()
            delay(durationMs + 150L)
        } finally {
            track.release()
        }
    }
}
