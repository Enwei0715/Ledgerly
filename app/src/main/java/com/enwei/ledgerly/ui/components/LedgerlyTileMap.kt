package com.enwei.ledgerly.ui.components

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.location.LocationManager
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.core.places.PaidApi
import com.enwei.ledgerly.core.places.TileFailureGuard
import com.enwei.ledgerly.data.PlaceHints
import com.enwei.ledgerly.net.ApiMeter
import com.enwei.ledgerly.net.Http
import com.enwei.ledgerly.net.Mapbox
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.BrandForest
import com.enwei.ledgerly.ui.theme.BrandLime
import com.enwei.ledgerly.ui.theme.ChartEmeraldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Cache
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.math.tan

data class MapPin(
    val id: String,
    val lat: Double,
    val lon: Double,
    val label: String,
    val amount: Double,
    val category: String = "",
    val count: Int = 1,
)

private object TileCache {
    val mem = object : LruCache<String, ImageBitmap>(420) {}
    val inflight = ConcurrentHashMap.newKeySet<String>()
    val failedAt = ConcurrentHashMap<String, Long>()

    private val mbGuard = TileFailureGuard()
    @Volatile var mbExhausted: Boolean = false

    fun mbAllowed(key: String) = !mbExhausted && mbGuard.allowed(key)
    fun mbOk() { mbGuard.ok() }
    fun mbFail(key: String) {
        mbGuard.fail(key)
        if (!mbGuard.allowed("__trip_probe__")) {
            mbExhausted = true
        }
    }

    val gate = Semaphore(8)
    val preGate = Semaphore(4)

    val client by lazy {
        Http.client.newBuilder()
            .cache(Cache(File(LedgerlyApp.instance.cacheDir, "map_tiles"), 60L * 1024 * 1024))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(14, TimeUnit.SECONDS)
            .addNetworkInterceptor { ch ->
                ch.proceed(ch.request()).newBuilder()
                    .header("Cache-Control", "public, max-age=1209600")
                    .build()
            }
            .build()
    }
}

private fun mx(lon: Double): Double = (lon + 180.0) / 360.0

private fun my(lat: Double): Double {
    val r = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0
}

private fun wrapDx(d: Double): Double = d - floor(d + 0.5)

private fun pinR(pin: MapPin, maxTotal: Double): Double =
    3.6 + 2.2 * sqrt((pin.amount / maxTotal.coerceAtLeast(1.0)).coerceIn(0.0, 1.0))

@Composable
fun LedgerlyTileMap(
    pins: List<MapPin>,
    dark: Boolean,
    modifier: Modifier = Modifier,
    selectedPinId: String? = null,
    focusTick: Int = 0,
    fallbackCenter: Pair<Double, Double> = 25.0330 to 121.5654,
    fallbackZoom: Double = 14.5,
    interactive: Boolean = true,
    twoFingerTransformOnly: Boolean = false,
    showControls: Boolean = true,
    forestTint: Boolean = false,
    userLocation: Pair<Double, Double>? = null,
    viewportCenterYFraction: Float = 0.5f,
    onSelectPin: (MapPin?) -> Unit = {},
    /** 使用者用手勢移動或縮放地圖（每次手勢回報一次） */
    onUserGesture: () -> Unit = {},
    /** 地圖中心移動時回報 (lat, lon)，給「拖地圖對準位置」用 */
    onCenterChanged: ((Double, Double) -> Unit)? = null,
    /** 點地圖選位置：回報點到的 (lat, lon) */
    onTapLocation: ((Double, Double) -> Unit)? = null,
    /** 選定的位置，畫成主題色圖釘 */
    marker: Pair<Double, Double>? = null,
    markerColor: Color = Color(0xFFF08A68),
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val tilePx = with(density) { 256.dp.toPx() }
    val scope = rememberCoroutineScope()

    var me by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val hasPerm = PlaceHints.hasPermission(ctx)
    @SuppressLint("MissingPermission")
    LaunchedEffect(hasPerm) {
        if (!hasPerm) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val lm = ctx.getSystemService(LocationManager::class.java)
            val providers = listOf("fused", LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            val known = providers.mapNotNull { p -> runCatching { lm?.getLastKnownLocation(p) }.getOrNull() }
                .maxByOrNull { it.time }
            if (known != null) {
                me = known.latitude to known.longitude
            } else {
                PlaceHints.samples(ctx).lastOrNull()?.let { s ->
                    me = s.lat to s.lon
                }
            }
        }
        while (true) {
            withTimeoutOrNull(8_000) { PlaceHints.current(ctx) }?.let {
                me = it.latitude to it.longitude
            }
            delay(20_000)
        }
    }
    val activeMe = userLocation ?: me

    var version by remember { mutableIntStateOf(0) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    var userPanned by remember { mutableStateOf(false) }

    val viewKey: Any = remember(pins) { pins.map { it.id to (it.lat to it.lon) } }
    var zoom by remember(viewKey) { mutableDoubleStateOf(-1.0) }
    var cx by remember(viewKey) { mutableDoubleStateOf(0.5) }
    var cy by remember(viewKey) { mutableDoubleStateOf(0.5) }

    if (onCenterChanged != null) {
        androidx.compose.runtime.LaunchedEffect(cx, cy) {
            val lon = cx * 360.0 - 180.0
            val lat = Math.toDegrees(kotlin.math.atan(kotlin.math.sinh(Math.PI * (1 - 2 * cy))))
            onCenterChanged(lat, lon)
        }
    }
    val picked = pins.firstOrNull { it.id == selectedPinId }

    LaunchedEffect(focusTick) {
        if (focusTick > 0) {
            val target = picked?.let { it.lat to it.lon } ?: activeMe ?: fallbackCenter
            cx = mx(target.second)
            cy = my(target.first)
            if (zoom < 16.5) zoom = 16.5
            userPanned = true
        }
    }

    LaunchedEffect(fallbackCenter, pins.size, sizePx) {
        if (!userPanned && pins.isEmpty() && sizePx.width > 0) {
            cx = mx(fallbackCenter.second)
            cy = my(fallbackCenter.first)
            if (zoom < 0) zoom = fallbackZoom.coerceIn(1.0, 18.0)
        }
    }

    val palette = remember {
        listOf(
            ChartEmeraldAccent,
            BrandLime,
            Color(0xFF4F7FC0),
            Color(0xFFC9913F),
            Color(0xFF3E9488),
            Color(0xFF8C66B0),
            Color(0xFFC8574E),
            Color(0xFF6E9A4F),
        )
    }
    val cats = remember(pins) { pins.map { it.category }.distinct() }
    val maxTotal = pins.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0

    if (zoom < 0 && sizePx.width > 0) {
        if (pins.isEmpty()) {
            cx = mx(fallbackCenter.second)
            cy = my(fallbackCenter.first)
            zoom = fallbackZoom.coerceIn(1.0, 18.0)
        } else if (pins.size == 1) {
            val only = pins.first()
            cx = mx(only.lon)
            cy = my(only.lat)
            zoom = fallbackZoom.coerceIn(13.5, 16.8)
        } else {
            val ys = pins.map { my(it.lat) }
            val xs0 = pins.map { mx(it.lon) }.sorted()
            var gapAt = xs0.size - 1
            var gap = xs0.first() + 1.0 - xs0.last()
            for (i in 0 until xs0.size - 1) {
                val g = xs0[i + 1] - xs0[i]
                if (g > gap) {
                    gap = g
                    gapAt = i
                }
            }
            val startX = xs0[(gapAt + 1) % xs0.size]
            val spanX = 1.0 - gap
            cx = (startX + spanX / 2.0).let { it - floor(it) }
            cy = (ys.min() + ys.max()) / 2.0
            val pad = with(density) { 48.dp.toPx() }
            val dx = spanX.coerceAtLeast(1e-9)
            val dy = (ys.max() - ys.min()).coerceAtLeast(1e-9)
            val z = minOf(
                log2(((sizePx.width - pad * 2) / (dx * tilePx)).coerceAtLeast(1e-6)),
                log2(((sizePx.height - pad * 2) / (dy * tilePx)).coerceAtLeast(1e-6)),
            )
            zoom = z.coerceIn(1.0, 16.0)
        }
    }

    var forceOsmStyle by remember { mutableStateOf(false) }
    val useMapbox = Mapbox.tilesEnabled && !forceOsmStyle && !TileCache.mbExhausted
    val style = if (useMapbox) "mb" else "osm"

    fun load(z: Int, x: Int, y: Int, pre: Boolean = false, reqStyle: String = style) {
        if (z < 0 || y < 0 || y >= (1 shl z)) return
        val key = "$reqStyle/$z/$x/$y"
        if (TileCache.mem.get(key) != null) return
        if ((TileCache.failedAt[key] ?: 0L) > System.currentTimeMillis() - 4_000L) return
        if (!TileCache.inflight.add(key)) return

        scope.launch(Dispatchers.IO) {
            var failed = false
            var switchedToOsm = false
            try {
                val gate = if (pre) TileCache.preGate else TileCache.gate
                gate.acquire()
                try {
                    if (reqStyle == "mb") {
                        if (!TileCache.mbAllowed(key) || !ApiMeter.tryUse(PaidApi.MAPBOX_TILES)) {
                            TileCache.mbExhausted = true
                            switchedToOsm = true
                            return@launch
                        }
                        val url = Mapbox.tileUrl(z, x, y)
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Ledgerly/${BuildConfig.VERSION_NAME} (Android personal finance app)")
                            .build()
                        val bmp = runCatching {
                            TileCache.client.newCall(req).execute().use { r ->
                                val bytes = r.body?.bytes()
                                if (r.isSuccessful && bytes != null) {
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                } else null
                            }
                        }.getOrNull()
                        if (bmp != null) {
                            TileCache.mbOk()
                            TileCache.mem.put(key, bmp.asImageBitmap())
                            TileCache.failedAt.remove(key)
                        } else {
                            TileCache.mbFail(key)
                            TileCache.failedAt[key] = System.currentTimeMillis()
                            if (TileCache.mbExhausted) {
                                switchedToOsm = true
                            }
                            failed = true
                        }
                    } else {
                        val url = "https://tile.openstreetmap.org/$z/$x/$y.png"
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Ledgerly/${BuildConfig.VERSION_NAME} (Android personal finance app)")
                            .build()
                        val bmp = runCatching {
                            TileCache.client.newCall(req).execute().use { r ->
                                val bytes = r.body?.bytes()
                                if (r.isSuccessful && bytes != null) {
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                } else null
                            }
                        }.getOrNull()
                        if (bmp != null) {
                            TileCache.mem.put(key, bmp.asImageBitmap())
                            TileCache.failedAt.remove(key)
                        } else {
                            TileCache.failedAt[key] = System.currentTimeMillis()
                            failed = true
                        }
                    }
                } finally {
                    gate.release()
                }
            } catch (_: Exception) {
                failed = true
            } finally {
                TileCache.inflight.remove(key)
                withContext(Dispatchers.Main + NonCancellable) {
                    if (switchedToOsm) {
                        forceOsmStyle = true
                    }
                    version++
                }
            }
            if (failed && !switchedToOsm) {
                delay(4_500)
                withContext(Dispatchers.Main + NonCancellable) { version++ }
            }
        }
    }

    val zoomBucket = if (zoom >= 0) round(zoom).toInt() else -1
    val cxBucket = (cx * 512.0).toInt()
    val cyBucket = (cy * 512.0).toInt()
    LaunchedEffect(style, zoomBucket, cxBucket, cyBucket, sizePx) {
        if (zoom < 0 || sizePx.width == 0) return@LaunchedEffect
        delay(80)
        val base = (zoomBucket + 1).coerceIn(2, 19)
        for (z in listOf(base, base - 1, base + 1, base - 2)) {
            if (z !in 2..19) continue
            val n = 1 shl z
            val world = tilePx * 2.0.pow(z - 1.0)
            val t = world / n
            val margin = if (z == base) t else 0.0
            val left = cx * world - sizePx.width / 2.0 - margin
            val top = cy * world - sizePx.height * viewportCenterYFraction - margin
            val right = cx * world + sizePx.width / 2.0 + margin
            val bottom = cy * world + sizePx.height * (1f - viewportCenterYFraction) + margin
            val xs = floor(left / t).toInt()..floor(right / t).toInt()
            val ys = floor(top / t).toInt().coerceAtLeast(0)..floor(bottom / t).toInt().coerceAtMost(n - 1)
            if (xs.count() * ys.count() > 36) continue
            for (ty in ys) for (tx in xs) load(z, ((tx % n) + n) % n, ty, pre = true, reqStyle = style)
        }
    }

    val useForestTint = dark && forestTint
    val bg = when {
        useForestTint -> BrandForest
        dark -> Color(0xFF17221D)
        else -> Color(0xFFF3F5F2)
    }

    val tileFilter = remember(dark, useForestTint) {
        when {
            useForestTint -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.46f, -0.18f, -0.06f, 0f, 182f,
                        -0.14f, -0.54f, -0.08f, 0f, 214f,
                        -0.16f, -0.20f, -0.40f, 0f, 188f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            dark -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.55f, -0.25f, -0.08f, 0f, 235f,
                        -0.20f, -0.60f, -0.08f, 0f, 235f,
                        -0.20f, -0.25f, -0.43f, 0f, 235f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            else -> null
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val mapFont = MaterialTheme.typography.bodySmall.fontFamily

    var canvasModifier = Modifier.fillMaxSize()
    if (interactive) {
        val panZoomMod = if (twoFingerTransformOnly) {
            Modifier.pointerInput(pins) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var reported = false
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2 && zoom >= 0) {
                            val scale = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            if (scale != 1f || pan != Offset.Zero) {
                                userPanned = true
                                if (!reported) {
                                    reported = true
                                    onUserGesture()
                                }
                                val oldWorld = tilePx * 2.0.pow(zoom)
                                val newZoom = (zoom + log2(scale.toDouble())).coerceIn(1.0, 18.0)
                                val newWorld = tilePx * 2.0.pow(newZoom)
                                val anchorX = centroid.x - sizePx.width / 2.0
                                val anchorY = centroid.y - sizePx.height * viewportCenterYFraction
                                cx = (cx + (anchorX - pan.x) / oldWorld - anchorX / newWorld).let { it - floor(it) }
                                cy = (cy + (anchorY - pan.y) / oldWorld - anchorY / newWorld).coerceIn(0.0, 1.0)
                                zoom = newZoom
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
        } else {
            Modifier.pointerInput(pins) {
                detectTransformGestures { centroid, pan, scale, _ ->
                    if (zoom >= 0) {
                        userPanned = true
                        val oldWorld = tilePx * 2.0.pow(zoom)
                        val newZoom = (zoom + log2(scale.toDouble())).coerceIn(1.0, 18.0)
                        val newWorld = tilePx * 2.0.pow(newZoom)
                        val anchorX = centroid.x - sizePx.width / 2.0
                        val anchorY = centroid.y - sizePx.height * viewportCenterYFraction
                        cx = (cx + (anchorX - pan.x) / oldWorld - anchorX / newWorld).let { it - floor(it) }
                        cy = (cy + (anchorY - pan.y) / oldWorld - anchorY / newWorld).coerceIn(0.0, 1.0)
                        zoom = newZoom
                    }
                }
            }
        }
        canvasModifier = canvasModifier
            .then(panZoomMod)
            .pointerInput(pins, selectedPinId) {
                detectTapGestures(
                    onDoubleTap = { o ->
                        if (zoom >= 0) {
                            userPanned = true
                            val oldWorld = tilePx * 2.0.pow(zoom)
                            val newZoom = (zoom + 1.0).coerceAtMost(18.0)
                            val newWorld = tilePx * 2.0.pow(newZoom)
                            val anchorX = o.x - sizePx.width / 2.0
                            val anchorY = o.y - sizePx.height * viewportCenterYFraction
                            cx = (cx + anchorX / oldWorld - anchorX / newWorld).let { it - floor(it) }
                            cy = (cy + anchorY / oldWorld - anchorY / newWorld).coerceIn(0.0, 1.0)
                            zoom = newZoom
                        }
                    },
                    onTap = { o ->
                        if (zoom >= 0 && onTapLocation != null) {
                            val world = tilePx * 2.0.pow(zoom)
                            val wx = cx + (o.x - sizePx.width / 2.0) / world
                            val wy = (cy + (o.y - sizePx.height * viewportCenterYFraction) / world).coerceIn(0.0, 1.0)
                            val lon = (wx - floor(wx)) * 360.0 - 180.0
                            val lat = Math.toDegrees(kotlin.math.atan(kotlin.math.sinh(Math.PI * (1 - 2 * wy))))
                            onTapLocation(lat, lon)
                        }
                        if (zoom >= 0) {
                            val world = tilePx * 2.0.pow(zoom)
                            fun distTo(p: MapPin): Double = hypot(
                                wrapDx(mx(p.lon) - cx) * world + sizePx.width / 2.0 - o.x,
                                (my(p.lat) - cy) * world + sizePx.height * viewportCenterYFraction - o.y,
                            )
                            val hit = pins.minByOrNull { distTo(it) }
                                ?.takeIf { distTo(it) < 32.dp.toPx() }
                            onSelectPin(hit)
                        }
                    },
                )
            }
    }

    LiquidGlassBackdrop(
        modifier = modifier
            .clipToBounds()
            .background(bg)
            .onSizeChanged { sizePx = it },
    ) { backdropMod ->
        Canvas(modifier = canvasModifier.then(backdropMod)) {
            @Suppress("UNUSED_VARIABLE")
            val v = version
            if (zoom < 0) return@Canvas

            val z = (round(zoom).toInt() + 1).coerceIn(2, 19)
            val n = 1 shl z
            val world = tilePx * 2.0.pow(zoom)
            val t = world / n
            val centerY = size.height * viewportCenterYFraction
            val left = cx * world - size.width / 2.0
            val top = cy * world - centerY
            val x0 = floor(left / t).toInt()
            val x1 = floor((left + size.width) / t).toInt()
            val y0 = floor(top / t).toInt().coerceAtLeast(0)
            val y1 = floor((top + size.height) / t).toInt().coerceAtMost(n - 1)

            for (ty in y0..y1) {
                for (tx in x0..x1) {
                    val wx = ((tx % n) + n) % n
                    val img = TileCache.mem.get("$style/$z/$wx/$ty")
                    if (img == null) {
                        load(z, wx, ty, pre = false, reqStyle = style)
                        var drawn = false
                        // 1) Ancestor zoom-out tile fallback
                        for (up in 1..4) {
                            val pz = z - up
                            if (pz < 0) break
                            val parent = TileCache.mem.get("$style/$pz/${wx shr up}/${ty shr up}") ?: continue
                            val part = parent.width shr up
                            if (part < 1) break
                            val mask = (1 shl up) - 1
                            drawImage(
                                image = parent,
                                srcOffset = IntOffset((wx and mask) * part, (ty and mask) * part),
                                srcSize = IntSize(part, part),
                                dstOffset = IntOffset((tx * t - left).toInt(), (ty * t - top).toInt()),
                                dstSize = IntSize(ceil(t).toInt() + 1, ceil(t).toInt() + 1),
                                colorFilter = tileFilter,
                            )
                            drawn = true
                            break
                        }
                        // 2) Child zoom-in quadrant fallback (prevents gaps while pinching out)
                        if (!drawn && z < 19) {
                            val cz = z + 1
                            val dstX = (tx * t - left).toInt()
                            val dstY = (ty * t - top).toInt()
                            val halfDst = ceil(t / 2.0).toInt() + 1
                            var anyChild = false
                            for (cyOff in 0..1) {
                                for (cxOff in 0..1) {
                                    val cImg = TileCache.mem.get("$style/$cz/${wx * 2 + cxOff}/${ty * 2 + cyOff}") ?: continue
                                    drawImage(
                                        image = cImg,
                                        dstOffset = IntOffset(dstX + cxOff * (t / 2.0).toInt(), dstY + cyOff * (t / 2.0).toInt()),
                                        dstSize = IntSize(halfDst, halfDst),
                                        colorFilter = tileFilter,
                            )
                                    anyChild = true
                                }
                            }
                            if (anyChild) drawn = true
                        }
                        if (!drawn) load(z - 1, wx / 2, ty / 2, pre = true, reqStyle = style)
                        continue
                    }
                    drawImage(
                        image = img,
                        dstOffset = IntOffset((tx * t - left).toInt(), (ty * t - top).toInt()),
                        dstSize = IntSize(ceil(t).toInt() + 1, ceil(t).toInt() + 1),
                        colorFilter = tileFilter,
                    )
                }
            }

            if (TileCache.inflight.size < 12) {
                for (ty in (y0 - 1)..(y1 + 1)) {
                    for (tx in (x0 - 1)..(x1 + 1)) {
                        if (ty in y0..y1 && tx in x0..x1) continue
                        load(z, ((tx % n) + n) % n, ty, pre = true, reqStyle = style)
                    }
                }
            }

            // Blue GPS indicator ("Me")
            activeMe?.let { (la, lo) ->
                val c = Offset(
                    (wrapDx(mx(lo) - cx) * world + size.width / 2.0).toFloat(),
                    ((my(la) - cy) * world + centerY).toFloat(),
                )
                val blue = Color(0xFF1A73E8)
                drawCircle(blue.copy(alpha = 0.22f), 16.dp.toPx(), c)
                drawCircle(Color.White, 7.5.dp.toPx(), c)
                drawCircle(blue, 5.5.dp.toPx(), c)
            }

            // 選位置用的圖釘：尖端對準座標
            marker?.let { (la, lo) ->
                val tip = Offset(
                    (wrapDx(mx(lo) - cx) * world + size.width / 2.0).toFloat(),
                    ((my(la) - cy) * world + centerY).toFloat(),
                )
                val r = 11.dp.toPx()
                val head = tip - Offset(0f, r * 2.3f)
                drawCircle(Color.Black.copy(alpha = 0.18f), 4.dp.toPx(), tip)
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(head.x - r * 0.82f, head.y + r * 0.6f)
                    lineTo(head.x + r * 0.82f, head.y + r * 0.6f)
                    close()
                }
                drawPath(path, markerColor)
                drawCircle(markerColor, r, head)
                drawCircle(Color.White, r * 0.42f, head)
            }

            // Store / Spending Pins
            pins.sortedBy { if (it == picked) 1 else 0 }.forEach { pin ->
                val px = (wrapDx(mx(pin.lon) - cx) * world + size.width / 2.0).toFloat()
                val py = ((my(pin.lat) - cy) * world + centerY).toFloat()
                val c = Offset(px, py)

                if (forestTint) {
                    // QuickAdd anchor pin style matching Stitch dark-forest highlight
                    drawCircle(BrandLime.copy(alpha = 0.20f), 28.dp.toPx(), c)
                    drawCircle(BrandForest, 10.dp.toPx(), c)
                    drawCircle(BrandLime, 10.dp.toPx(), c, style = Stroke(width = 2.5.dp.toPx()))
                    drawCircle(BrandLime, 3.8.dp.toPx(), c)
                } else {
                    val r = (pinR(pin, maxTotal) * 0.9 + 1.4).dp.toPx()
                    val col = palette[cats.indexOf(pin.category).coerceAtLeast(0) % palette.size]
                    if (pin == picked) {
                        drawCircle(col.copy(alpha = 0.24f), r + 8.dp.toPx(), c)
                    }
                    drawCircle(Color.Black.copy(alpha = 0.16f), r + 1.8.dp.toPx(), c + Offset(0f, 0.8.dp.toPx()))
                    drawCircle(if (dark) Color(0xFFF2F0EC) else Color.White, r + 1.5.dp.toPx(), c)
                    drawCircle(col, r, c)
                }
            }

            // Pin Labels (non-overlapping with both other labels AND all pin dots)
            if (!forestTint && pins.isNotEmpty()) {
                val labelFg = if (dark) Color(0xFFEDEDED) else Color(0xFF2B2B2B)
                val halo = if (dark) Color(0xE617221D) else Color(0xF2FFFFFF)
                val taken = mutableListOf<Rect>()
                pins.forEach { p ->
                    val ppx = (wrapDx(mx(p.lon) - cx) * world + size.width / 2.0).toFloat()
                    val ppy = ((my(p.lat) - cy) * world + centerY).toFloat()
                    if (ppx in -40f..(size.width + 40f) && ppy in -20f..(size.height + 20f)) {
                        val pr = (pinR(p, maxTotal) * 0.9 + 5.0).dp.toPx()
                        taken += Rect(ppx - pr, ppy - pr, ppx + pr, ppy + pr)
                    }
                }
                val labeled = if (zoom >= 15.0) pins.sortedByDescending { it.amount } else pins.sortedByDescending { it.amount }.take(6)

                (listOfNotNull(picked) + labeled).distinct().forEach { pin ->
                    if (pin.label.isBlank()) return@forEach
                    val px = (wrapDx(mx(pin.lon) - cx) * world + size.width / 2.0).toFloat()
                    val py = ((my(pin.lat) - cy) * world + centerY).toFloat()
                    if (px < -40f || px > size.width + 40f || py < -20f || py > size.height + 20f) return@forEach

                    val r = (pinR(pin, maxTotal) * 0.9 + 2.4).dp.toPx()
                    val base = TextStyle(
                        fontFamily = mapFont,
                        fontSize = 10.5.sp,
                        fontWeight = if (pin == picked) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                    )
                    val maxLen = if (pin == picked) 9 else 6
                    val display = if (pin.label.length > maxLen) pin.label.take(maxLen - 1) + "…" else pin.label
                    val lay = textMeasurer.measure(display, base.copy(color = labelFg))
                    val lx = px + r + 6.dp.toPx()
                    val ly = py - lay.size.height / 2f
                    val rect = Rect(lx - 2.dp.toPx(), ly, lx + lay.size.width + 2.dp.toPx(), ly + lay.size.height)
                    if (taken.any { it.overlaps(rect) }) return@forEach
                    taken += rect

                    val h = 1.4.dp.toPx()
                    for (dx in listOf(-h, 0f, h)) {
                        for (dy in listOf(-h, 0f, h)) {
                            if (dx != 0f || dy != 0f) {
                                drawText(lay, color = halo, topLeft = Offset(lx + dx, ly + dy))
                            }
                        }
                    }
                    drawText(lay, topLeft = Offset(lx, ly))
                }
            }

            // Attribution watermark
            val credit = textMeasurer.measure(
                text = if (style == "mb") "© Mapbox © OSM" else "© OpenStreetMap",
                style = TextStyle(
                    fontSize = 9.sp,
                    color = if (dark || forestTint) Color(0x88FFFFFF) else Color(0x99000000),
                ),
            )
            drawText(
                textLayoutResult = credit,
                topLeft = Offset(
                    size.width - credit.size.width - 8.dp.toPx(),
                    size.height - credit.size.height - 6.dp.toPx(),
                ),
            )
        }

        if (showControls && interactive) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("+" to 1.0, "−" to -1.0).forEach { (label, delta) ->
                    LiquidGlassSurface(
                        shape = CircleShape,
                        tint = if (dark) Color(0x9913261E) else Color(0xBFFFFFFF),
                        blurRadius = 18.dp,
                        borderHighlightAlpha = if (dark) 0.22f else 0.72f,
                        shadowElevation = 0.dp,
                        showGlossyHighlight = false,
                        modifier = Modifier
                            .size(34.dp)
                            .pressableScale(
                                pressedScale = 0.90f,
                                shape = CircleShape,
                                haptic = HapticStyle.LIGHT_IMPACT,
                                onClick = {
                                    if (zoom >= 0) {
                                        userPanned = true
                                        zoom = (zoom + delta).coerceIn(1.0, 18.0)
                                    }
                                },
                            ),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (dark) BrandLime else BrandForest,
                            )
                        }
                    }
                }
            }
        }
    }
}
