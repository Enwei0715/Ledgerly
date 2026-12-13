package com.enwei.ledgerly.ui.effects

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

private class GlassOffsetHolder(var offset: Offset = Offset.Zero)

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

data class LiquidGlassContext(
    val backdropLayer: GraphicsLayer?,
    val rootCoords: LayoutCoordinates?,
    val recordingFlag: GlassRecordingFlag = GlassRecordingFlag(false),
)

val LocalLiquidGlassContext = compositionLocalOf { LiquidGlassContext(null, null) }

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
    if (!active) {
        val disabledCtx = remember { LiquidGlassContext(null, null) }
        CompositionLocalProvider(LocalLiquidGlassContext provides disabledCtx) {
            Box(modifier = modifier) {
                content(Modifier)
            }
        }
        return
    }
    val layer = rememberGraphicsLayer()
    val recordingFlag = remember { GlassRecordingFlag(false) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    CompositionLocalProvider(
        LocalLiquidGlassContext provides LiquidGlassContext(layer, rootCoords, recordingFlag),
    ) {
        Box(
            modifier = modifier.onGloballyPositioned { rootCoords = it },
        ) {
            val sourceMod = Modifier.drawWithContent {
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
            Color(0xFF1F2421).copy(alpha = 0.42f)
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
                0.00f to Color.White.copy(alpha = if (isPureGlass) 0.22f else 0.18f),
                0.18f to Color.White.copy(alpha = if (isPureGlass) 0.11f else 0.09f),
                0.82f to Color.White.copy(alpha = if (isPureGlass) 0.11f else 0.09f),
                1.00f to Color.White.copy(alpha = if (isPureGlass) 0.28f else 0.24f),
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = 0.62f),
                0.18f to Color.White.copy(alpha = 0.34f),
                0.82f to Color.White.copy(alpha = 0.34f),
                1.00f to Color.White.copy(alpha = 0.78f),
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .onGloballyPositioned { coords ->
                val root = glassCtx.rootCoords
                offsetHolder.offset = if (root != null && root.isAttached && coords.isAttached) {
                    runCatching {
                        root.localPositionOf(coords, Offset.Zero)
                    }.getOrElse { coords.positionInRoot() }
                } else {
                    coords.positionInRoot()
                }
            },
    ) {
        val layer = glassCtx.backdropLayer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && layer != null && !powerSave && blurPx > 0.5f) {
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
                .background(Color.White.copy(alpha = if (ext.isDark) 0.032f else 0.11f)),
        )
        if (showGlossyHighlight) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.White.copy(alpha = if (ext.isDark) 0.025f else 0.10f),
                            0.05f to Color.Transparent,
                            0.90f to Color.Transparent,
                            1.00f to Color.White.copy(alpha = if (ext.isDark) 0.075f else 0.24f),
                        ),
                    ),
            )
        }

        // Soft ColorOS rim border
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (borderOverride != null) {
                        Modifier.border(borderOverride, shape)
                    } else {
                        Modifier.border(width = 0.9.dp, brush = specularBrush, shape = shape)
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
            Color(0xFF1F2421).copy(alpha = 0.42f)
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
                0.00f to Color.White.copy(alpha = if (isPureGlass) 0.22f else 0.18f),
                0.18f to Color.White.copy(alpha = if (isPureGlass) 0.11f else 0.09f),
                0.82f to Color.White.copy(alpha = if (isPureGlass) 0.11f else 0.09f),
                1.00f to Color.White.copy(alpha = if (isPureGlass) 0.28f else 0.24f),
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = 0.62f),
                0.18f to Color.White.copy(alpha = 0.34f),
                0.82f to Color.White.copy(alpha = 0.34f),
                1.00f to Color.White.copy(alpha = 0.78f),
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
                if (enableLiveBackdrop) {
                    Modifier.onGloballyPositioned { coords ->
                        val root = glassCtx.rootCoords
                        offsetHolder.offset = if (root != null && root.isAttached && coords.isAttached) {
                            runCatching {
                                root.localPositionOf(coords, Offset.Zero)
                            }.getOrElse { coords.positionInRoot() }
                        } else {
                            coords.positionInRoot()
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
                .background(Color.White.copy(alpha = if (ext.isDark) 0.032f else 0.11f)),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = if (ext.isDark) 0.025f else 0.10f),
                        0.05f to Color.Transparent,
                        0.90f to Color.Transparent,
                        1.00f to Color.White.copy(alpha = if (ext.isDark) 0.075f else 0.24f),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (borderOverride != null) {
                        Modifier.border(borderOverride, shape)
                    } else {
                        Modifier.border(width = 0.9.dp, brush = rimBrush, shape = shape)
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
