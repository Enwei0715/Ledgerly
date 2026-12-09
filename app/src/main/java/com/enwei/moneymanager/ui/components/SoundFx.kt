package com.enwei.moneymanager.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * App 的音效（即時合成，不放音檔）：柔和的金幣聲與記帳完成的提示音。
 * 手機在靜音或震動模式時不出聲；「設定 › 一般 › 記帳音效與動畫」可關閉。
 */
object SoundFx {
    private const val RATE = 44100
    private val pool = Executors.newFixedThreadPool(2)
    private var lastAt = 0L

    private val prefs get() = com.enwei.moneymanager.MoneyApp.instance.getSharedPreferences("fx", android.content.Context.MODE_PRIVATE)
    /** 記帳完成的音效與金幣動畫 */
    var enabled: Boolean get() = prefs.getBoolean("on", true); set(v) = prefs.edit().putBoolean("on", v).apply()

    private fun silent(): Boolean {
        val am = com.enwei.moneymanager.MoneyApp.instance.getSystemService(AudioManager::class.java)
        return am.ringerMode != AudioManager.RINGER_MODE_NORMAL
    }

    /**
     * 金幣落地聲：較低的音高、少量泛音、帶一點起音（不再是尖銳的金屬聲）。
     * [soft]：滾動、輕碰時更短更輕。
     */
    fun coin(gain: Float, pitch: Float = 1f, soft: Boolean = false) {
        val now = System.nanoTime()
        if (now - lastAt < 30_000_000L || silent()) return
        lastAt = now
        pool.execute {
            runCatching {
                val len = (RATE * (if (soft) .16 else .42)).toInt()
                val f0 = 1180.0 * pitch
                val modes = doubleArrayOf(1.0, 2.0, 2.76)
                val amps = doubleArrayOf(1.0, .28, .10)
                val decay = doubleArrayOf(7.0, 11.0, 18.0)
                play(len) { t ->
                    var s = 0.0
                    for (m in modes.indices) s += amps[m] * sin(2 * PI * f0 * modes[m] * t) * exp(-decay[m] * (if (soft) 2.4 else 1.0) * t)
                    s * attack(t) * .20 * gain.coerceIn(0f, 1f)
                }
            }
        }
    }

    /** 記帳完成：兩個音（G5 → D6）的柔和鈴聲，像完成待辦時的提示音 */
    fun success() {
        if (!enabled || silent()) return
        pool.execute {
            runCatching {
                val len = (RATE * .7).toInt()
                fun bell(f: Double, t: Double) = if (t < 0) 0.0 else
                    (sin(2 * PI * f * t) + .22 * sin(2 * PI * f * 2 * t) * exp(-6.0 * t)) * exp(-5.5 * t) * attack(t)
                play(len) { t -> (bell(784.0, t) * .8 + bell(1175.0, t - .085)) * .16 }
            }
        }
    }

    /** 4 毫秒淡入：避免一開始的「喀」聲 */
    private fun attack(t: Double) = min(1.0, t / .004)

    private fun play(len: Int, wave: (Double) -> Double) {
        val pcm = ShortArray(len)
        // 一階低通：去掉刺耳的高頻
        var y = 0.0
        for (n in 0 until len) {
            y += (wave(n.toDouble() / RATE) - y) * .55
            pcm[n] = (y * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(len * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
        track.write(pcm, 0, len)
        track.play()
        Thread.sleep((len * 1000L / RATE) + 50)
        track.release()
    }
}
