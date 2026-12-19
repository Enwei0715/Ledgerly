package com.enwei.ledgerly.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsSubway
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

private val intFormatter = NumberFormat.getIntegerInstance(Locale.US)
private val decimalFormatter = DecimalFormat("#,##0.##")

private data class GlyphSpoilerParticles(
    val glyphPoints: List<Offset>,
    val mistPoints: List<Offset>,
    val widthPx: Int,
    val heightPx: Int,
)

private val spoilerParticleCache = LruCache<String, GlyphSpoilerParticles>(160)

private fun buildGlyphSpoilerParticles(
    text: String,
    widthPx: Int,
    heightPx: Int,
    textSizePx: Float,
    typeface: Typeface,
): GlyphSpoilerParticles {
    val safeW = widthPx.coerceIn(48, 640)
    val safeH = heightPx.coerceIn(22, 160)
    val key = "$text|${textSizePx.roundToInt()}|$safeW|$safeH"
    spoilerParticleCache.get(key)?.let { return it }

    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = textSizePx
        this.typeface = typeface
        textAlign = Paint.Align.LEFT
    }
    val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val fm = paint.fontMetrics
    val baseline = (safeH - (fm.ascent + fm.descent)) / 2f
    canvas.drawText(text, 0f, baseline, paint)

    val pixels = IntArray(safeW * safeH)
    bmp.getPixels(pixels, 0, safeW, 0, 0, safeW, safeH)
    bmp.recycle()

    val stride = if (textSizePx >= 44f) 4 else 3
    val rawPoints = ArrayList<Offset>(96)
    for (y in 0 until safeH step stride) {
        val rowOff = y * safeW
        for (x in 0 until safeW step stride) {
            if (((pixels[rowOff + x] ushr 24) and 0xFF) > 65) {
                rawPoints.add(Offset(x.toFloat(), y.toFloat()))
            }
        }
    }

    val maxCount = 56
    val glyphPoints = if (rawPoints.isEmpty()) {
        List(18) { idx ->
            Offset(
                x = safeW * (0.08f + 0.84f * (idx / 17f)),
                y = safeH * (0.35f + ((idx * 37) % 30) / 100f),
            )
        }
    } else if (rawPoints.size > maxCount) {
        val step = rawPoints.size.toFloat() / maxCount
        List(maxCount) { i -> rawPoints[(i * step).toInt().coerceIn(0, rawPoints.lastIndex)] }
    } else {
        rawPoints
    }

    // Create deterministic floating stardust positions dispersed inside the text bounds
    val mistPoints = glyphPoints.mapIndexed { idx, pt ->
        val seedA = ((idx * 73 + 19) % 100) / 100f - 0.5f
        val seedB = ((idx * 41 + 53) % 100) / 100f - 0.5f
        val mx = (pt.x + seedA * safeW * 0.14f).coerceIn(3f, (safeW - 3f).coerceAtLeast(3f))
        val my = (safeH * 0.5f + seedB * safeH * 0.56f).coerceIn(3f, (safeH - 3f).coerceAtLeast(3f))
        Offset(mx, my)
    }

    return GlyphSpoilerParticles(glyphPoints, mistPoints, safeW, safeH).also {
        spoilerParticleCache.put(key, it)
    }
}

/**
 * Frameless/boxless glyph-to-particle dissolve effect: digits dissolve directly into drifting
 * micro-particles (no background pill or border) and smoothly reassemble back into numerals.
 * Maintains exact text dimensions so toggling produces 0px layout shift.
 */
@Composable
private fun FramelessParticleMoney(
    text: String,
    masked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.CenterStart,
    minFontSize: TextUnit = 10.sp,
    moteColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val density = LocalDensity.current
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val progress = remember { Animatable(if (masked) 1f else 0f) }
    var particles by remember { mutableStateOf<GlyphSpoilerParticles?>(null) }

    val baseTypeface = remember(style.fontWeight) {
        val weight = style.fontWeight?.weight ?: FontWeight.Normal.weight
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            Typeface.create(Typeface.SANS_SERIF, weight, false)
        } else {
            Typeface.SANS_SERIF
        }
    }

    val textSizePx = with(density) { style.fontSize.toPx() }.coerceIn(16f, 110f)

    LaunchedEffect(masked, text, boxSize) {
        val w = boxSize.width
        val h = boxSize.height
        if (w <= 0 || h <= 0) return@LaunchedEffect
        val target = if (masked) 1f else 0f
        if (masked || abs(progress.value - target) > 0.01f) {
            particles = withContext(Dispatchers.Default) {
                buildGlyphSpoilerParticles(text, w, h, textSizePx, baseTypeface)
            }
        }
        if (abs(progress.value - target) > 0.01f) {
            progress.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = if (masked) 460 else 420,
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            progress.snapTo(target)
        }
    }

    val p = progress.value
    val textAlpha = (1f - (p / 0.42f)).coerceIn(0f, 1f)
    val particleAlpha = ((p - 0.08f) / 0.34f).coerceIn(0f, 1f)

    val driftPhase by if (particleAlpha > 0.02f) {
        val inf = rememberInfiniteTransition(label = "frameless_particle_drift")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "frameless_particle_phase",
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    Box(
        modifier = modifier.onSizeChanged { boxSize = it },
        contentAlignment = contentAlignment,
    ) {
        // Hidden layout anchor guarantees 0px shift across all states
        FitText(
            text = text,
            style = style,
            color = color,
            minFontSize = minFontSize,
            modifier = Modifier.graphicsLayer { alpha = 0f },
        )

        if (textAlpha > 0.005f) {
            FitText(
                text = text,
                style = style,
                color = color,
                minFontSize = minFontSize,
                modifier = Modifier.graphicsLayer { alpha = textAlpha },
            )
        }

        val cloud = particles
        if (particleAlpha > 0.01f && cloud != null) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val sx = if (cloud.widthPx > 0) size.width / cloud.widthPx.toFloat() else 1f
                val sy = if (cloud.heightPx > 0) size.height / cloud.heightPx.toFloat() else 1f
                val scatter = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                val dotColor = if (p > 0.65f) moteColor else color
                val n = minOf(cloud.glyphPoints.size, cloud.mistPoints.size)
                for (i in 0 until n) {
                    val gp = cloud.glyphPoints[i]
                    val mp = cloud.mistPoints[i]
                    val delay = ((i.toFloat() / n.coerceAtLeast(1)) * 0.24f)
                    val localT = ((p - delay) / (1f - 0.24f)).coerceIn(0f, 1f)
                    val smoothT = localT * localT * (3f - 2f * localT)

                    val driftX = sin(driftPhase + i * 0.85f) * 2.2f * p
                    val driftY = cos(driftPhase * 1.15f + i * 1.25f) * 2.0f * p
                    val swirlAngle = ((i * 137.5f) % 360f) * (PI / 180.0).toFloat()
                    val swirl = scatter * (4.5f + (i % 4) * 1.6f)

                    val cx = (gp.x + (mp.x - gp.x) * smoothT) * sx + cos(swirlAngle) * swirl + driftX
                    val cy = (gp.y + (mp.y - gp.y) * smoothT) * sy + sin(swirlAngle) * swirl + driftY

                    val twinkle = 0.42f + 0.36f * (0.5f + 0.5f * sin(driftPhase * 1.3f + i * 1.6f))
                    val alpha = (particleAlpha * twinkle).coerceIn(0f, 0.86f)
                    val radius = (1.06f + (i % 3) * 0.22f).dp.toPx() * (1f + 0.14f * scatter)
                    drawCircle(
                        color = dotColor.copy(alpha = alpha),
                        radius = radius,
                        center = Offset(cx, cy),
                    )
                }
            }
        }
    }
}

fun formatNt(
    amount: Double,
    signed: Boolean = false,
    masked: Boolean = false,
    currencySymbol: String = "NT$",
): String {
    if (masked) return "$currencySymbol ••••••"
    val cents = Math.round(amount * 100.0)
    val formatted = amountText(cents)
    return when {
        cents < 0 -> "-$currencySymbol $formatted"
        signed && cents > 0 -> "+$currencySymbol $formatted"
        else -> "$currencySymbol $formatted"
    }
}

fun formatNtPrice(amount: Double, currencySymbol: String = "NT$"): String {
    return "$currencySymbol ${decimalFormatter.format(amount)}"
}

fun formatPlainNumber(amount: Double, signed: Boolean = false): String {
    val cents = Math.round(amount * 100.0)
    val formatted = amountText(cents)
    return when {
        cents < 0 -> "-$formatted"
        signed && cents > 0 -> "+$formatted"
        else -> formatted
    }
}

/** 整數金額照舊不帶小數；有小數（如 12.5、0.99）才顯示，最多兩位 */
private fun amountText(cents: Long): String {
    val a = abs(cents)
    val whole = intFormatter.format(a / 100)
    val frac = a % 100
    return when {
        frac == 0L -> whole
        frac % 10 == 0L -> "$whole.${frac / 10}"
        else -> "$whole.${frac.toString().padStart(2, '0')}"
    }
}

fun iconForKey(key: String): ImageVector = when (key) {
    "local_cafe", "coffee" -> Icons.Rounded.LocalCafe
    "directions_subway", "transit", "commute" -> Icons.Rounded.DirectionsSubway
    "shopping_bag", "shopping", "groceries" -> Icons.Rounded.ShoppingBag
    "payments", "salary", "income" -> Icons.Rounded.Payments
    "swap_horiz", "transfer" -> Icons.Rounded.SwapHoriz
    "restaurant", "food", "dining" -> Icons.Rounded.Restaurant
    "devices", "electronics" -> Icons.Rounded.Devices
    "train", "rail" -> Icons.Rounded.Train
    "autorenew", "recurring" -> Icons.Rounded.Autorenew
    "storefront" -> Icons.Rounded.Storefront
    "movie", "leisure" -> Icons.Rounded.Movie
    "atm", "cash" -> Icons.Rounded.LocalAtm
    "local_drink", "drink" -> Icons.Rounded.LocalDrink
    "wallet", "ewallet" -> Icons.Rounded.AccountBalanceWallet
    "account_balance", "bank" -> Icons.Rounded.AccountBalance
    "credit_card", "card" -> Icons.Rounded.CreditCard
    "group", "loan", "iou" -> Icons.Rounded.Group
    "music_note" -> Icons.Rounded.MusicNote
    "shopping_cart" -> Icons.Rounded.ShoppingCart
    "savings" -> Icons.Rounded.Savings
    "brokerage", "stock" -> Icons.AutoMirrored.Rounded.ShowChart
    "home", "housing" -> Icons.Rounded.Home
    "medical", "health" -> Icons.Rounded.LocalHospital
    "insurance" -> Icons.Rounded.Shield
    "school", "education" -> Icons.Rounded.School
    "gift" -> Icons.Rounded.CardGiftcard
    "flight", "travel" -> Icons.Rounded.Flight
    "pets" -> Icons.Rounded.Pets
    "receipt", "tax" -> Icons.Rounded.Receipt
    "car" -> Icons.Rounded.DirectionsCar
    "category", "other" -> Icons.Rounded.Category
    else -> Icons.Rounded.Payments
}

/**
 * Displays arbitrary text (balances, percentages, ratios) with a frameless glyph-to-particle
 * dissolve cloud and 0px layout shift on privacy toggle.
 */
@Composable
fun SpoilerText(
    text: String,
    masked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.CenterStart,
    minFontSize: TextUnit = 10.sp,
    moteColor: Color = color.copy(alpha = 0.86f),
) {
    FramelessParticleMoney(
        text = text,
        masked = masked,
        style = style,
        color = color,
        modifier = modifier,
        contentAlignment = contentAlignment,
        minFontSize = minFontSize,
        moteColor = moteColor,
    )
}

/**
 * Displays formatted monetary amount or a frameless glyph-to-particle dissolve cloud
 * with 0px layout shift on privacy toggle.
 */
@Composable
fun SpoilerMoneyText(
    amount: Double,
    masked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    signed: Boolean = false,
    compact: Boolean = false,
) {
    val strings = LedgerlyStringsCurrent
    val formatted = if (compact) strings.compact(amount, masked = false) else strings.money(amount, signed = signed, masked = false)
    FramelessParticleMoney(
        text = formatted,
        masked = masked,
        style = style,
        color = color,
        modifier = modifier,
    )
}

/**
 * iOS-style rolling tabular balance counter with frameless glyph-to-particle dissolve overlay
 * (0px layout shift on privacy toggle).
 */
@Composable
fun AnimatedMoneyText(
    amount: Double,
    masked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    signed: Boolean = false,
    compact: Boolean = false,
    /** true：停下來後也只顯示整數（主頁用） */
    wholeNumbers: Boolean = false,
) {
    val strings = LedgerlyStringsCurrent
    val animatedValue by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.90f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "hero_money_roll",
    )
    // 數字跑動時只顯示整數，不會閃過一串小數；停下來後才顯示實際金額（有小數才帶小數）
    val shown = if (!wholeNumbers && kotlin.math.abs(animatedValue - amount.toFloat()) < 0.005f) amount else kotlin.math.round(if (kotlin.math.abs(animatedValue - amount.toFloat()) < 0.005f) amount.toFloat() else animatedValue).toDouble()
    val formatted = if (compact) {
        strings.compact(shown, masked = false)
    } else {
        strings.money(shown, signed = signed, masked = false)
    }
    FramelessParticleMoney(
        text = formatted,
        masked = masked,
        style = style,
        color = color,
        modifier = modifier,
    )
}
