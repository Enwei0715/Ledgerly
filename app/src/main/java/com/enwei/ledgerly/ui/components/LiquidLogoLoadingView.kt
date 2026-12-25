package com.enwei.ledgerly.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import com.enwei.ledgerly.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Logo 液體感 Loading 動畫。
 *
 * 一個循環：
 *  1. 從右上端點沿著 logo 線條慢慢繞到中右端點（drawDuration）
 *  2. 停留（holdDuration）
 *  3. 像液體被吸回去一樣，前端膨脹成液滴、沿原路流回右上（retractDuration）
 *  4. 液滴在右上回彈（restDuration），接著下一輪；回彈會延續到下一輪開頭
 *
 * 不依賴任何第三方套件，Kotlin/Java 專案都可以直接用。
 */
class LiquidLogoLoadingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // ---------- 可調參數 ----------
    var drawDuration = 1600L
    var holdDuration = 150L
    var retractDuration = 950L
    var restDuration = 150L
    /** 液滴膨脹量，0 = 沒有液體效果，建議 0.25 ~ 0.5 */
    var liquidAmount = 0.38f
    /** 底軌透明度，0 = 不顯示底軌 */
    /** 底軌透明度，0 = 不顯示底軌 */
    var trackAlpha = 0.10f
        set(value) { field = value.coerceIn(0f, 1f); invalidate() }
    /** 是否循環播放；false 時跑完一圈自動停止並回呼 */
    var loop = true
    var onFirstCycleFinished: (() -> Unit)? = null
    private var firstCycleNotified = false

    // ---------- Logo 路徑資料（2048 x 2048 座標，已和原圖對齊）----------
    private val path = Path().apply {
        moveTo(1680f, 477f)
        cubicTo(1325f, 466f, 1177f, 636f, 1092f, 933f)
        cubicTo(1044f, 1166f, 959f, 1569f, 678f, 1569f)
        cubicTo(509f, 1569f, 366f, 1431f, 366f, 1256f)
        cubicTo(366f, 1071f, 509f, 943f, 678f, 943f)
        cubicTo(869f, 943f, 1060f, 1076f, 1256f, 1076f)
        cubicTo(1410f, 1076f, 1505f, 996f, 1564f, 890f)
    }

    /** 沿線條從右上到中右，從原圖取樣的顏色 */
    private val stops = intArrayOf(
        0xFFFF6468.toInt(), 0xFFB244AA.toInt(), 0xFF9740D0.toInt(), 0xFF574BE5.toInt(),
        0xFF3472E4.toInt(), 0xFF169FEE.toInt(), 0xFF00C3F7.toInt(), 0xFF09BFF9.toInt(),
        0xFF4A46E5.toInt(), 0xFF3177E9.toInt(), 0xFF09B3F6.toInt(), 0xFF00CBF7.toInt(),
        0xFF1599EB.toInt(), 0xFF3A5BE6.toInt(), 0xFF5A3DE8.toInt(), 0xFF8B39D8.toInt(),
        0xFFFF6B6B.toInt()
    )

    private val pm = PathMeasure(path, false)
    private val total = pm.length
    private val pieceLen = total / PIECES
    private val pieces = Array(PIECES) { i ->
        Path().also { pm.getSegment(i * pieceLen, (i + 1) * pieceLen, it, true) }
    }
    private val pieceColors = IntArray(PIECES) { i -> colorAt((i + 0.5f) / PIECES) }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val tmpPath = Path()
    private val pos = FloatArray(2)

    private var trackBitmap: Bitmap? = null
    private var scale = 1f
    private var offX = 0f
    private var offY = 0f

    private var running = false
    private var startTime = 0L

    init {
        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.LiquidLogoLoadingView, defStyleAttr, 0)
            drawDuration = a.getInt(R.styleable.LiquidLogoLoadingView_lll_drawDuration, drawDuration.toInt()).toLong()
            holdDuration = a.getInt(R.styleable.LiquidLogoLoadingView_lll_holdDuration, holdDuration.toInt()).toLong()
            retractDuration = a.getInt(R.styleable.LiquidLogoLoadingView_lll_retractDuration, retractDuration.toInt()).toLong()
            restDuration = a.getInt(R.styleable.LiquidLogoLoadingView_lll_restDuration, restDuration.toInt()).toLong()
            liquidAmount = a.getFloat(R.styleable.LiquidLogoLoadingView_lll_liquidAmount, liquidAmount)
            trackAlpha = a.getFloat(R.styleable.LiquidLogoLoadingView_lll_trackAlpha, trackAlpha)
            a.recycle()
        }
        if (contentDescription == null) contentDescription = com.enwei.ledgerly.ui.bi("載入中", "Loading")
    }

    // ---------- 尺寸 ----------
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val def = (160 * resources.displayMetrics.density).roundToInt()
        setMeasuredDimension(resolveSize(def, widthMeasureSpec), resolveSize(def, heightMeasureSpec))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val cw = (w - paddingLeft - paddingRight).toFloat()
        val ch = (h - paddingTop - paddingBottom).toFloat()
        scale = min(cw / BOX_W, ch / BOX_H)
        offX = paddingLeft + (cw - BOX_W * scale) / 2f - BOX_X * scale
        offY = paddingTop + (ch - BOX_H * scale) / 2f - BOX_Y * scale
        buildTrackBitmap(w, h)
    }

    /** 底軌只畫一次：不透明畫進 Bitmap，繪製時再整體套透明度，接縫不會疊色 */
    private fun buildTrackBitmap(w: Int, h: Int) {
        trackBitmap?.recycle()
        trackBitmap = null
        if (w <= 0 || h <= 0) return
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.translate(offX, offY)
        c.scale(scale, scale)
        drawRange(c, 0f, total)
        trackBitmap = bmp
    }

    // ---------- 生命週期：看得到才跑 ----------
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateRunning()
    }

    override fun onDetachedFromWindow() {
        running = false
        super.onDetachedFromWindow()
        trackBitmap?.recycle()
        trackBitmap = null
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        updateRunning()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        updateRunning()
    }

    private fun updateRunning() {
        val shouldRun = isAttachedToWindow && isShown && windowVisibility == VISIBLE
        if (shouldRun && !running) {
            running = true
            startTime = SystemClock.uptimeMillis()
            if (trackBitmap == null && width > 0) buildTrackBitmap(width, height)
            postInvalidateOnAnimation()
        } else if (!shouldRun) {
            running = false
        }
    }

    // ---------- 繪製 ----------
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cycle = drawDuration + holdDuration + retractDuration + restDuration
        val rawT = SystemClock.uptimeMillis() - startTime
        val t = if (!loop && rawT >= cycle) {
            running = false
            if (!firstCycleNotified) {
                firstCycleNotified = true
                post { onFirstCycleFinished?.invoke() }
            }
            (cycle - 1L).coerceAtLeast(0L)
        } else {
            rawT
        }

        trackBitmap?.takeIf { !it.isRecycled }?.let {
            if (trackAlpha > 0f) {
                bitmapPaint.alpha = (trackAlpha * 255).roundToInt()
                canvas.drawBitmap(it, 0f, 0f, bitmapPaint)
            }
        }

        computeFrame(t)
        val headD = frameHead * total

        canvas.save()
        canvas.translate(offX, offY)
        canvas.scale(scale, scale)
        drawBlob(canvas, headD, frameHeadScale, -1, total)   // 先畫：交叉處會被前段蓋住
        if (headD > 0.5f) drawRange(canvas, 0f, headD)
        drawBlob(canvas, 0f, frameTailScale, +1, headD)       // 右上液滴在最上層
        canvas.restore()

        if (running) postInvalidateOnAnimation()
    }

    private var frameHead = 0f
    private var frameHeadScale = 1f
    private var frameTailScale = 1f

    private fun computeFrame(ms: Long) {
        val cycle = drawDuration + holdDuration + retractDuration + restDuration
        val t = (ms % cycle).toFloat()
        val d = drawDuration.toFloat()
        val hEnd = d + holdDuration
        val rEnd = hEnd + retractDuration
        frameHeadScale = 1f
        frameTailScale = 1f
        when {
            t < d -> {                         // 1. 從右上慢慢繞到中右
                val p = t / d
                frameHead = easeInOutCubic(p)
                frameHeadScale = 1f + 0.10f * sin(PI.toFloat() * p)
                frameTailScale = 1f + wobble(t + restDuration)
            }
            t < hEnd -> frameHead = 1f         // 2. 停留
            t < rEnd -> {                      // 3. 液體回流到右上
                val p = (t - hEnd) / retractDuration
                frameHead = 1f - easeInOutCubic(p)
                frameHeadScale = 1f + liquidAmount * (1f - (1f - p) * (1f - p))
            }
            else -> {                          // 4. 液滴回彈
                frameHead = 0f
                frameHeadScale = 1f + wobble(t - rEnd)
            }
        }
    }

    /** 阻尼回彈：液滴落定時的抖動 */
    private fun wobble(tau: Float): Float =
        liquidAmount * exp(-tau / 180f) * cos(2f * PI.toFloat() * tau / 300f)

    /** 畫路徑 [a, b] 範圍。由尾往頭畫，讓前段（斜線）在交叉處蓋住後段，和原 logo 一樣 */
    private fun drawRange(c: Canvas, a: Float, b: Float) {
        for (i in PIECES - 1 downTo 0) {
            val s = maxOf(a, i * pieceLen)
            val e = minOf(b, (i + 1) * pieceLen)
            if (e <= s) continue
            strokePaint.color = pieceColors[i]
            if (s == i * pieceLen && e == (i + 1) * pieceLen) {
                c.drawPath(pieces[i], strokePaint)
            } else {
                tmpPath.rewind()
                pm.getSegment(s, e, tmpPath, true)
                c.drawPath(tmpPath, strokePaint)
            }
        }
    }

    /** 液滴 + 漸細的頸部，讓膨脹處平滑接回線身 */
    private fun drawBlob(c: Canvas, d: Float, blobScale: Float, dir: Int, limit: Float) {
        if (abs(blobScale - 1f) < 0.003f) return
        fillPaint.color = colorAt(d / total)
        for (k in NECK_STEPS downTo 0) {
            val dd = (d + dir * k * NECK_LEN / NECK_STEPS).coerceIn(0f, limit)
            val fall = 0.5f * (1f + cos(PI.toFloat() * k / NECK_STEPS))
            pm.getPosTan(dd, pos, null)
            c.drawCircle(pos[0], pos[1], RADIUS * (1f + (blobScale - 1f) * fall), fillPaint)
        }
    }

    private fun colorAt(fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f) * (stops.size - 1)
        val i = min(stops.size - 2, floor(f).toInt())
        val k = f - i
        val a = stops[i]
        val b = stops[i + 1]
        return Color.argb(
            255,
            (Color.red(a) + (Color.red(b) - Color.red(a)) * k).roundToInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * k).roundToInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).roundToInt()
        )
    }

    private fun easeInOutCubic(t: Float): Float =
        if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f

    private companion object {
        const val STROKE = 148f
        const val RADIUS = STROKE / 2f
        const val PIECES = 144
        const val NECK_STEPS = 12
        const val NECK_LEN = RADIUS * 2.6f
        // logo 外框（含液滴膨脹空間），座標系 2048 x 2048
        const val PAD = RADIUS * 1.5f
        const val BOX_X = 366f - PAD
        const val BOX_Y = 466f - PAD
        const val BOX_W = (1680f - 366f) + 2f * PAD
        const val BOX_H = (1569f - 466f) + 2f * PAD
    }
}
