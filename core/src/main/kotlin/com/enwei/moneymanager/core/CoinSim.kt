package com.enwei.moneymanager.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 歡迎畫面的金幣：一枚自由剛體圓盤，只受重力與地面接觸力。
 * 兩圈邊緣各 32 個接觸點，撞擊用衝量（反彈 e）＋庫倫摩擦，600 Hz 固定步長。
 * 單位：公尺、秒；y 軸朝上，地面 y = 0。不使用亂數，同樣參數每次結果相同。
 */
class CoinSim(
    restitution: Double = 0.4,
    gravitySetting: Double = 3000.0,
    dropSetting: Double = 0.30,
) {
    /** speed：接觸點的撞擊速度；centerY／centerSpeed：當下圓心高度與下落速度。 */
    data class Impact(val timeSec: Double, val speed: Double, val big: Boolean, val centerY: Double = 0.0, val centerSpeed: Double = 0.0)

    companion object {
        const val RADIUS = 1.0
        const val THICKNESS = 0.3
        private const val HZ = 600.0
        private const val MU = 0.45
        private const val MASS = 1.0
    }

    private val e = restitution
    val gravity = 9.8 * 1.7 * (gravitySetting / 2600.0)
    val dropHeight = 2.0 + dropSetting * 11.0

    private val ixz = MASS * (3 * RADIUS * RADIUS + THICKNESS * THICKNESS) / 12
    private val iy = MASS * RADIUS * RADIUS / 2
    private val rim: List<V> = (0 until 32).flatMap { i ->
        val a = i / 32.0 * Math.PI * 2
        listOf(V(RADIUS * cos(a), -THICKNESS / 2, RADIUS * sin(a)), V(RADIUS * cos(a), THICKNESS / 2, RADIUS * sin(a)))
    }

    private var pos = V(0.0, dropHeight, 0.0)
    private var vel = V(0.0, 0.0, 0.0)
    private var w = V(5.2, 0.5, 1.4)
    private var q = Q.fromEulerXYZ(0.4, 0.0, 0.2)
    private var time = 0.0
    private var still = 0.0
    private val vmax = sqrt(2 * gravity * dropHeight)

    val impacts = mutableListOf<Impact>()
    var atRest = false; private set
    val x get() = pos.x
    val y get() = pos.y
    val z get() = pos.z
    /** 旋轉四元數 (w, x, y, z)，給繪圖用。 */
    val rotation get() = doubleArrayOf(q.w, q.x, q.y, q.z)
    /** 撞擊強度 0..1，給音量與震動用。 */
    fun strength(i: Impact) = min(1.0, i.speed / vmax)
    /** 硬幣軸（法線）的 y 分量：±1 表示平躺。 */
    fun axisY() = q.rotate(V(0.0, 1.0, 0.0)).y
    /** 把硬幣上的點（本體座標）轉成世界座標。 */
    fun toWorld(bx: Double, by: Double, bz: Double): DoubleArray = q.rotate(V(bx, by, bz)).plus(pos).let { doubleArrayOf(it.x, it.y, it.z) }

    fun energy(): Double {
        val wb = q.conj().rotate(w)
        return 0.5 * MASS * vel.dot(vel) + 0.5 * (ixz * wb.x * wb.x + iy * wb.y * wb.y + ixz * wb.z * wb.z) + MASS * gravity * pos.y
    }

    fun advance(dt: Double) {
        if (atRest) return
        val n = max(1, kotlin.math.ceil(dt * HZ).toInt())
        var touch = false
        repeat(n) { touch = step(dt / n) || touch }
        val calm = vel.len() < 0.05 && w.len() < 0.25 && abs(axisY()) > 0.995 && touch
        still = if (calm) still + dt else 0.0
        if (still > 0.25) atRest = true
    }

    private fun iInv(v: V): V {
        val b = q.conj().rotate(v)
        return q.rotate(V(b.x / ixz, b.y / iy, b.z / ixz))
    }

    private fun step(h: Double): Boolean {
        time += h
        vel = vel.plus(V(0.0, -gravity * h, 0.0))
        pos = pos.plus(vel.times(h))
        val wl = w.len()
        if (wl > 1e-9) q = Q.axisAngle(w.times(1 / wl), wl * h).mul(q).norm()
        var minY = 0.0; var touch = false; var maxImp = 0.0
        val vyBefore = -vel.y; val yBefore = pos.y
        val up = V(0.0, 1.0, 0.0)
        for (it in 0 until 2) for (pb in rim) {
            val rel = q.rotate(pb)
            val py = pos.y + rel.y
            if (py >= 0) continue
            touch = true; minY = min(minY, py)
            val vn = vel.plus(w.cross(rel)).y
            if (vn >= 0) continue
            val rn = rel.cross(up)
            val kn = 1 / MASS + up.dot(iInv(rn).cross(rel))
            val jn = -(1 + (if (-vn > 0.6) e else 0.0)) * vn / kn
            vel = vel.plus(up.times(jn / MASS)); w = w.plus(iInv(rn.times(jn)))
            if (it == 0) maxImp = max(maxImp, -vn)
            val vp = vel.plus(w.cross(rel)); val vt = V(vp.x, 0.0, vp.z); val vtl = vt.len()
            if (vtl > 1e-5) {
                val td = vt.times(1 / vtl); val rt = rel.cross(td)
                val kt = 1 / MASS + td.dot(iInv(rt).cross(rel))
                val jt = min(vtl / kt, MU * jn)
                vel = vel.plus(td.times(-jt / MASS)); w = w.plus(iInv(rt.times(-jt)))
            }
        }
        if (minY < 0) pos = V(pos.x, pos.y - minY * 0.9, pos.z)
        if (touch) { w = w.times(1 - 0.9 * h); vel = V(vel.x * (1 - 0.6 * h), vel.y, vel.z * (1 - 0.6 * h)) }
        if (maxImp > 0.25 && (impacts.isEmpty() || time - impacts.last().timeSec > 0.035))
            impacts += Impact(time, maxImp, maxImp > 1.2, yBefore, vyBefore)
        return touch
    }

    private data class V(val x: Double, val y: Double, val z: Double) {
        fun plus(o: V) = V(x + o.x, y + o.y, z + o.z)
        fun times(s: Double) = V(x * s, y * s, z * s)
        fun dot(o: V) = x * o.x + y * o.y + z * o.z
        fun cross(o: V) = V(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
        fun len() = sqrt(dot(this))
    }

    private data class Q(val w: Double, val x: Double, val y: Double, val z: Double) {
        fun mul(o: Q) = Q(
            w * o.w - x * o.x - y * o.y - z * o.z,
            w * o.x + x * o.w + y * o.z - z * o.y,
            w * o.y - x * o.z + y * o.w + z * o.x,
            w * o.z + x * o.y - y * o.x + z * o.w,
        )
        fun conj() = Q(w, -x, -y, -z)
        fun norm(): Q { val l = sqrt(w * w + x * x + y * y + z * z); return Q(w / l, x / l, y / l, z / l) }
        fun rotate(v: V): V { val r = mul(Q(0.0, v.x, v.y, v.z)).mul(conj()); return V(r.x, r.y, r.z) }
        companion object {
            fun axisAngle(a: V, ang: Double): Q { val s = sin(ang / 2); return Q(cos(ang / 2), a.x * s, a.y * s, a.z * s) }
            fun fromEulerXYZ(ax: Double, ay: Double, az: Double): Q {
                val c1 = cos(ax / 2); val c2 = cos(ay / 2); val c3 = cos(az / 2)
                val s1 = sin(ax / 2); val s2 = sin(ay / 2); val s3 = sin(az / 2)
                return Q(c1 * c2 * c3 - s1 * s2 * s3, s1 * c2 * c3 + c1 * s2 * s3, c1 * s2 * c3 - s1 * c2 * s3, c1 * c2 * s3 + s1 * s2 * c3)
            }
        }
    }
}
