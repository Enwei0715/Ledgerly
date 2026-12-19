package com.enwei.ledgerly.ui.effects

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.drawWithCache
import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlin.math.roundToInt

class GlassRecordingFlag(var active: Boolean = false)

/**
 * 玻璃元件在畫面上的位置。用 State 存：位置一變（例如導覽列從下方滑入），
 * 只會讓這塊玻璃重畫、取對位置的背景來霧化；以前用一般欄位，滑入時停在起點的取樣，
 * 關掉待審核等彈窗後導覽列與「＋」看起來就沒有霧化。
 */
private class GlassOffsetHolder {
    var offset by mutableStateOf(Offset.Zero)
}

class ModalBlurCoordinator {
    var activeCount by mutableIntStateOf(0)
        private set

    fun acquire() {
        activeCount++
    }

    fun release() {
        if (activeCount > 0) activeCount--
    }
}

val LocalModalBlurCoordinator = compositionLocalOf<ModalBlurCoordinator?> { null }

class GlassRootCoordsHolder(var coords: LayoutCoordinates? = null)

data class LiquidGlassContext(
    val backdropLayer: GraphicsLayer?,
    val rootHolder: GlassRootCoordsHolder = GlassRootCoordsHolder(),
    val recordingFlag: GlassRecordingFlag = GlassRecordingFlag(false),
)

val LocalLiquidGlassContext = compositionLocalOf { LiquidGlassContext(null) }

/**
 * Wraps the scrollable screen content and records a live GraphicsLayer snapshot so sibling
 * floating overlays (FloatingNavDock, PeriodPickerDrawer, etc.) can render GPU-blurred
 * Liquid Glass refraction over the actual underlying content.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    content: @Composable BoxScope.(backdropSourceModifier: Modifier) -> Unit,
) {
    // 不論 active 與否都維持同一棵組件樹：以前 active 切換時會換成另一個分支，
    // 整頁內容被重新掛載，關閉面板後「最近紀錄」會跳一下。
    val layer = rememberGraphicsLayer()
    val recordingFlag = remember { GlassRecordingFlag(false) }
    val rootHolder = remember { GlassRootCoordsHolder() }
    val activeState = rememberUpdatedState(active)
    val disabledCtx = remember { LiquidGlassContext(null) }
    val activeCtx = remember(layer, rootHolder, recordingFlag) { LiquidGlassContext(layer, rootHolder, recordingFlag) }
    val ctx = if (active) activeCtx else disabledCtx

    CompositionLocalProvider(LocalLiquidGlassContext provides ctx) {
        Box(
            modifier = modifier.onGloballyPositioned { rootHolder.coords = it },
        ) {
            val sourceMod = remember(layer, recordingFlag) {
                Modifier.drawWithContent {
                    if (!activeState.value) {
                        drawContent()
                        return@drawWithContent
                    }
                    recordingFlag.active = true
                    try {
                        layer.record {
                            this@drawWithContent.drawContent()
                        }
                    } finally {
                        recordingFlag.active = false
                    }
                    drawLayer(layer)
                }
            }
            content(sourceMod)
        }
    }
}

@Composable
fun LiquidGlassSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    tint: Color = if (LedgerlyTheme.colors.isDark) {
        if (LedgerlyTheme.colors.brandLime == Color(0xFFE8ECEF)) {
            Color.White.copy(alpha = 0.11f)
        } else {
            Color.White.copy(alpha = 0.075f) // 中性白玻璃，不帶綠色，顏色只來自背後
        }
    } else {
        if (LedgerlyTheme.colors.brandLime == Color(0xFFE8ECEF)) {
            Color.White.copy(alpha = 0.58f)
        } else {
            Color(0xFFF6F8F6).copy(alpha = 0.54f)
        }
    },
    blurRadius: Dp = 22.dp,
    borderHighlightAlpha: Float = if (LedgerlyTheme.colors.isDark) 0.16f else 0.56f,
    shadowElevation: Dp = if (LedgerlyTheme.colors.isDark) 6.dp else 10.dp,
    borderOverride: BorderStroke? = null,
    showGlossyHighlight: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LedgerlyTheme.colors
    val colors = MaterialTheme.colorScheme
    val glassCtx = LocalLiquidGlassContext.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.coerceAtMost(18.dp).toPx() }
    val powerSave = remember(context) {
        runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        }.getOrDefault(false)
    }
    val isPureGlass = ext.brandLime == Color(0xFFE8ECEF)
    val effectiveTint = if (powerSave) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
    } else {
        tint
    }
    val offsetHolder = remember { GlassOffsetHolder() }
    val cachedRenderEffect = remember(blurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
            RenderEffect.createBlurEffect(
                blurPx,
                blurPx,
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        } else {
            null
        }
    }

    val specularBrush = remember(borderHighlightAlpha, ext.isDark, colors.outline, isPureGlass) {
        if (ext.isDark) {
            Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = if (isPureGlass) 0.16f else 0.13f),                0.30f to Color.White.copy(alpha = if (isPureGlass) 0.06f else 0.05f),                0.70f to Color.White.copy(alpha = if (isPureGlass) 0.10f else 0.08f),                1.00f to Color.White.copy(alpha = if (isPureGlass) 0.34f else 0.28f),
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = 0.55f),                0.30f to Color.White.copy(alpha = 0.26f),                0.70f to Color.White.copy(alpha = 0.40f),                1.00f to Color.White.copy(alpha = 0.85f),
            )
        }
    }

    val layer = glassCtx.backdropLayer
    val needsLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && layer != null && !powerSave && blurPx > 0.5f
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (needsLiveBlur) {
                    Modifier.onGloballyPositioned { coords ->
                        val root = glassCtx.rootHolder.coords
                        val newOff = if (root != null && root.isAttached && coords.isAttached) {
                            runCatching {
                                root.localPositionOf(coords, Offset.Zero)
                            }.getOrElse { coords.positionInRoot() }
                        } else {
                            coords.positionInRoot()
                        }
                        val prev = offsetHolder.offset
                        if (kotlin.math.abs(newOff.x - prev.x) > 0.5f || kotlin.math.abs(newOff.y - prev.y) > 0.5f) {
                            offsetHolder.offset = newOff
                        }
                    }
                } else Modifier,
            ),
    ) {
        if (needsLiveBlur && layer != null) {
            val padPx = blurPx.roundToInt().coerceIn(0, 56)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        if (padPx > 0 && constraints.hasBoundedWidth && constraints.hasBoundedHeight) {
                            val w = constraints.maxWidth
                            val h = constraints.maxHeight
                            val placeable = measurable.measure(
                                Constraints.fixed(w + padPx * 2, h + padPx * 2),
                            )
                            layout(w, h) {
                                placeable.place(-padPx, -padPx)
                            }
                        } else {
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                placeable.place(0, 0)
                            }
                        }
                    }
                    .graphicsLayer {
                        renderEffect = cachedRenderEffect
                    }
                    .drawWithContent {
                        val off = offsetHolder.offset
                        if (!glassCtx.recordingFlag.active && layer.size.width > 0 && layer.size.height > 0) {
                            clipRect {
                                translate(
                                    left = -off.x + padPx,
                                    top = -off.y + padPx,
                                ) {
                                    drawLayer(layer)
                                }
                            }
                        }
                    },
            )
        }

        // Uniform ColorOS frosted tint + subtle matte veil + bottom-weighted soft edge refraction
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(effectiveTint),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.White.copy(alpha = if (ext.isDark) 0.022f else 0.08f)),
        )
        if (showGlossyHighlight) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            // ColorOS 玻璃：上方幾乎透明，光往下方慢慢聚積，底部最亮
                            0.00f to Color.White.copy(alpha = if (ext.isDark) 0.012f else 0.04f),
                            0.45f to Color.White.copy(alpha = if (ext.isDark) 0.018f else 0.05f),
                            0.80f to Color.White.copy(alpha = if (ext.isDark) 0.022f else 0.06f),
                            1.00f to Color.White.copy(alpha = if (ext.isDark) 0.028f else 0.07f), // 下方亮度改由沿邊的內緣光負責，不再用直線漸層
                        ),
                    ),
            )
        }

        // Soft ColorOS rim border
        // ColorOS 式邊緣：沒有描線，而是光從邊緣往內慢慢淡掉（下緣較亮、上緣幾乎沒有）
        if (borderOverride == null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .softGlassEdge(shape, ext.isDark),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (borderOverride != null) {
                        Modifier.border(borderOverride, shape)
                    } else {
                        Modifier
                    },
                ),
        )

        content()
    }
}

/**
 * iOS-inspired frosted glass card: translucent luminance separation over ambient backdrop,
 * diagonal glass specular rim and soft top-left catchlight sheen, zero muddy perimeter outlines.
 */
@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
    tint: Color = if (LedgerlyTheme.colors.isDark) {
        if (LedgerlyTheme.colors.brandLime == Color(0xFFE8ECEF)) {
            Color.White.copy(alpha = 0.11f)
        } else {
            Color.White.copy(alpha = 0.075f) // 中性白玻璃，不帶綠色，顏色只來自背後
        }
    } else {
        if (LedgerlyTheme.colors.brandLime == Color(0xFFE8ECEF)) {
            Color.White.copy(alpha = 0.58f)
        } else {
            Color(0xFFF6F8F6).copy(alpha = 0.54f)
        }
    },
    borderOverride: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    enableLiveBackdrop: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val isPureGlass = ext.brandLime == Color(0xFFE8ECEF)
    val glassCtx = LocalLiquidGlassContext.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val blurPx = with(density) { (if (isPureGlass) 18.dp else 16.dp).toPx() }
    val powerSave = remember(context) {
        runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        }.getOrDefault(false)
    }
    val offsetHolder = remember { GlassOffsetHolder() }
    val cachedRenderEffect = remember(blurPx, enableLiveBackdrop) {
        if (enableLiveBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
            RenderEffect.createBlurEffect(
                blurPx,
                blurPx,
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        } else {
            null
        }
    }

    val rimBrush = remember(ext.isDark, colors.outline, isPureGlass) {
        if (ext.isDark) {
            Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = if (isPureGlass) 0.16f else 0.13f),                0.30f to Color.White.copy(alpha = if (isPureGlass) 0.06f else 0.05f),                0.70f to Color.White.copy(alpha = if (isPureGlass) 0.10f else 0.08f),                1.00f to Color.White.copy(alpha = if (isPureGlass) 0.34f else 0.28f),
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = 0.55f),                0.30f to Color.White.copy(alpha = 0.26f),                0.70f to Color.White.copy(alpha = 0.40f),                1.00f to Color.White.copy(alpha = 0.85f),
            )
        }
    }
    val uniformFill = remember(ext.isDark, tint, powerSave, colors.surfaceContainerHigh) {
        if (powerSave) colors.surfaceContainerHigh.copy(alpha = 0.94f) else tint
    }

    Box(
        modifier = modifier
            .then(
                if (ext.isDark && shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.25f),
                        spotColor = Color.Black.copy(alpha = 0.25f),
                    )
                } else Modifier,
            )
            .clip(shape)
            .then(
                if (enableLiveBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glassCtx.backdropLayer != null && !powerSave) {
                    Modifier.onGloballyPositioned { coords ->
                        val root = glassCtx.rootHolder.coords
                        val newOff = if (root != null && root.isAttached && coords.isAttached) {
                            runCatching {
                                root.localPositionOf(coords, Offset.Zero)
                            }.getOrElse { coords.positionInRoot() }
                        } else {
                            coords.positionInRoot()
                        }
                        val prev = offsetHolder.offset
                        if (kotlin.math.abs(newOff.x - prev.x) > 0.5f || kotlin.math.abs(newOff.y - prev.y) > 0.5f) {
                            offsetHolder.offset = newOff
                        }
                    }
                } else Modifier,
            ),
    ) {
        val layer = glassCtx.backdropLayer
        if (enableLiveBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && layer != null && !powerSave) {
            val padPx = blurPx.roundToInt().coerceIn(0, 56)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        if (padPx > 0 && constraints.hasBoundedWidth && constraints.hasBoundedHeight) {
                            val w = constraints.maxWidth
                            val h = constraints.maxHeight
                            val placeable = measurable.measure(
                                Constraints.fixed(w + padPx * 2, h + padPx * 2),
                            )
                            layout(w, h) {
                                placeable.place(-padPx, -padPx)
                            }
                        } else {
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                placeable.place(0, 0)
                            }
                        }
                    }
                    .graphicsLayer {
                        renderEffect = cachedRenderEffect
                    }
                    .drawWithContent {
                        val off = offsetHolder.offset
                        if (!glassCtx.recordingFlag.active && layer.size.width > 0 && layer.size.height > 0) {
                            clipRect {
                                translate(
                                    left = -off.x + padPx,
                                    top = -off.y + padPx,
                                ) {
                                    drawLayer(layer)
                                }
                            }
                        }
                    },
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(uniformFill),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.White.copy(alpha = if (ext.isDark) 0.022f else 0.08f)),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        // ColorOS 玻璃：上方幾乎透明，光往下方慢慢聚積，底部最亮
                        0.00f to Color.White.copy(alpha = if (ext.isDark) 0.012f else 0.04f),
                        0.45f to Color.White.copy(alpha = if (ext.isDark) 0.018f else 0.05f),
                        0.80f to Color.White.copy(alpha = if (ext.isDark) 0.022f else 0.06f),
                        1.00f to Color.White.copy(alpha = if (ext.isDark) 0.028f else 0.07f), // 下方亮度改由沿邊的內緣光負責，不再用直線漸層
                    ),
                ),
        )

        // ColorOS 式邊緣：沒有描線，而是光從邊緣往內慢慢淡掉（下緣較亮、上緣幾乎沒有）
        if (borderOverride == null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .softGlassEdge(shape, ext.isDark),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (borderOverride != null) {
                        Modifier.border(borderOverride, shape)
                    } else {
                        Modifier
                    },
                ),
        )

        content()
    }
}

/**
 * iOS Glassmorphism Hero Card: translucent primary tint layered with slow ambient gradient flow,
 * diagonal top-left specular catchlight, and hairline luminous rim.
 */
@Composable
fun HeroGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(30.dp),
    shadowElevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LedgerlyTheme.colors
    val tint = ext.heroCardBg.copy(alpha = if (ext.isDark) 0.78f else 0.90f)
    val rimBrush = remember(ext.isDark, ext.brandLime) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f),
                ext.brandLime.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.04f),
            ),
            start = Offset.Zero,
            end = Offset(1000f, 900f),
        )
    }
    val catchlightSheen = remember(ext.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (ext.isDark) 0.09f else 0.14f),
                Color.Transparent,
            ),
            start = Offset.Zero,
            end = Offset(600f, 520f),
        )
    }

    Box(
        modifier = modifier
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        clip = false,
                        ambientColor = ext.heroCardBg,
                        spotColor = ext.heroCardBg,
                    )
                } else Modifier,
            )
            .clip(shape)
            .background(tint)
            .heroGradientFlow(isDark = ext.isDark)
            .background(catchlightSheen)
            .border(width = 0.75.dp, brush = rimBrush, shape = shape),
        content = content,
    )
}

/**
 * Recessed translucent well inside Hero cards for cleanly separating Stitch metric pairs.
 */
@Composable
fun GlassInsetWell(
    modifier: Modifier = Modifier,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val ext = LedgerlyTheme.colors
    val fill = ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.065f else 0.08f)
    val hairline = remember(ext.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.18f),
                Color.White.copy(alpha = 0.02f),
            ),
        )
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(width = 0.5.dp, brush = hairline, shape = shape),
        content = content,
    )
}


/**
 * ColorOS 控制中心的玻璃邊緣，放大看是兩層連在一起的光：
 * 1) 最外緣一道極細、清楚的反光（玻璃的切邊），下半圈最亮、上緣幾乎看不到；
 * 2) 緊貼在內側、往中間平滑淡出的寬柔光（玻璃厚度造成的折射），同樣偏向下方。
 * 兩層之間沒有暗縫，所以看起來是「邊緣」而不是「框線」。
 */
private fun Modifier.softGlassEdge(shape: Shape, isDark: Boolean): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }
    val aPath = path.asAndroidPath()
    fun grad(top: Float, mid: Float, low: Float, bottom: Float) = android.graphics.LinearGradient(
        0f, 0f, 0f, size.height,
        intArrayOf(
            Color.White.copy(alpha = top).toArgb(),
            Color.White.copy(alpha = mid).toArgb(),
            Color.White.copy(alpha = low).toArgb(),
            Color.White.copy(alpha = bottom).toArgb(),
        ),
        // 左右兩側：從上、下圓角往中段漸漸淡到完全沒有
        floatArrayOf(0f, 0.32f, 0.62f, 1f),
        android.graphics.Shader.TileMode.CLAMP,
    )
    val k = if (isDark) 1f else 1.6f
    // 內側折射柔光（寬、平滑）
    val glowBlur = 12.dp.toPx()
    val glow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = glowBlur * 1.4f
        maskFilter = android.graphics.BlurMaskFilter(glowBlur, android.graphics.BlurMaskFilter.Blur.NORMAL)
        shader = grad(0.035f * k, 0.006f * k, 0.014f * k, 0.09f * k)
    }
    // 外緣切邊反光（極細、清楚），旁邊再帶一點點暈開，避免像描線
    val rimW = 1.3.dp.toPx() // 裁切後可見約一半
    val rim = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = rimW
        shader = grad(0.08f * k, 0f, 0f, 0.16f * k)
    }
    val rimHalo = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = rimW * 2.4f
        maskFilter = android.graphics.BlurMaskFilter(1.6.dp.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
        shader = grad(0.035f * k, 0f, 0f, 0.08f * k)
    }
    // 淺色：白色反光在淺色背景上看不見，邊框就像消失了；加一圈淡淡的深色細線（和卡片內小卡片的邊一致）
    val lightLine = if (isDark) null else android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1.5.dp.toPx() // 裁切後可見約 0.75dp
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, size.height,
            intArrayOf(
                Color.Black.copy(alpha = 0.10f).toArgb(),
                Color.Black.copy(alpha = 0.08f).toArgb(),
                Color.Black.copy(alpha = 0.13f).toArgb(),
            ),
            floatArrayOf(0f, 0.5f, 1f),
            android.graphics.Shader.TileMode.CLAMP,
        )
    }
    onDrawBehind {
        drawIntoCanvas { c ->
            c.save()
            c.clipPath(path)
            c.nativeCanvas.drawPath(aPath, glow)
            c.nativeCanvas.drawPath(aPath, rimHalo)
            c.nativeCanvas.drawPath(aPath, rim)
            lightLine?.let { c.nativeCanvas.drawPath(aPath, it) }
            c.restore()
        }
    }
}


/**
 * 小元件（藥丸、晶片、分頁列）用的玻璃切邊：只有上緣和下緣有一點光，
 * 左右兩側往中段淡到完全沒有，和大卡片的邊緣同一套語言。
 */
fun glassEdgeBrush(isDark: Boolean): Brush {
    // 淺色：白邊在淺色卡片上看不見，改用一圈淡淡的深色細線，卡片裡的小卡片才分得出邊界
    if (!isDark) return Brush.verticalGradient(
        0.00f to Color.Black.copy(alpha = 0.07f),
        0.50f to Color.Black.copy(alpha = 0.06f),
        1.00f to Color.Black.copy(alpha = 0.10f),
    )
    val k = 1f
    return Brush.verticalGradient(
        0.00f to Color.White.copy(alpha = 0.10f * k),
        0.32f to Color.Transparent,
        0.62f to Color.Transparent,
        1.00f to Color.White.copy(alpha = 0.20f * k),
    )
}
