package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme

/**
 * 所有「下拉關閉」共用的手感：手指實際拉多遠就算多遠，不看甩動速度，
 * 拉過門檻再放開才關閉，平常滑動內容不會不小心收起。
 */
object PullToClose {
    /** 介面跟著手指移動的比例，帶一點阻力 */
    const val FOLLOW = 0.72f
    /** 內容滑到頂之後，再多拉這麼多才開始帶動介面 */
    val DEAD_ZONE = 14.dp
    /** 收起時滑出畫面的時間 */
    const val EXIT_MS = 190

    private const val FULL_PX_DP = 170f
    private const val MIN_PX_DP = 100f

    /** 要拉多遠放開才關閉（px）；矮的介面照高度縮短，不然手指沒有空間拉 */
    fun thresholdPx(heightPx: Float, density: Float): Float {
        val full = FULL_PX_DP * density
        if (heightPx <= 0f) return full
        return (heightPx * 0.42f).coerceIn(MIN_PX_DP * density, full)
    }

    /**
     * 放開時是否關閉：只看拉了多遠。往回推時距離會跟著變小，自然就不關；
     * 不看速度，因為介面跟著手指移動，量到的速度會失真，快拉時反而關不掉。
     */
    fun shouldClose(pulledPx: Float, thresholdPx: Float): Boolean = pulledPx > thresholdPx

    private var pagesPulled by mutableIntStateOf(0)
    /** 有整頁介面正被往下拉：主畫面要跟著模糊，和待審核一樣 */
    val pagePulled: Boolean get() = pagesPulled > 0

    @Composable
    fun ReportPagePull(active: Boolean) {
        DisposableEffect(active) {
            if (active) pagesPulled++
            onDispose { if (active) pagesPulled-- }
        }
    }
}

/** 畫面最上方的提示：「向下滑動關閉／放開即可關閉」 */
@Composable
fun PullToCloseHint(visible: Boolean, past: Boolean, modifier: Modifier = Modifier) {
    val ext = LedgerlyTheme.colors
    val colors = MaterialTheme.colorScheme
    val strings = LedgerlyStringsCurrent
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.9f, animationSpec = tween(120)),
        exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f, animationSpec = tween(110)),
        modifier = modifier,
    ) {
        val accent = if (ext.isDark) ext.brandLime else ext.brandForest
        val onAccent = if (ext.isDark) ext.brandForest else Color.White
        val fg = if (past) onAccent else colors.onSurfaceVariant
        Surface(
            shape = CircleShape,
            color = if (past) accent else (if (ext.isDark) colors.surfaceContainerHigh else colors.background),
            border = BorderStroke(0.65.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (ext.isDark) 0.20f else 0.72f), Color.Transparent))),
            shadowElevation = 8.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = fg, modifier = Modifier.size(16.dp))
                Text(
                    text = if (past) strings.releaseToClose else strings.pullToClose,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                )
            }
        }
    }
}
