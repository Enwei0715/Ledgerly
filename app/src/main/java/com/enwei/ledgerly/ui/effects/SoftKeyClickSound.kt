package com.enwei.ledgerly.ui.effects

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@Stable
class SoftKeyClickPlayer(
    private val track: AudioTrack?,
    private val audioManager: AudioManager?,
) {
    private var lastPlayMs = 0L

    fun play() {
        val now = SystemClock.uptimeMillis()
        if (now - lastPlayMs < 110L) return
        lastPlayMs = now
        playTrack()
    }

    fun playImmediate() {
        lastPlayMs = SystemClock.uptimeMillis()
        playTrack()
    }

    private fun playTrack() {
        if (audioManager?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val t = track ?: return
        runCatching {
            if (t.state != AudioTrack.STATE_INITIALIZED) return
            t.stop()
            t.reloadStaticData()
            t.play()
        }
    }
}

/**
 * Generates a subtle 5ms damped mechanical notch click padded inside a 35ms static PCM buffer
 * (gentle pitch drop 1150Hz -> 620Hz + trailing silence so AudioFlinger never drops short frames)
 * and respects system ringer mode.
 */
@Composable
fun rememberSoftKeyClickPlayer(): SoftKeyClickPlayer {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val track = remember {
        runCatching {
            val sampleRate = 44100
            val activeSamples = (sampleRate * 5) / 1000
            val totalSamples = (sampleRate * 35) / 1000
            val pcm = ShortArray(totalSamples)
            var phase = 0.0
            for (i in 0 until activeSamples) {
                val tSec = i.toDouble() / sampleRate
                val progress = i.toDouble() / activeSamples.coerceAtLeast(1)
                val freq = 1150.0 - 530.0 * progress
                phase += 2.0 * PI * freq / sampleRate
                val env = exp(-tSec * 920.0)
                val sample = sin(phase) * env * 0.24
                pcm[i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            val bytesPerSample = 2
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(totalSamples * bytesPerSample)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
                .apply {
                    write(pcm, 0, totalSamples)
                }
        }.getOrNull()
    }

    DisposableEffect(track) {
        onDispose {
            runCatching { track?.release() }
        }
    }

    return remember(track, audioManager) { SoftKeyClickPlayer(track, audioManager) }
}
