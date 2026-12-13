package com.enwei.ledgerly.ui.effects

import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
    fun lenSq() = x * x + y * y + z * z
    fun len() = sqrt(lenSq())
    fun normalized(): Vec3 {
        val l = len()
        return if (l > 1e-6f) Vec3(x / l, y / l, z / l) else Vec3(0f, 1f, 0f)
    }
}

private data class Quat(val x: Float, val y: Float, val z: Float, val w: Float) {
    fun conjugate() = Quat(-x, -y, -z, w)
    fun normalized(): Quat {
        val l = sqrt(x * x + y * y + z * z + w * w)
        return if (l > 1e-6f) Quat(x / l, y / l, z / l, w / l) else IDENTITY
    }
    operator fun times(b: Quat) = Quat(
        w * b.x + x * b.w + y * b.z - z * b.y,
        w * b.y - x * b.z + y * b.w + z * b.x,
        w * b.z + x * b.y - y * b.x + z * b.w,
        w * b.w - x * b.x - y * b.y - z * b.z,
    )
    fun rotate(v: Vec3): Vec3 {
        val ux = y * v.z - z * v.y
        val uy = z * v.x - x * v.z
        val uz = x * v.y - y * v.x
        val uvx = y * uz - z * uy
        val uvy = z * ux - x * uz
        val uvz = x * uy - y * ux
        return Vec3(
            v.x + 2f * (w * ux + uvx),
            v.y + 2f * (w * uy + uvy),
            v.z + 2f * (w * uz + uvz),
        )
    }
    companion object {
        val IDENTITY = Quat(0f, 0f, 0f, 1f)
        fun fromAxisAngle(axis: Vec3, angle: Float): Quat {
            val half = angle * 0.5f
            val s = sin(half)
            return Quat(axis.x * s, axis.y * s, axis.z * s, cos(half))
        }
        fun fromEulerXYZ(rx: Float, ry: Float, rz: Float): Quat {
            val qx = fromAxisAngle(Vec3(1f, 0f, 0f), rx)
            val qy = fromAxisAngle(Vec3(0f, 1f, 0f), ry)
            val qz = fromAxisAngle(Vec3(0f, 0f, 1f), rz)
            return (qx * qy * qz).normalized()
        }
    }
}

private fun convexHull2D(points: List<Offset>): List<Offset> {
    if (points.size <= 3) return points
    val sorted = points.sortedWith(compareBy<Offset> { it.x }.thenBy { it.y })
    fun cross(o: Offset, a: Offset, b: Offset): Float =
        (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)

    val lower = ArrayList<Offset>(sorted.size)
    for (p in sorted) {
        while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0f) {
            lower.removeAt(lower.lastIndex)
        }
        lower.add(p)
    }
    val upper = ArrayList<Offset>(sorted.size)
    for (p in sorted.asReversed()) {
        while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0f) {
            upper.removeAt(upper.lastIndex)
        }
        upper.add(p)
    }
    lower.removeAt(lower.lastIndex)
    upper.removeAt(upper.lastIndex)
    return lower + upper
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k,
    )
}

/**
 * True 3D rigid-body coin drop + Euler's disk physics & perspective cylinder renderer
 * ported 1-to-1 from Stitch `0. 歡迎動畫與新手引導` (`playCoinDrop3D()`):
 * - Rigid-body 600Hz impulse + Coulomb friction solver across 64 rim contact points
 * - Perspective camera (`pos = (0, 6.2, 13.5)`, `fov = 30°`) tracking coin landing
 * - Perspective floor shadow projected from directional light + floor radial gold/lime glow
 * - 3D cylinder rim shading, bevel caps, and perspective-warped `$` emblem
 */
@Composable
fun WelcomeCoinStage(
    onSettled: () -> Unit = {},
    replayTrigger: Int = 0,
    soundEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalLedgerlyHaptics.current

    var tapGeneration by remember { mutableIntStateOf(0) }
    val runKey = replayTrigger * 1000 + tapGeneration

    val gw = 9.8f * 1.7f
    val h0 = 3.6f
    val coinR = 0.68f
    val coinTh = 0.20f
    val eRest = 0.45f
    val mass = 1f
    val ixz = mass * (3f * coinR * coinR + coinTh * coinTh) / 12f
    val iy = mass * coinR * coinR / 2f
    val mu = 0.45f
    val hz = 600f
    val vmax = sqrt(2f * gw * h0)

    val ringCount = 32
    val topLocal = remember {
        List(ringCount) { i ->
            val a = (i.toFloat() / ringCount) * (2f * PI.toFloat())
            Vec3(coinR * cos(a), coinTh * 0.5f, coinR * sin(a))
        }
    }
    val botLocal = remember {
        List(ringCount) { i ->
            val a = (i.toFloat() / ringCount) * (2f * PI.toFloat())
            Vec3(coinR * cos(a), -coinTh * 0.5f, coinR * sin(a))
        }
    }
    val rimContacts = remember(topLocal, botLocal) { topLocal + botLocal }

    val dollarPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#FFF7E6")
            textAlign = Paint.Align.CENTER
            textSize = 150f
            isFakeBoldText = true
        }
    }

    var coinPos by remember(runKey) { mutableStateOf(Vec3(0f, h0, -1.5f)) }
    var coinQuat by remember(runKey) { mutableStateOf(Quat.fromEulerXYZ(0.4f, 0f, 0.2f)) }
    var lookTarget by remember(runKey) { mutableStateOf(Vec3(0f, 1.15f, -1.5f)) }
    var glowOpacity by remember(runKey) { mutableFloatStateOf(0f) }

    LaunchedEffect(runKey) {
        var pos = Vec3(0f, h0, -1.5f)
        var vel = Vec3(0f, 0f, 0f)
        var omega = Vec3(5.2f, 0.5f, 1.4f)
        var q = Quat.fromEulerXYZ(0.4f, 0f, 0.2f)
        var look = Vec3(0f, 1.15f, -1.5f)
        var stillSec = 0f
        var bounceIdx = 0
        var lastImpactMs = 0L
        var lastNs = 0L
        var phase = 0
        var glowElapsed = 0f
        var notifiedSettled = false

        fun invInertiaWorld(v: Vec3): Vec3 {
            val b = q.conjugate().rotate(v)
            val scaled = Vec3(b.x / ixz, b.y / iy, b.z / ixz)
            return q.rotate(scaled)
        }

        fun stepPhysics(h: Float, nowMs: Long): Boolean {
            vel = vel.copy(y = vel.y - gw * h)
            pos += vel * h
            val wl = omega.len()
            if (wl > 1e-6f) {
                val dq = Quat.fromAxisAngle(omega * (1f / wl), wl * h)
                q = (dq * q).normalized()
            }

            var minY = 0f
            var touch = false
            var maxImp = 0f
            val normal = Vec3(0f, 1f, 0f)

            for (it in 0 until 2) {
                for (pb in rimContacts) {
                    val rel = q.rotate(pb)
                    val py = pos.y + rel.y
                    if (py >= 0f) continue
                    touch = true
                    if (py < minY) minY = py

                    val vp = vel + omega.cross(rel)
                    val vn = vp.y
                    if (vn >= 0f) continue

                    val rn = rel.cross(normal)
                    val kn = 1f / mass + normal.dot(invInertiaWorld(rn).cross(rel))
                    val e = if (-vn > 0.6f) eRest else 0f
                    val jn = -(1f + e) * vn / kn
                    vel += normal * (jn / mass)
                    omega += invInertiaWorld(rn * jn)
                    if (it == 0 && -vn > maxImp) maxImp = -vn

                    val vp2 = vel + omega.cross(rel)
                    val vt = Vec3(vp2.x, 0f, vp2.z)
                    val vtl = vt.len()
                    if (vtl > 1e-5f) {
                        val tdir = vt * (1f / vtl)
                        val rt = rel.cross(tdir)
                        val kt = 1f / mass + tdir.dot(invInertiaWorld(rt).cross(rel))
                        val jt = min(vtl / kt, mu * jn)
                        vel -= tdir * (jt / mass)
                        omega += invInertiaWorld(rt * (-jt))
                    }
                }
            }

            if (minY < 0f) pos = pos.copy(y = pos.y - minY * 0.9f)
            if (touch) {
                omega *= (1f - 0.9f * h)
                vel = vel.copy(x = vel.x * (1f - 3.5f * h), z = vel.z * (1f - 0.6f * h))
                pos = pos.copy(x = pos.x * (1f - 1.8f * h))
            }
            if (maxImp > 0.55f && nowMs - lastImpactMs > 85L && bounceIdx < 3) {
                lastImpactMs = nowMs
                val k = min(1f, maxImp / vmax)
                when (bounceIdx) {
                    0 -> if (k > 0.45f) haptics.rigidImpact() else haptics.softImpact()
                    1 -> haptics.softImpact()
                    else -> haptics.lightImpact()
                }
                bounceIdx++
            }
            return touch
        }

        while (true) {
            val finished = withFrameNanos { nowNs ->
                if (lastNs == 0L) {
                    lastNs = nowNs
                    return@withFrameNanos false
                }
                val dt = ((nowNs - lastNs).coerceIn(1L, 33_000_000L)) / 1_000_000_000f
                lastNs = nowNs
                val nowMs = nowNs / 1_000_000L

                if (phase == 0) {
                    val substeps = max(1, kotlin.math.ceil(dt * hz).toInt())
                    val subDt = dt / substeps
                    var touch = false
                    for (k in 0 until substeps) {
                        if (stepPhysics(subDt, nowMs)) touch = true
                    }
                    val upY = abs(q.rotate(Vec3(0f, 1f, 0f)).y)
                    val calm = vel.len() < 0.05f && omega.len() < 0.25f && upY > 0.995f && touch
                    stillSec = if (calm) stillSec + dt else 0f
                    if (stillSec > 0.25f) {
                        phase = 1
                        glowElapsed = 0f
                        if (!notifiedSettled) {
                            notifiedSettled = true
                            onSettled()
                        }
                    }
                    look = Vec3(
                        look.x + (pos.x - look.x) * min(1f, dt * 6f),
                        1.15f,
                        look.z + (pos.z * 0.85f - look.z) * min(1f, dt * 3f),
                    )
                    coinPos = pos
                    coinQuat = q
                    lookTarget = look
                    false
                } else {
                    glowElapsed += dt
                    val t = min(1f, glowElapsed / 0.9f)
                    glowOpacity = 0.85f * t * (2f - t)
                    t >= 1f
                }
            }
            if (finished) break
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    haptics.softImpact()
                    tapGeneration++
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val camPos = Vec3(0f, 4.8f, 9.2f)
            val forward = (lookTarget - camPos).normalized()
            val right = forward.cross(Vec3(0f, 1f, 0f)).normalized()
            val up = right.cross(forward)
            val f = 1f / tan((16.0 * PI / 180.0)).toFloat() // half of 32 deg FOV
            val halfH = h * 0.5f
            val halfW = w * 0.5f

            fun project(p: Vec3): Offset? {
                val rel = p - camPos
                val zCam = rel.dot(forward)
                if (zCam <= 0.1f) return null
                val xCam = rel.dot(right)
                val yCam = rel.dot(up)
                val sx = halfW + (xCam * f / zCam) * halfH
                val sy = halfH - (yCam * f / zCam) * halfH
                return Offset(sx, sy)
            }

            // 1. Directional Light Floor Shadow (PCF soft-shadow look via 2D convex hull of rim rays)
            val lightPos = Vec3(0.4f, 12f, 1.5f)
            val shadowPts = rimContacts.mapNotNull { pb ->
                val wp = coinPos + coinQuat.rotate(pb)
                val floorPt = if (wp.y <= 0.001f) {
                    Vec3(wp.x, 0f, wp.z)
                } else {
                    val s = lightPos.y / (lightPos.y - wp.y).coerceAtLeast(0.1f)
                    Vec3(
                        lightPos.x + s * (wp.x - lightPos.x),
                        0f,
                        lightPos.z + s * (wp.z - lightPos.z),
                    )
                }
                project(floorPt)
            }
            if (shadowPts.size >= 3) {
                val hull = convexHull2D(shadowPts)
                if (hull.size >= 3) {
                    val shadowPath = Path().apply {
                        moveTo(hull[0].x, hull[0].y)
                        for (i in 1 until hull.size) lineTo(hull[i].x, hull[i].y)
                        close()
                    }
                    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.24f))
                }
            }

            // 2. Settled Floor Glow projected onto ground plane `y = 0.002f`
            if (glowOpacity > 0.01f) {
                val glowRadius = 2.2f
                val gLeft = project(Vec3(coinPos.x - glowRadius, 0.002f, coinPos.z))
                val gRight = project(Vec3(coinPos.x + glowRadius, 0.002f, coinPos.z))
                val gNear = project(Vec3(coinPos.x, 0.002f, coinPos.z + glowRadius))
                val gFar = project(Vec3(coinPos.x, 0.002f, coinPos.z - glowRadius))
                val gCenter = project(Vec3(coinPos.x, 0.002f, coinPos.z))
                if (gLeft != null && gRight != null && gNear != null && gFar != null && gCenter != null) {
                    val rx = abs(gRight.x - gLeft.x) * 0.5f
                    val ry = abs(gNear.y - gFar.y) * 0.5f
                    if (rx > 4f && ry > 4f) {
                        withTransform({
                            translate(left = gCenter.x, top = gCenter.y)
                            scale(scaleX = 1f, scaleY = ry / rx, pivot = Offset.Zero)
                        }) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0xFFE9B44C).copy(alpha = 0.50f * glowOpacity),
                                        0.42f to Color(0xFFD9F36E).copy(alpha = 0.22f * glowOpacity),
                                        1.0f to Color(0xFFE9B44C).copy(alpha = 0f),
                                    ),
                                    center = Offset.Zero,
                                    radius = rx,
                                ),
                                radius = rx,
                                center = Offset.Zero,
                            )
                        }
                    }
                }
            }

            // 3. Transform Coin Mesh to World Space
            val topWorld = topLocal.map { coinPos + coinQuat.rotate(it) }
            val botWorld = botLocal.map { coinPos + coinQuat.rotate(it) }
            val topScreen = topWorld.map { project(it) }
            val botScreen = botWorld.map { project(it) }

            val capNormal = coinQuat.rotate(Vec3(0f, 1f, 0f))
            val toCam = (camPos - coinPos).normalized()
            val showTopCap = capNormal.dot(toCam) >= 0f
            val lightDir = Vec3(0.4f, 12f, 1.5f).normalized()

            // Render back cap slightly subtly or draw side rim quads facing camera first
            val rimDark = Color(0xFF9C600E)
            val rimMid = Color(0xFFC9851A)
            val rimBright = Color(0xFFE2A42B)

            for (i in 0 until ringCount) {
                val j = (i + 1) % ringCount
                val t0 = topScreen[i] ?: continue
                val t1 = topScreen[j] ?: continue
                val b1 = botScreen[j] ?: continue
                val b0 = botScreen[i] ?: continue

                val edgeCenter = (topWorld[i] + topWorld[j] + botWorld[i] + botWorld[j]) * 0.25f
                val midA = ((i + 0.5f) / ringCount) * (2f * PI.toFloat())
                val sideNormal = coinQuat.rotate(Vec3(cos(midA), 0f, sin(midA)))
                val viewDot = sideNormal.dot((camPos - edgeCenter).normalized())
                if (viewDot <= -0.18f) continue

                val diff = (sideNormal.dot(lightDir) * 0.5f + 0.5f).coerceIn(0f, 1f)
                val shade = if (diff < 0.5f) {
                    lerpColor(rimDark, rimMid, diff * 2f)
                } else {
                    lerpColor(rimMid, rimBright, (diff - 0.5f) * 2f)
                }
                val quad = Path().apply {
                    moveTo(t0.x, t0.y)
                    lineTo(t1.x, t1.y)
                    lineTo(b1.x, b1.y)
                    lineTo(b0.x, b0.y)
                    close()
                }
                drawPath(quad, color = shade)
            }

            // 4. Render Camera-Facing Cap (Outer Bevel #E9B020 + Inner Bright Gold #F2BE2C)
            val activeCapScreen = if (showTopCap) topScreen else botScreen
            val activeYLocal = if (showTopCap) coinTh * 0.5f else -coinTh * 0.5f
            val activeNormal = if (showTopCap) capNormal else capNormal * (-1f)
            val faceBrightness = 0.88f + 0.14f * (activeNormal.dot(lightDir) * 0.5f + 0.5f)
            val bevelColor = Color(
                red = min(1f, 0.914f * faceBrightness),
                green = min(1f, 0.690f * faceBrightness),
                blue = min(1f, 0.125f * faceBrightness),
            )
            val innerColor = Color(
                red = min(1f, 0.949f * faceBrightness),
                green = min(1f, 0.745f * faceBrightness),
                blue = min(1f, 0.173f * faceBrightness),
            )

            if (activeCapScreen.all { it != null }) {
                val capPts = activeCapScreen.filterNotNull()
                val bevelPath = Path().apply {
                    moveTo(capPts[0].x, capPts[0].y)
                    for (i in 1 until capPts.size) lineTo(capPts[i].x, capPts[i].y)
                    close()
                }
                drawPath(bevelPath, color = bevelColor)

                val innerScale = 0.80f
                val innerPts = List(ringCount) { i ->
                    val a = (i.toFloat() / ringCount) * (2f * PI.toFloat())
                    val localPt = Vec3(coinR * innerScale * cos(a), activeYLocal, coinR * innerScale * sin(a))
                    project(coinPos + coinQuat.rotate(localPt))
                }
                if (innerPts.all { it != null }) {
                    val pts = innerPts.filterNotNull()
                    val innerPath = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        close()
                    }
                    drawPath(innerPath, color = innerColor)
                }

                // 5. Perspective-Warped "$" Emblem using true 4-point homography onto cap plane
                val xSign = if (showTopCap) 1f else -1f
                val rGlyph = coinR * 0.52f
                val pTL = project(coinPos + coinQuat.rotate(Vec3(-rGlyph * xSign, activeYLocal, -rGlyph)))
                val pTR = project(coinPos + coinQuat.rotate(Vec3(rGlyph * xSign, activeYLocal, -rGlyph)))
                val pBR = project(coinPos + coinQuat.rotate(Vec3(rGlyph * xSign, activeYLocal, rGlyph)))
                val pBL = project(coinPos + coinQuat.rotate(Vec3(-rGlyph * xSign, activeYLocal, rGlyph)))

                if (pTL != null && pTR != null && pBR != null && pBL != null && abs(activeNormal.dot(toCam)) > 0.12f) {
                    val area2 = (pTR.x - pTL.x) * (pBR.y - pTL.y) - (pTR.y - pTL.y) * (pBR.x - pTL.x)
                    if (abs(area2) > 12f) {
                        val srcPts = floatArrayOf(
                            -100f, -100f,
                            100f, -100f,
                            100f, 100f,
                            -100f, 100f,
                        )
                        val dstPts = floatArrayOf(
                            pTL.x, pTL.y,
                            pTR.x, pTR.y,
                            pBR.x, pBR.y,
                            pBL.x, pBL.y,
                        )
                        val warp = Matrix()
                        if (warp.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
                            drawIntoCanvas { canvas ->
                                val nc = canvas.nativeCanvas
                                nc.save()
                                nc.concat(warp)
                                val metrics = dollarPaint.fontMetrics
                                val baseline = -(metrics.ascent + metrics.descent) * 0.5f
                                nc.drawText("$", 0f, baseline, dollarPaint)
                                nc.restore()
                            }
                        }
                    }
                }
            }
        }
    }
}
