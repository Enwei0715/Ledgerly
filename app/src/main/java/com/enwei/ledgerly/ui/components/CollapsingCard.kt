package com.enwei.ledgerly.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * 摘要卡片往下看時縮成一條精簡列（和首頁的結餘卡同一種手感）：
 * 先收卡片、再捲清單；回到清單頂端繼續往下拉才展開。清單一頁就放得下時不收合。
 */
@Stable
class CollapsingCardState(private val list: LazyListState) : NestedScrollConnection {
    /** 0 = 完整卡片，1 = 精簡列 */
    var progress by mutableFloatStateOf(0f)
        private set
    internal var rangePx = 1f

    suspend fun expand() = settleTo(0f)
    suspend fun collapse() = settleTo(1f)

    /** 這一次往下拉是用來展開卡片的：剩下的距離也收下，才不會一路拉到把整頁關掉 */
    private var expanding = false

    private suspend fun settleTo(target: Float) {
        if (progress != target) animate(progress, target, animationSpec = tween(220)) { v, _ -> progress = v }
    }

    private fun drag(dy: Float): Offset {
        val prev = progress
        progress = (prev - dy / rangePx).coerceIn(0f, 1f)
        return Offset(0f, (prev - progress) * rangePx)
    }

    private val between get() = progress > 0.001f && progress < 0.999f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f && progress < 1f && (progress > 0f || list.canScrollForward)) drag(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f && (progress > 0f || expanding)) {
            if (source == NestedScrollSource.UserInput) expanding = true
            drag(available.y)
            Offset(0f, available.y)
        } else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        val swallow = expanding && available.y > 0f
        expanding = false
        if (!between) return if (swallow) available else Velocity.Zero
        settleTo(settleTarget(progress, available.y))
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (between) settleTo(settleTarget(progress, available.y))
        return Velocity.Zero
    }

    companion object {
        /** 放手時停在哪一邊：甩的方向優先，否則看收了多少 */
        fun settleTarget(progress: Float, velocityY: Float): Float = when {
            velocityY < -420f -> 1f
            velocityY > 420f -> 0f
            progress >= 0.42f -> 1f
            else -> 0f
        }
    }
}

@Composable
fun rememberCollapsingCardState(list: LazyListState): CollapsingCardState = remember(list) { CollapsingCardState(list) }

/** 完整卡片與精簡列疊在一起，高度跟著手指在兩者之間變化；看不見的那一層不接受點擊 */
@Composable
fun CollapsingCard(
    state: CollapsingCardState,
    modifier: Modifier = Modifier,
    mini: @Composable () -> Unit,
    full: @Composable () -> Unit,
) {
    val showMini = state.progress > 0.5f
    Layout(
        modifier = modifier,
        contents = listOf(
            { if (state.progress < 0.999f) full() },
            { if (showMini) mini() },
        ),
    ) { (fullM, miniM), constraints ->
        val loose = constraints.copy(minHeight = 0)
        val f = fullM.map { it.measure(loose) }
        val m = miniM.map { it.measure(loose) }
        val miniH = m.maxOfOrNull { it.height } ?: MINI_FALLBACK_DP.roundToPx()
        val fullH = f.maxOfOrNull { it.height } ?: (miniH + state.rangePx.roundToInt())
        if (f.isNotEmpty()) state.rangePx = (fullH - miniH).toFloat().coerceAtLeast(1f)
        val p = state.progress
        layout(constraints.maxWidth, lerp(fullH.toFloat(), miniH.toFloat(), p).roundToInt()) {
            f.forEach {
                it.placeWithLayer(0, 0) {
                    alpha = (1f - p / 0.5f).coerceIn(0f, 1f)
                    val s = 1f - 0.05f * p
                    scaleX = s
                    scaleY = 1f - (1f - miniH.toFloat() / fullH) * p
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                }
            }
            m.forEach { it.placeWithLayer(0, 0) { alpha = ((p - 0.5f) / 0.5f).coerceIn(0f, 1f) } }
        }
    }
}

private val MINI_FALLBACK_DP = androidx.compose.ui.unit.Dp(44f)
