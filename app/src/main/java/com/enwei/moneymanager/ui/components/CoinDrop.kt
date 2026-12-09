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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * 記帳完成時：一枚金幣從上方翻轉落下，掉進底部中央的金色＋按鈕，輕彈一下後消失，同時播放提示音。
 * 只是疊在畫面上的動畫，不攔截任何點擊；系統關閉動畫或在設定關閉時不播放。
 */
object CoinDrop {
    internal val trigger = mutableIntStateOf(0)

    fun play() {
        if (!SoundFx.enabled) return
        SoundFx.success()
        trigger.intValue++
    }

    @Composable
    fun Host() {
        val n = trigger.intValue
        if (n == 0) return
        val ctx = LocalContext.current
        val noMotion = remember {
            android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
        if (noMotion) return
        val screenH = LocalConfiguration.current.screenHeightDp.toFloat()
        val fall = remember(n) { Animatable(0f) }
        val fade = remember(n) { Animatable(1f) }
        val squash = remember(n) { Animatable(1f) }
        LaunchedEffect(n) {
            fall.animateTo(1f, tween(560, easing = FastOutLinearInEasing))
            SoundFx.coin(.35f, 1f, soft = true)
            launch { squash.animateTo(.82f, tween(70)); squash.animateTo(1f, tween(110)) }
            fade.animateTo(0f, tween(220, delayMillis = 60))
        }
        if (fade.value <= 0f) return
        // 終點：底部導覽列中央的＋按鈕（距底約 30dp）
        Box(Modifier.fillMaxSize().navigationBarsPadding()) {
            val travel = screenH * .55f
            Canvas(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp).size(30.dp)
                    .graphicsLayer {
                        translationY = -(1f - fall.value) * travel * density
                        // 落下時翻轉（以垂直軸），落地後擠壓一下
                        scaleX = kotlin.math.abs(kotlin.math.cos(fall.value * 3.0 * Math.PI)).toFloat().coerceAtLeast(.18f) * squash.value
                        scaleY = 2f - squash.value
                        alpha = fade.value
                    },
            ) {
                val r = size.minDimension / 2
                drawCircle(Color(0xFFC9851A), r)
                drawCircle(Color(0xFFE9B020), r * .86f)
                rotate(-45f) {
                    val c = center
                    drawLine(Color.White, Offset(c.x - r * .22f, c.y - r * .60f), Offset(c.x + r * .22f, c.y - r * .60f), r * .12f, StrokeCap.Round)
                    drawLine(Color.White, Offset(c.x - r * .10f, c.y - r * .42f), Offset(c.x + r * .10f, c.y - r * .42f), r * .12f, StrokeCap.Round)
                }
                val dark = Color(0xFF0E0F11)
                listOf(-.28f to .9f, 0f to .68f, .28f to .45f).forEach { (dy, w) ->
                    val y = center.y + dy * r + r * .1f
                    val x0 = center.x - r * .45f
                    drawLine(dark, Offset(x0, y), Offset(x0 + r * w, y), r * .14f, StrokeCap.Round)
                }
            }
        }
    }
}
