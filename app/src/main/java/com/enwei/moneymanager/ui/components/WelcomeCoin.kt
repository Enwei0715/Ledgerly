package com.enwei.moneymanager.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enwei.moneymanager.core.CoinSim
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * 新安裝第一次開啟的歡迎畫面：黑底、標題淡入，金幣依物理落下（彈性 0.4、重力 3000、高度 30%），
 * 停穩後出現光暈與「開始使用」。輕觸畫面可直接跳到結果；系統關閉動畫時不播放。
 */
object WelcomeCoin {
    private val bg = Color(0xFF0B0B0C)
    private val face = Color(0xFFE9B020)
    private val inner = Color(0xFFF2BE2C)
    private val edge = Color(0xFFC9851A)
    private val symbol = android.graphics.Color.parseColor("#FFF7E6")

    @Composable
    fun Screen(onStart: () -> Unit, onRestore: () -> Unit) {
        val ctx = LocalContext.current
        val settings by com.enwei.moneymanager.MoneyApp.repo.settings.flow.collectAsStateWithLifecycle()
        // 新安裝：介面語言跟著手機（中文 → 繁中，其他 → English）；系統語系等導覽結束才套用，避免畫面重建打斷動畫
        // 只有完全沒有資料的新安裝才依手機語言設定（之前裝過、導覽沒走完的人保留原本的語言）
        LaunchedEffect(Unit) {
            val lang = com.enwei.moneymanager.core.FirstRun.languageFor(java.util.Locale.getDefault().language)
            val fresh = !com.enwei.moneymanager.MoneyApp.repo.db.txns().observeAny().first()
            if (fresh && !settings.onboarded && settings.language != lang) setLanguage(ctx, lang)
        }
        val view = LocalView.current
        val noMotion = remember {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
        val sim = remember { CoinSim() }
        var frame by remember { mutableIntStateOf(0) }
        var skip by remember { mutableStateOf(noMotion) }
        val title = remember { Animatable(0f) }
        val glow = remember { Animatable(0f) }
        val button = remember { Animatable(0f) }
        val look = remember { floatArrayOf(0f, 0f) }

        LaunchedEffect(Unit) { title.animateTo(1f, tween(if (noMotion) 0 else 700)) }
        LaunchedEffect(Unit) {
            if (!noMotion) kotlinx.coroutines.delay(650)
            var heard = 0
            var last = 0L
            while (!sim.atRest) {
                if (skip) { while (!sim.atRest) sim.advance(1.0 / 60); heard = sim.impacts.size; break }
                withFrameNanos { now ->
                    val dt = if (last == 0L) 1.0 / 60 else min(0.033, (now - last) / 1e9)
                    last = now
                    sim.advance(dt)
                    val k = min(1f, (dt * 3).toFloat())
                    look[0] += (sim.x.toFloat() * .8f - look[0]) * k
                    look[1] += (sim.z.toFloat() * .8f - look[1]) * k
                    while (heard < sim.impacts.size) {
                        val i = sim.impacts[heard++]
                        val s = sim.strength(i).toFloat()
                        if (i.big) {
                            Clink.play(s, 1f + heard * .07f, false)
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        } else {
                            val m = min(1f, (i.speed / 1.2).toFloat())
                            Clink.play(.12f + .6f * m, 1.4f + (1 - m) * .7f, true)
                        }
                    }
                    frame++
                }
            }
            look[0] = sim.x.toFloat() * .8f; look[1] = sim.z.toFloat() * .8f; frame++
            glow.animateTo(1f, tween(if (noMotion) 0 else 900))
            button.animateTo(1f, tween(if (noMotion) 0 else 450))
        }

        Box(
            Modifier.fillMaxSize().background(bg)
                .clickable(remember { MutableInteractionSource() }, null) { if (!sim.atRest) skip = true },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION") frame
                drawCoin(sim, look, glow.value)
            }
            androidx.compose.runtime.key(settings.language) {
            Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.CenterEnd) {
                    androidx.compose.material3.TextButton(
                        onClick = { setLanguage(ctx, if (settings.language == 2) 1 else 2) },
                        modifier = Modifier.alpha(title.value),
                    ) {
                        Text(if (settings.language == 2) "中文" else "EN", fontSize = 14.sp, fontFamily = FontFamily.SansSerif, color = Color(0xFFB8B8BC))
                    }
                }
                Spacer(Modifier.height(40.dp))
                Column(Modifier.alpha(title.value), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("歡迎使用", fontSize = 14.sp, fontFamily = FontFamily.SansSerif, color = Color(0xFF8A8A8E))
                    Spacer(Modifier.height(6.dp))
                    Text(if (settings.language == 2) "Ledgerly" else "帳理 Ledgerly", fontSize = 30.sp, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, color = Color(0xFFF2F2F2))
                }
                Spacer(Modifier.weight(1f))
                Text("帳務資料只存在你的手機", fontSize = 14.sp, fontFamily = FontFamily.SansSerif, color = Color(0xFFB8B8BC),
                    modifier = Modifier.alpha(glow.value))
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { if (button.value > .5f) onStart() },
                    enabled = button.value > 0f,
                    modifier = Modifier.fillMaxWidth().height(52.dp).alpha(button.value),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF2F2F2), contentColor = Color(0xFF111111),
                        disabledContainerColor = Color(0xFFF2F2F2), disabledContentColor = Color(0xFF111111),
                    ),
                ) { Text("開始使用", fontSize = 16.sp, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, color = Color(0xFF111111)) }
                Box(Modifier.fillMaxWidth().height(52.dp).alpha(button.value), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.TextButton(onClick = { if (button.value > .5f) onRestore() }, enabled = button.value > 0f) {
                        Text("從備份還原", fontSize = 14.sp, fontFamily = FontFamily.SansSerif, color = Color(0xFFB8B8BC))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            }
        }
    }

    /** 只改設定與翻譯表（立即重繪文字）；系統的 App 語系在導覽結束時才套用。 */
    private fun setLanguage(ctx: android.content.Context, lang: Int) {
        com.enwei.moneymanager.MoneyApp.repo.settings.update { it.copy(language = lang) }
        com.enwei.moneymanager.ui.I18n.init(ctx.applicationContext, lang)
    }

    // ── 繪製：透視相機 (0, 6.2, 13.5) 看向 (0, .6, 0)，垂直視角 30° ──

    private class Cam(w: Float, h: Float, tx: Float, tz: Float) {
        val ex = 0.0; val ey = 6.2; val ez = 13.5
        val f: DoubleArray; val r: DoubleArray; val u: DoubleArray
        val focal = (h / 2) / tan(15.0 * PI / 180)
        val cx = w / 2.0; val cy = h * 0.56
        init {
            val fx = tx - ex; val fy = 0.6 - ey; val fz = tz - ez
            val fl = sqrt(fx * fx + fy * fy + fz * fz)
            f = doubleArrayOf(fx / fl, fy / fl, fz / fl)
            // r = f × up, u = r × f
            val rx = -f[2]; val rz = f[0]; val rl = sqrt(rx * rx + rz * rz)
            r = doubleArrayOf(rx / rl, 0.0, rz / rl)
            u = doubleArrayOf(r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0])
        }
        fun p(x: Double, y: Double, z: Double): Offset {
            val dx = x - ex; val dy = y - ey; val dz = z - ez
            val zc = dx * f[0] + dy * f[1] + dz * f[2]
            val xc = dx * r[0] + dy * r[1] + dz * r[2]
            val yc = dx * u[0] + dy * u[1] + dz * u[2]
            return Offset((cx + xc * focal / zc).toFloat(), (cy - yc * focal / zc).toFloat())
        }
        fun facing(px: Double, py: Double, pz: Double, nx: Double, ny: Double, nz: Double) =
            (ex - px) * nx + (ey - py) * ny + (ez - pz) * nz > 0
    }

    private const val N = 48
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER; textSize = 118f; color = symbol
    }

    private fun DrawScope.drawCoin(sim: CoinSim, look: FloatArray, glow: Float) {
        val cam = Cam(size.width, size.height, look[0], look[1])
        val r = CoinSim.RADIUS; val h = CoinSim.THICKNESS / 2
        val c = sim.toWorld(0.0, 0.0, 0.0)

        // 光暈與影子
        if (glow > 0f) {
            val g = cam.p(c[0], 0.0, c[2]); val rad = size.width * .55f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFE9B020).copy(alpha = .30f * glow), Color.Transparent), g, rad), rad, g)
        }
        val lift = (c[1] / sim.dropHeight).coerceIn(0.0, 1.0)
        val shadow = Path().apply {
            val sr = r * (1 + lift * .6)
            for (i in 0..N) { val a = i * 2 * PI / N; val o = cam.p(c[0] + sr * cos(a), 0.0, c[2] + sr * sin(a)); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
            close()
        }
        drawPath(shadow, Color.Black.copy(alpha = (.55 * (1 - lift)).toFloat()))

        val top = Array(N) { i -> val a = i * 2 * PI / N; sim.toWorld(r * cos(a), h, r * sin(a)) }
        val bot = Array(N) { i -> val a = i * 2 * PI / N; sim.toWorld(r * cos(a), -h, r * sin(a)) }

        // 邊緣：只畫朝向相機的面（凸體，不必排序）
        for (i in 0 until N) {
            val j = (i + 1) % N
            val a = (i + .5) * 2 * PI / N
            val n = sim.toWorld(cos(a), 0.0, sin(a)).let { doubleArrayOf(it[0] - c[0], it[1] - c[1], it[2] - c[2]) }
            val m = top[i]
            if (!cam.facing(m[0], m[1], m[2], n[0], n[1], n[2])) continue
            val q = Path().apply {
                cam.p(top[i][0], top[i][1], top[i][2]).let { moveTo(it.x, it.y) }
                cam.p(top[j][0], top[j][1], top[j][2]).let { lineTo(it.x, it.y) }
                cam.p(bot[j][0], bot[j][1], bot[j][2]).let { lineTo(it.x, it.y) }
                cam.p(bot[i][0], bot[i][1], bot[i][2]).let { lineTo(it.x, it.y) }
                close()
            }
            drawPath(q, edge); drawPath(q, edge, style = Stroke(1.2f))
        }

        // 正面或背面（兩面相同，背面的 $ 不鏡像）
        val up = sim.toWorld(0.0, 1.0, 0.0).let { doubleArrayOf(it[0] - c[0], it[1] - c[1], it[2] - c[2]) }
        val topSide = cam.facing(c[0], c[1], c[2], up[0], up[1], up[2])
        val y = if (topSide) h else -h
        fun ring(k: Double) = Path().apply {
            for (i in 0..N) { val a = i * 2 * PI / N; val w = sim.toWorld(k * r * cos(a), y, k * r * sin(a)); val o = cam.p(w[0], w[1], w[2]); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
            close()
        }
        drawPath(ring(1.0), face)
        drawPath(ring(.805), inner)

        // $：本體座標上的正方形對應到螢幕四點（透視）
        val vUp = if (topSide) -1.0 else 1.0
        val src = floatArrayOf(-100f, -100f, 100f, -100f, 100f, 100f, -100f, 100f)
        val dst = FloatArray(8)
        listOf(-1.0 to 1.0, 1.0 to 1.0, 1.0 to -1.0, -1.0 to -1.0).forEachIndexed { k, (sx, sy) ->
            val w = sim.toWorld(sx * r, y, sy * vUp * r)
            val o = cam.p(w[0], w[1], w[2]); dst[k * 2] = o.x; dst[k * 2 + 1] = o.y
        }
        val mtx = android.graphics.Matrix().apply { setPolyToPoly(src, 0, dst, 0, 4) }
        drawIntoCanvas { cv ->
            val nc = cv.nativeCanvas
            nc.save(); nc.concat(mtx)
            nc.drawText("$", 0f, 41f, textPaint)
            nc.restore()
        }
    }

    /** 合成的金屬清脆聲：幾個模態泛音加上短促的敲擊雜訊。 */
    private object Clink {
        private const val RATE = 44100
        private val pool = Executors.newFixedThreadPool(3)
        private var lastAt = 0L

        fun play(gain: Float, pitch: Float, soft: Boolean) {
            val now = System.nanoTime()
            if (now - lastAt < 30_000_000L) return
            lastAt = now
            pool.execute { runCatching { render(gain.coerceIn(0f, 1f), pitch, soft) } }
        }

        private fun render(gain: Float, pitch: Float, soft: Boolean) {
            val len = (RATE * (if (soft) .18 else .45)).toInt()
            val pcm = ShortArray(len)
            val f0 = 2350.0 * pitch
            val modes = doubleArrayOf(1.0, 2.76, 5.40, 8.93)
            val amps = doubleArrayOf(1.0, .55, .32, .18)
            val decay = doubleArrayOf(9.0, 14.0, 22.0, 30.0)
            var seed = 12345L
            for (n in 0 until len) {
                val t = n.toDouble() / RATE
                var s = 0.0
                for (m in modes.indices) s += amps[m] * sin(2 * PI * f0 * modes[m] * t) * exp(-decay[m] * (if (soft) 2.2 else 1.0) * t)
                seed = (seed * 1103515245 + 12345) and 0x7fffffff
                s += ((seed / 1073741824.0) - 1) * .6 * exp(-t * 420)
                pcm[n] = (s * .22 * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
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
}
