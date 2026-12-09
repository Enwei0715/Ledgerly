package com.enwei.moneymanager.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

/**
 * 記帳完成時：整個記帳畫面縮成一枚金幣（變成金幣的瞬間震動並播放提示音），
 * 接著金幣翻轉落進底部中央的金色＋按鈕，輕彈一下後消失。
 * 只是疊在畫面上的動畫，不攔截任何點擊；系統關閉動畫或在設定關閉時不播放。
 */
object CoinDrop {
    internal val trigger = mutableIntStateOf(0)
    /** 已播完的次數 */
    private var played = 0

    /** 記帳畫面的截圖（半解析度）：動畫開始時縮成金幣用；確認待入帳時沒有截圖，直接落下 */
    internal var shot: android.graphics.Bitmap? = null

    /** [from]：要變成金幣的畫面（傳 LocalView.current）；null 時只播放金幣落下 */
    fun play(from: android.view.View? = null) {
        if (!SoundFx.enabled) return
        shot = from?.rootView?.takeIf { it.width > 0 && it.height > 0 }?.let { v ->
            runCatching {
                android.graphics.Bitmap.createBitmap(v.width / 2, v.height / 2, android.graphics.Bitmap.Config.ARGB_8888).also { b ->
                    val c = android.graphics.Canvas(b); c.scale(.5f, .5f); v.draw(c)
                }
            }.getOrNull()
        }
        trigger.intValue++
    }

    private val edge = Color(0xFFC9851A)
    private val face = Color(0xFFE9B020)
    private val inner = Color(0xFFF2BE2C)

    @Composable
    fun Host() {
        val n = trigger.intValue
        // 只播放還沒播過的那次：切換語言、旋轉等重建畫面時不再重播
        if (n == 0 || n <= played) return
        val ctx = LocalContext.current
        val view = LocalView.current
        val noMotion = remember {
            android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
        val img = remember(n) { shot.also { shot = null } }
        val morph = remember(n) { Animatable(if (noMotion || img == null) 1f else 0f) }
        val fall = remember(n) { Animatable(0f) }
        val fade = remember(n) { Animatable(1f) }
        val squash = remember(n) { Animatable(1f) }
        LaunchedEffect(n) {
            if (n <= played) return@LaunchedEffect
            if (morph.value < 1f) morph.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            // 變成金幣的瞬間：震動＋提示音
            view.performHapticFeedback(
                if (android.os.Build.VERSION.SDK_INT >= 30) android.view.HapticFeedbackConstants.CONFIRM else android.view.HapticFeedbackConstants.VIRTUAL_KEY,
            )
            SoundFx.success()
            if (noMotion) { played = n; fade.snapTo(0f); return@LaunchedEffect }
            delay(120)
            fall.animateTo(1f, tween(480, easing = FastOutLinearInEasing))
            SoundFx.coin(.35f, 1f, soft = true)
            launch { squash.animateTo(.82f, tween(70)); squash.animateTo(1f, tween(110)) }
            fade.animateTo(0f, tween(220, delayMillis = 60))
            played = n
        }
        if (fade.value <= 0f) return
        val bg = MaterialTheme.colorScheme.background
        val density = LocalDensity.current
        val navBottom = WindowInsets.navigationBars.getBottom(density).toFloat()
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val d = 30.dp.toPx()
            val m = morph.value
            // 金幣停住的位置（畫面中間偏上），與落點（＋按鈕中心）
            val restY = h * .42f
            // 落點：右下角的＋按鈕（在底部分頁列上方）
            val landX = w - 16.dp.toPx() - 28.dp.toPx()
            val landY = h - navBottom - 80.dp.toPx() - 16.dp.toPx() - 28.dp.toPx()
            if (m < 1f) {
                // 畫面縮小、變圓、轉成金色
                val k = m * m
                val rw = w + (d - w) * m
                val rh = h + (d - h) * m
                val cy = h / 2 + (restY - h / 2) * m
                val radius = (24.dp.toPx() * (m / .25f).coerceAtMost(1f)) + (d / 2 - 24.dp.toPx()).coerceAtLeast(0f) * m
                // 記帳畫面本身縮小、變圓，同時染成金色
                val cr = radius.coerceAtMost(minOf(rw, rh) / 2)
                val l = w / 2 - rw / 2; val t = cy - rh / 2
                val nc = drawContext.canvas.nativeCanvas
                nc.save()
                nc.clipPath(android.graphics.Path().apply { addRoundRect(l, t, l + rw, t + rh, cr, cr, android.graphics.Path.Direction.CW) })
                img?.let { nc.drawBitmap(it, null, android.graphics.RectF(l, t, l + rw, t + rh), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) }
                    ?: drawRect(bg, Offset(l, t), Size(rw, rh))
                nc.restore()
                drawRoundRect(face, topLeft = Offset(l, t), size = Size(rw, rh), cornerRadius = CornerRadius(cr), alpha = k)
                return@Canvas
            }
            val f = fall.value
            val cy = restY + (landY - restY) * f
            val cx = w / 2 + (landX - w / 2) * f
            // 落下時翻轉（以垂直軸），落地後擠壓一下
            val sx = kotlin.math.abs(kotlin.math.cos(f * 3.0 * Math.PI)).toFloat().coerceAtLeast(.18f) * squash.value
            val sy = 2f - squash.value
            withTransform({ scale(sx, sy, Offset(cx, cy)) }) {
                // 與歡迎畫面的金幣相同：外緣、幣面、內圈三種金色，中間一個「$」，不加反光
                val r = d / 2
                val c = Offset(cx, cy)
                drawCircle(edge, r, c, alpha = fade.value)
                drawCircle(face, r * .9f, c, alpha = fade.value)
                drawCircle(inner, r * .72f, c, alpha = fade.value)
                drawContext.canvas.nativeCanvas.drawText("$", c.x, c.y + r * .36f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    textAlign = android.graphics.Paint.Align.CENTER; textSize = r * 1.05f
                    color = android.graphics.Color.argb((fade.value * 255).toInt(), 0xFF, 0xF7, 0xE6)
                })
            }
        }
    }
}
