package com.enwei.ledgerly.ui.components

import android.annotation.SuppressLint
import android.graphics.PointF
import android.location.LocationManager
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.enwei.ledgerly.data.PlaceHints
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.BrandForest
import com.enwei.ledgerly.ui.theme.BrandLime
import com.enwei.ledgerly.ui.theme.ChartEmeraldAccent
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class MapPin(
    val id: String,
    val lat: Double,
    val lon: Double,
    val label: String,
    val amount: Double,
    val category: String = "",
    val count: Int = 1,
)

private const val OPENFREEMAP_LIBERTY_STYLE = "https://tiles.openfreemap.org/styles/liberty"
private const val OPENFREEMAP_DARK_STYLE = "https://tiles.openfreemap.org/styles/dark"
private const val LEDGERLY_3D_LAYER_ID = "ledgerly-3d-buildings"

private fun safeLatLng(lat: Double, lon: Double): LatLng? {
    if (!lat.isFinite() || !lon.isFinite()) return null
    return LatLng(lat.coerceIn(-85.0, 85.0), lon.coerceIn(-180.0, 180.0))
}

private fun pinR(pin: MapPin, maxTotal: Double): Double =
    3.6 + 2.2 * sqrt((pin.amount / maxTotal.coerceAtLeast(1.0)).coerceIn(0.0, 1.0))

private fun targetPitchForZoom(zoom: Double): Double =
    (((zoom - 14.8) / 2.4).coerceIn(0.0, 1.0) * 16.0)

private fun applyLedgerlyStyleTuning(style: Style, dark: Boolean, forestTint: Boolean) {
    // Strip cluttered commercial POI icons/labels (7-Eleven, shops, restaurants) so Ledgerly pins never collide.
    // Keep transit stations (poi_transit) for clean spatial orientation.
    for (layer in style.layers) {
        val id = layer.id.lowercase()
        val isClutterPoi = (id.contains("poi") && id != "poi_transit") || id.contains("housenumber")
        if (isClutterPoi) {
            runCatching { layer.setProperties(PropertyFactory.visibility(Property.NONE)) }
        }
    }

    // Add rich dark-mode geographic texture (parks, grass, sports pitches, running tracks, campuses, building outlines,
    // and clean bus/transit markers) since OpenFreeMap's default dark style omits them.
    if (dark && style.getSource("openmaptiles") != null) {
        val belowBuilding = if (style.getLayer("building") != null) "building" else null
        fun addBelowBuildings(layer: org.maplibre.android.style.layers.Layer) {
            if (belowBuilding != null) style.addLayerBelow(layer, belowBuilding) else style.addLayer(layer)
        }

        if (style.getLayer("ledgerly-dark-grass") == null) {
            runCatching {
                val grass = FillLayer("ledgerly-dark-grass", "openmaptiles").apply {
                    setSourceLayer("landcover")
                    setFilter(
                        Expression.any(
                            Expression.eq(Expression.get("class"), Expression.literal("grass")),
                            Expression.eq(Expression.get("class"), Expression.literal("wood")),
                            Expression.eq(Expression.get("class"), Expression.literal("wetland")),
                        ),
                    )
                    setProperties(
                        PropertyFactory.fillColor(android.graphics.Color.parseColor(if (forestTint) "#13261D" else "#15241D")),
                        PropertyFactory.fillOpacity(0.62f),
                    )
                }
                addBelowBuildings(grass)
            }
        }

        if (style.getLayer("ledgerly-dark-park") == null) {
            runCatching {
                val park = FillLayer("ledgerly-dark-park", "openmaptiles").apply {
                    setSourceLayer("park")
                    setProperties(
                        PropertyFactory.fillColor(android.graphics.Color.parseColor(if (forestTint) "#162E22" else "#192C23")),
                        PropertyFactory.fillOpacity(0.68f),
                    )
                }
                addBelowBuildings(park)
            }
        }

        if (style.getLayer("ledgerly-dark-campus") == null) {
            runCatching {
                val campus = FillLayer("ledgerly-dark-campus", "openmaptiles").apply {
                    setSourceLayer("landuse")
                    setFilter(
                        Expression.any(
                            Expression.eq(Expression.get("class"), Expression.literal("school")),
                            Expression.eq(Expression.get("class"), Expression.literal("hospital")),
                            Expression.eq(Expression.get("class"), Expression.literal("university")),
                        ),
                    )
                    setProperties(
                        PropertyFactory.fillColor(android.graphics.Color.parseColor("#20262E")),
                        PropertyFactory.fillOpacity(0.55f),
                    )
                }
                addBelowBuildings(campus)
            }
        }

        if (style.getLayer("ledgerly-dark-pitch") == null) {
            runCatching {
                val pitch = FillLayer("ledgerly-dark-pitch", "openmaptiles").apply {
                    setSourceLayer("landuse")
                    setFilter(
                        Expression.any(
                            Expression.eq(Expression.get("class"), Expression.literal("pitch")),
                            Expression.eq(Expression.get("class"), Expression.literal("playground")),
                            Expression.eq(Expression.get("class"), Expression.literal("stadium")),
                        ),
                    )
                    setProperties(
                        PropertyFactory.fillColor(android.graphics.Color.parseColor("#1E382C")),
                        PropertyFactory.fillOpacity(0.80f),
                    )
                }
                addBelowBuildings(pitch)
            }
        }

        if (style.getLayer("ledgerly-dark-track") == null) {
            runCatching {
                val track = FillLayer("ledgerly-dark-track", "openmaptiles").apply {
                    setSourceLayer("landuse")
                    setFilter(Expression.eq(Expression.get("class"), Expression.literal("track")))
                    setProperties(
                        PropertyFactory.fillColor(android.graphics.Color.parseColor("#3A2726")),
                        PropertyFactory.fillOpacity(0.80f),
                    )
                }
                addBelowBuildings(track)
            }
        }

        if (style.getLayer("ledgerly-dark-track-outline") == null) {
            runCatching {
                val trackOutline = LineLayer("ledgerly-dark-track-outline", "openmaptiles").apply {
                    setSourceLayer("landuse")
                    setFilter(Expression.eq(Expression.get("class"), Expression.literal("track")))
                    setProperties(
                        PropertyFactory.lineColor(android.graphics.Color.parseColor("#5C3F3C")),
                        PropertyFactory.lineWidth(1.1f),
                        PropertyFactory.lineOpacity(0.72f),
                    )
                }
                addBelowBuildings(trackOutline)
            }
        }

        if (style.getLayer("ledgerly-dark-building-outline") == null) {
            runCatching {
                val outline = LineLayer("ledgerly-dark-building-outline", "openmaptiles").apply {
                    setSourceLayer("building")
                    minZoom = 14.0f
                    setProperties(
                        PropertyFactory.lineColor(android.graphics.Color.parseColor(if (forestTint) "#2E463B" else "#38424D")),
                        PropertyFactory.lineWidth(0.65f),
                        PropertyFactory.lineOpacity(0.55f),
                    )
                }
                if (style.getLayer("building") != null) {
                    style.addLayerAbove(outline, "building")
                } else {
                    style.addLayer(outline)
                }
            }
        }

        // Filter built-in transit layer on light style to major rail/subway/airport hubs only (drop noisy bus stops).
        val poiTransit = style.getLayer("poi_transit") as? SymbolLayer
        if (poiTransit != null && !dark) {
            runCatching {
                poiTransit.setFilter(
                    Expression.any(
                        Expression.eq(Expression.get("class"), Expression.literal("railway")),
                        Expression.eq(Expression.get("class"), Expression.literal("subway")),
                        Expression.eq(Expression.get("class"), Expression.literal("aerodrome")),
                        Expression.eq(Expression.get("subclass"), Expression.literal("station")),
                        Expression.eq(Expression.get("subclass"), Expression.literal("subway_entrance")),
                    ),
                )
            }
        }

        val majorTransitFilter = Expression.any(
            Expression.eq(Expression.get("class"), Expression.literal("railway")),
            Expression.eq(Expression.get("class"), Expression.literal("subway")),
            Expression.eq(Expression.get("class"), Expression.literal("aerodrome")),
            Expression.eq(Expression.get("subclass"), Expression.literal("station")),
            Expression.eq(Expression.get("subclass"), Expression.literal("subway_entrance")),
        )

        if (style.getLayer("ledgerly-dark-transit-dot") == null) {
            runCatching {
                val dot = CircleLayer("ledgerly-dark-transit-dot", "openmaptiles").apply {
                    setSourceLayer("poi")
                    minZoom = 13.8f
                    setFilter(majorTransitFilter)
                    setProperties(
                        PropertyFactory.circleRadius(3.4f),
                        PropertyFactory.circleColor(android.graphics.Color.parseColor("#6FA8A0")),
                        PropertyFactory.circleStrokeColor(android.graphics.Color.parseColor("#131B1E")),
                        PropertyFactory.circleStrokeWidth(1.0f),
                        PropertyFactory.circleOpacity(0.90f),
                    )
                }
                style.addLayer(dot)
            }
        }

        if (style.getLayer("ledgerly-dark-transit-label") == null) {
            runCatching {
                val label = SymbolLayer("ledgerly-dark-transit-label", "openmaptiles").apply {
                    setSourceLayer("poi")
                    minZoom = 14.2f
                    setFilter(majorTransitFilter)
                    setProperties(
                        PropertyFactory.textField(
                            Expression.coalesce(
                                Expression.get("name:zh"),
                                Expression.get("name"),
                                Expression.get("name:latin"),
                            ),
                        ),
                        PropertyFactory.textSize(10.5f),
                        PropertyFactory.textColor(android.graphics.Color.parseColor("#B5CCC4")),
                        PropertyFactory.textHaloColor(android.graphics.Color.parseColor("#11171A")),
                        PropertyFactory.textHaloWidth(1.3f),
                        PropertyFactory.textOffset(arrayOf(0f, 1.0f)),
                        PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                        PropertyFactory.textOptional(true),
                        PropertyFactory.textAllowOverlap(false),
                    )
                }
                style.addLayer(label)
            }
        }

        // Harmonize dark mode road & water hierarchy so major avenues and rivers read clearly without glare.
        (style.getLayer("water") as? FillLayer)?.let { water ->
            runCatching {
                water.setProperties(
                    PropertyFactory.fillColor(
                        android.graphics.Color.parseColor(if (forestTint) "#0F2620" else "#132433"),
                    ),
                )
            }
        }
        (style.getLayer("waterway") as? LineLayer)?.let { ww ->
            runCatching {
                ww.setProperties(
                    PropertyFactory.lineColor(
                        android.graphics.Color.parseColor(if (forestTint) "#14332B" else "#1A3548"),
                    ),
                )
            }
        }
        (style.getLayer("highway_major_inner") as? LineLayer)?.let { major ->
            runCatching {
                major.setProperties(
                    PropertyFactory.lineColor(
                        android.graphics.Color.parseColor(if (forestTint) "#25362E" else "#2F3844"),
                    ),
                )
            }
        }
        (style.getLayer("highway_motorway_inner") as? LineLayer)?.let { mwy ->
            runCatching {
                mwy.setProperties(
                    PropertyFactory.lineColor(
                        android.graphics.Color.parseColor(if (forestTint) "#2D4439" else "#3B4554"),
                    ),
                )
            }
        }
    }

    // Also filter light mode's built-in poi_transit layer to drop noisy bus stops.
    if (!dark) {
        (style.getLayer("poi_transit") as? SymbolLayer)?.let { poiTransit ->
            runCatching {
                poiTransit.setFilter(
                    Expression.any(
                        Expression.eq(Expression.get("class"), Expression.literal("railway")),
                        Expression.eq(Expression.get("class"), Expression.literal("subway")),
                        Expression.eq(Expression.get("class"), Expression.literal("aerodrome")),
                        Expression.eq(Expression.get("subclass"), Expression.literal("station")),
                        Expression.eq(Expression.get("subclass"), Expression.literal("subway_entrance")),
                    ),
                )
            }
        }
    }

    // Refine existing 3D buildings on liberty style, or add extruded 3D buildings on dark style.
    val existing3d = style.getLayer("building-3d") as? FillExtrusionLayer
    if (existing3d != null) {
        runCatching {
            existing3d.setProperties(PropertyFactory.fillExtrusionOpacity(0.84f))
        }
    } else if (style.getLayer(LEDGERLY_3D_LAYER_ID) == null && style.getSource("openmaptiles") != null) {
        runCatching {
            val buildingColor = if (forestTint) {
                android.graphics.Color.parseColor("#24352C")
            } else {
                android.graphics.Color.parseColor("#2B313B")
            }
            val extrusion = FillExtrusionLayer(LEDGERLY_3D_LAYER_ID, "openmaptiles").apply {
                setSourceLayer("building")
                minZoom = 14.5f
                setProperties(
                    PropertyFactory.fillExtrusionColor(buildingColor),
                    PropertyFactory.fillExtrusionHeight(Expression.get("render_height")),
                    PropertyFactory.fillExtrusionBase(Expression.get("render_min_height")),
                    PropertyFactory.fillExtrusionOpacity(0.85f),
                )
            }
            if (style.getLayer("building") != null) {
                style.addLayerAbove(extrusion, "building")
            } else {
                style.addLayer(extrusion)
            }
        }
    }

    // Subtle forest tint when dark QuickAdd forest backdrop is requested.
    if (dark && forestTint) {
        (style.getLayer("background") as? BackgroundLayer)?.let { bg ->
            runCatching {
                bg.setProperties(PropertyFactory.backgroundColor(android.graphics.Color.parseColor("#14201A")))
            }
        }
        (style.getLayer("water") as? FillLayer)?.let { water ->
            runCatching {
                water.setProperties(PropertyFactory.fillColor(android.graphics.Color.parseColor("#0F2620")))
            }
        }
    }
}

private fun cameraPaddingForViewport(heightPx: Int, viewportCenterYFraction: Float): DoubleArray {
    if (heightPx <= 0) return doubleArrayOf(0.0, 0.0, 0.0, 0.0)
    val clamped = viewportCenterYFraction.coerceIn(0.15f, 0.85f)
    return when {
        clamped < 0.5f -> {
            val bottomPad = ((1f - 2f * clamped) * heightPx).roundToInt().coerceAtLeast(0)
            doubleArrayOf(0.0, 0.0, 0.0, bottomPad.toDouble())
        }
        clamped > 0.5f -> {
            val topPad = ((2f * clamped - 1f) * heightPx).roundToInt().coerceAtLeast(0)
            doubleArrayOf(0.0, topPad.toDouble(), 0.0, 0.0)
        }
        else -> doubleArrayOf(0.0, 0.0, 0.0, 0.0)
    }
}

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
    twoFingerTransformOnly: Boolean = true,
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
    val lifecycleOwner = LocalLifecycleOwner.current

    remember(ctx) {
        MapLibre.getInstance(ctx.applicationContext)
        true
    }

    var me by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val hasPerm = PlaceHints.hasPermission(ctx)
    @SuppressLint("MissingPermission")
    LaunchedEffect(hasPerm) {
        if (!hasPerm) return@LaunchedEffect
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return@LaunchedEffect
        me = withTimeoutOrNull(2500L) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .minByOrNull { it.accuracy }
                ?.let { it.latitude to it.longitude }
        }
    }
    val validPins = remember(pins) { pins.filter { it.lat.isFinite() && it.lon.isFinite() } }
    val activeMe = (userLocation ?: me)?.takeIf { it.first.isFinite() && it.second.isFinite() }
    val safeMarker = marker?.takeIf { it.first.isFinite() && it.second.isFinite() }

    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    var userPanned by remember { mutableStateOf(false) }
    var cameraVersion by remember { mutableIntStateOf(0) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyleKey by remember { mutableStateOf("") }
    var isDisposed by remember { mutableStateOf(false) }

    val latestPins by rememberUpdatedState(validPins)
    val latestOnSelectPin by rememberUpdatedState(onSelectPin)
    val latestOnTapLocation by rememberUpdatedState(onTapLocation)
    val latestOnUserGesture by rememberUpdatedState(onUserGesture)
    val latestOnCenterChanged by rememberUpdatedState(onCenterChanged)
    val latestViewportFrac by rememberUpdatedState(viewportCenterYFraction)

    val mapView = remember(ctx) {
        val options = MapLibreMapOptions.createFromAttributes(ctx)
            .textureMode(true)
            .compassEnabled(false)
            .logoEnabled(false)
            .attributionEnabled(false)
        MapView(ctx, options).apply {
            onCreate(null)
            getMapAsync { map ->
                if (isDisposed || this.isDestroyed) return@getMapAsync
                map.uiSettings.apply {
                    isLogoEnabled = false
                    isAttributionEnabled = false
                    isCompassEnabled = false
                    isScrollGesturesEnabled = false
                    isZoomGesturesEnabled = false
                    isTiltGesturesEnabled = false
                    isRotateGesturesEnabled = false
                    isDoubleTapGesturesEnabled = false
                    isQuickZoomGesturesEnabled = false
                }
                map.setMinZoomPreference(2.5)
                map.setMaxZoomPreference(19.0)
                map.addOnCameraMoveListener {
                    if (!isDisposed && !this.isDestroyed) cameraVersion++
                }
                map.addOnCameraIdleListener {
                    if (!isDisposed && !this.isDestroyed) cameraVersion++
                }
                mapRef = map
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var started = false
        var resumed = false
        var disposed = false
        isDisposed = false
        val observer = LifecycleEventObserver { _, event ->
            if (disposed || mapView.isDestroyed) return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        if (!started) {
                            started = true
                            mapView.onStart()
                        }
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        if (!started) {
                            started = true
                            mapView.onStart()
                        }
                        if (!resumed) {
                            resumed = true
                            mapView.onResume()
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        if (resumed) {
                            resumed = false
                            mapView.onPause()
                        }
                    }
                    Lifecycle.Event.ON_STOP -> {
                        if (resumed) {
                            resumed = false
                            mapView.onPause()
                        }
                        if (started) {
                            started = false
                            mapView.onStop()
                        }
                    }
                    Lifecycle.Event.ON_DESTROY -> {
                        if (!disposed) {
                            disposed = true
                            isDisposed = true
                            if (resumed) {
                                resumed = false
                                mapView.onPause()
                            }
                            if (started) {
                                started = false
                                mapView.onStop()
                            }
                            mapRef = null
                            mapView.onDestroy()
                        }
                    }
                    else -> Unit
                }
            }
        }
        // LifecycleRegistry.addObserver synchronously dispatches events up to currentState.
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!disposed) {
                disposed = true
                isDisposed = true
                mapRef = null
                if (!mapView.isDestroyed) {
                    if (resumed) {
                        resumed = false
                        runCatching { mapView.onPause() }
                    }
                    if (started) {
                        started = false
                        runCatching { mapView.onStop() }
                    }
                    runCatching { mapView.onDestroy() }
                }
            }
        }
    }

    // Load or update OpenFreeMap style whenever theme or forestTint changes.
    val styleUrl = if (dark) OPENFREEMAP_DARK_STYLE else OPENFREEMAP_LIBERTY_STYLE
    val desiredStyleKey = "$styleUrl|$dark|$forestTint"
    LaunchedEffect(mapRef, desiredStyleKey) {
        val map = mapRef ?: return@LaunchedEffect
        if (isDisposed || mapView.isDestroyed) return@LaunchedEffect
        if (loadedStyleKey == desiredStyleKey) return@LaunchedEffect
        loadedStyleKey = desiredStyleKey
        runCatching {
            map.setStyle(styleUrl) { style ->
                if (isDisposed || mapView.isDestroyed) return@setStyle
                applyLedgerlyStyleTuning(style, dark = dark, forestTint = forestTint)
                cameraVersion++
            }
        }
    }

    val picked = remember(validPins, selectedPinId) { validPins.firstOrNull { it.id == selectedPinId } }
    val pinSignature = remember(validPins) { validPins.map { "${it.id}:${it.lat}:${it.lon}" } }
    val maxTotal = remember(validPins) { validPins.maxOfOrNull { it.amount } ?: 1.0 }
    val palette = remember {
        listOf(
            Color(0xFF4F87D8),
            Color(0xFF56B089),
            Color(0xFFC4A15A),
            Color(0xFF9176CC),
            Color(0xFFD97268),
            Color(0xFF56A9BB),
        )
    }
    val cats = remember(validPins) { validPins.map { it.category }.distinct().sorted() }

    fun moveMapTo(lat: Double, lon: Double, zoom: Double, animate: Boolean) {
        val map = mapRef ?: return
        if (isDisposed || mapView.isDestroyed || sizePx.width <= 0 || sizePx.height <= 0) return
        val target = safeLatLng(lat, lon) ?: return
        if (!zoom.isFinite()) return
        val z = zoom.coerceIn(2.0, 19.0)
        val pad = cameraPaddingForViewport(sizePx.height, latestViewportFrac)
        val pos = CameraPosition.Builder()
            .target(target)
            .zoom(z)
            .tilt(targetPitchForZoom(z))
            .padding(pad[0], pad[1], pad[2], pad[3])
            .build()
        val update = CameraUpdateFactory.newCameraPosition(pos)
        if (animate) {
            runCatching { map.animateCamera(update, 320) }
        } else {
            runCatching { map.moveCamera(update) }
        }
        latestOnCenterChanged?.invoke(target.latitude, target.longitude)
        cameraVersion++
    }

    // Re-apply viewport padding when container size or viewportCenterYFraction changes.
    LaunchedEffect(mapRef, sizePx, viewportCenterYFraction) {
        val map = mapRef ?: return@LaunchedEffect
        if (isDisposed || mapView.isDestroyed || sizePx.width <= 0 || sizePx.height <= 0) return@LaunchedEffect
        val cur = runCatching { map.cameraPosition }.getOrNull() ?: return@LaunchedEffect
        val target = cur.target ?: safeLatLng(fallbackCenter.first, fallbackCenter.second) ?: return@LaunchedEffect
        val z = if (cur.zoom.isFinite() && cur.zoom > 0.5) cur.zoom else fallbackZoom
        moveMapTo(target.latitude, target.longitude, z, animate = false)
    }

    LaunchedEffect(mapRef, pinSignature, sizePx, userLocation, me, fallbackCenter, fallbackZoom, focusTick) {
        if (mapRef == null || isDisposed || mapView.isDestroyed || sizePx.width <= 0 || sizePx.height <= 0) return@LaunchedEffect
        if (userPanned && focusTick == 0) return@LaunchedEffect
        if (focusTick > 0) userPanned = false
        val safeFallback = safeLatLng(fallbackCenter.first, fallbackCenter.second) ?: LatLng(25.0330, 121.5654)
        val fit = validPins.ifEmpty {
            activeMe?.let { listOf(MapPin("__me", it.first, it.second, "", 0.0)) }
                ?: listOf(MapPin("__fb", safeFallback.latitude, safeFallback.longitude, "", 0.0))
        }
        val minLat = fit.minOf { it.lat }
        val maxLat = fit.maxOf { it.lat }
        val minLon = fit.minOf { it.lon }
        val maxLon = fit.maxOf { it.lon }
        val targetLat = (minLat + maxLat) / 2.0
        val targetLon = (minLon + maxLon) / 2.0
        val targetZoom = if (validPins.size <= 1) {
            fallbackZoom
        } else {
            val latSpan = (maxLat - minLat).coerceAtLeast(0.002)
            val lonSpan = (maxLon - minLon).coerceAtLeast(0.002)
            val span = maxOf(latSpan, lonSpan * 0.85)
            (15.2 - log2(span / 0.008)).coerceIn(3.0, 16.5)
        }
        moveMapTo(targetLat, targetLon, targetZoom, animate = false)
    }

    LaunchedEffect(mapRef, selectedPinId, focusTick) {
        val p = picked ?: return@LaunchedEffect
        val map = mapRef ?: return@LaunchedEffect
        if (isDisposed || mapView.isDestroyed || sizePx.width <= 0 || sizePx.height <= 0) return@LaunchedEffect
        if (focusTick <= 0 && userPanned) return@LaunchedEffect
        val curZoom = runCatching { map.cameraPosition.zoom }.getOrNull()?.takeIf { it.isFinite() && it > 0.5 } ?: fallbackZoom
        val targetZoom = maxOf(curZoom, 15.2)
        moveMapTo(p.lat, p.lon, targetZoom, animate = true)
    }

    val useForestTint = dark && forestTint
    val bg = when {
        useForestTint -> BrandForest
        dark -> Color(0xFF17221D)
        else -> Color(0xFFF3F5F2)
    }

    val textMeasurer = rememberTextMeasurer()
    val mapFont = MaterialTheme.typography.bodySmall.fontFamily

    fun applyPanAndZoom(pan: Offset, scale: Float, centroid: Offset) {
        val map = mapRef ?: return
        if (isDisposed || mapView.isDestroyed || sizePx.width <= 0 || sizePx.height <= 0) return
        if (!scale.isFinite() || scale <= 0f || !centroid.x.isFinite() || !centroid.y.isFinite()) return
        val cur = runCatching { map.cameraPosition }.getOrNull() ?: return
        val oldZoom = cur.zoom.takeIf { it.isFinite() && it > 0.5 } ?: fallbackZoom
        val newZoom = (oldZoom + log2(scale.toDouble())).coerceIn(2.0, 19.0)
        val proj = runCatching { map.projection }.getOrNull() ?: return
        val centerPt = PointF(sizePx.width / 2f, sizePx.height * latestViewportFrac)
        val beforeCentroid = runCatching { proj.fromScreenLocation(PointF(centroid.x, centroid.y)) }.getOrNull() ?: return
        val shiftedPt = PointF(centroid.x - pan.x, centroid.y - pan.y)
        val afterShifted = runCatching { proj.fromScreenLocation(shiftedPt) }.getOrNull() ?: return
        val curTarget = cur.target ?: runCatching { proj.fromScreenLocation(centerPt) }.getOrNull() ?: return

        val dLat = afterShifted.latitude - beforeCentroid.latitude
        val dLon = afterShifted.longitude - beforeCentroid.longitude
        if (!dLat.isFinite() || !dLon.isFinite()) return
        val nextLat = (curTarget.latitude + dLat).coerceIn(-85.0, 85.0)
        val nextLon = (curTarget.longitude + dLon).coerceIn(-180.0, 180.0)

        moveMapTo(nextLat, nextLon, newZoom, animate = false)
    }

    var gestureModifier = Modifier.fillMaxSize()
    if (interactive) {
        val panZoomMod = if (twoFingerTransformOnly) {
            Modifier.pointerInput(mapRef, sizePx) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var reported = false
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2 && mapRef != null && !isDisposed && !mapView.isDestroyed) {
                            val scale = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            if (scale != 1f || pan != Offset.Zero) {
                                userPanned = true
                                if (!reported) {
                                    reported = true
                                    latestOnUserGesture()
                                }
                                applyPanAndZoom(pan, scale, centroid)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
        } else {
            Modifier.pointerInput(mapRef, sizePx) {
                detectTransformGestures { centroid, pan, scale, _ ->
                    if (mapRef != null && !isDisposed && !mapView.isDestroyed) {
                        userPanned = true
                        latestOnUserGesture()
                        applyPanAndZoom(pan, scale, centroid)
                    }
                }
            }
        }

        gestureModifier = gestureModifier
            .then(panZoomMod)
            .pointerInput(mapRef, sizePx) {
                detectTapGestures { tap ->
                    val map = mapRef ?: return@detectTapGestures
                    if (isDisposed || mapView.isDestroyed || sizePx.width <= 0 || sizePx.height <= 0) return@detectTapGestures
                    val proj = runCatching { map.projection }.getOrNull() ?: return@detectTapGestures
                    val currentPins = latestPins
                    val hit = currentPins.mapNotNull { pin ->
                        val ll = safeLatLng(pin.lat, pin.lon) ?: return@mapNotNull null
                        val sp = runCatching { proj.toScreenLocation(ll) }.getOrNull() ?: return@mapNotNull null
                        if (!sp.x.isFinite() || !sp.y.isFinite()) return@mapNotNull null
                        pin to hypot((tap.x - sp.x).toDouble(), (tap.y - sp.y).toDouble())
                    }.minByOrNull { it.second }?.takeIf { (_, d) -> d < 28.dp.toPx() }?.first
                    if (hit != null) {
                        latestOnSelectPin(hit)
                    } else if (latestOnTapLocation != null) {
                        val ll = runCatching { proj.fromScreenLocation(PointF(tap.x, tap.y)) }.getOrNull()
                        if (ll != null && ll.latitude.isFinite() && ll.longitude.isFinite()) {
                            latestOnTapLocation?.invoke(ll.latitude.coerceIn(-85.0, 85.0), ll.longitude.coerceIn(-180.0, 180.0))
                        }
                    } else {
                        latestOnSelectPin(null)
                    }
                }
            }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(bg)
            .onSizeChanged { sizePx = it },
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )

        // Compose overlay for pins, user GPS dot, picker marker, labels, attribution, and unified gestures.
        Canvas(modifier = gestureModifier) {
            // Read cameraVersion so Canvas re-projects pins smoothly on every camera move frame.
            val frameTick = cameraVersion
            val map = mapRef
            val canProject = map != null && !isDisposed && !mapView.isDestroyed && sizePx.width > 0 && sizePx.height > 0
            val proj = if (canProject) runCatching { map?.projection }.getOrNull() else null
            val curZoom = if (canProject) runCatching { map?.cameraPosition?.zoom }.getOrNull()?.takeIf { it.isFinite() } ?: fallbackZoom else fallbackZoom

            if (proj != null && frameTick >= 0) {
                fun toOffset(lat: Double, lon: Double): Offset? {
                    val ll = safeLatLng(lat, lon) ?: return null
                    val p = runCatching { proj.toScreenLocation(ll) }.getOrNull() ?: return null
                    if (!p.x.isFinite() || !p.y.isFinite()) return null
                    return Offset(p.x, p.y)
                }

                // Blue GPS indicator ("Me")
                activeMe?.let { (la, lo) ->
                    val c = toOffset(la, lo) ?: return@let
                    val blue = Color(0xFF1A73E8)
                    drawCircle(blue.copy(alpha = 0.22f), 16.dp.toPx(), c)
                    drawCircle(Color.White, 7.5.dp.toPx(), c)
                    drawCircle(blue, 5.5.dp.toPx(), c)
                }

                // Location picker marker
                safeMarker?.let { (la, lo) ->
                    val c = toOffset(la, lo) ?: return@let
                    drawCircle(markerColor.copy(alpha = 0.22f), 17.dp.toPx(), c)
                    drawCircle(Color.Black.copy(alpha = 0.18f), 8.5.dp.toPx(), c + Offset(0f, 1.dp.toPx()))
                    drawCircle(if (dark) Color(0xFFF2F0EC) else Color.White, 7.5.dp.toPx(), c)
                    drawCircle(markerColor, 5.5.dp.toPx(), c)
                    drawCircle(Color.White, 2.dp.toPx(), c)
                }

                // Store / Spending Pins
                validPins.sortedBy { if (it == picked) 1 else 0 }.forEach { pin ->
                    val c = toOffset(pin.lat, pin.lon) ?: return@forEach
                    if (forestTint) {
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
                if (!forestTint && validPins.isNotEmpty()) {
                    val labelFg = if (dark) Color(0xFFEDEDED) else Color(0xFF2B2B2B)
                    val halo = if (dark) Color(0xE617221D) else Color(0xF2FFFFFF)
                    val taken = mutableListOf<Rect>()
                    validPins.forEach { p ->
                        val cp = toOffset(p.lat, p.lon) ?: return@forEach
                        if (cp.x in -40f..(size.width + 40f) && cp.y in -20f..(size.height + 20f)) {
                            val pr = (pinR(p, maxTotal) * 0.9 + 5.0).dp.toPx()
                            taken += Rect(cp.x - pr, cp.y - pr, cp.x + pr, cp.y + pr)
                        }
                    }
                    val labeled = if (curZoom >= 15.0) {
                        validPins.sortedByDescending { it.amount }
                    } else {
                        validPins.sortedByDescending { it.amount }.take(6)
                    }

                    (listOfNotNull(picked) + labeled).distinct().forEach { pin ->
                        if (pin.label.isBlank()) return@forEach
                        val cp = toOffset(pin.lat, pin.lon) ?: return@forEach
                        if (cp.x < -40f || cp.x > size.width + 40f || cp.y < -20f || cp.y > size.height + 20f) return@forEach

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
                        val lx = cp.x + r + 6.dp.toPx()
                        val ly = cp.y - lay.size.height / 2f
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
            }

            // Attribution watermark
            val credit = textMeasurer.measure(
                text = "© OpenFreeMap · OSM",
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
                    Surface(
                        shape = CircleShape,
                        color = if (dark) Color(0xCC13261E) else Color(0xE6FFFFFF),
                        border = BorderStroke(0.75.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(dark)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .pressableScale(
                                pressedScale = 0.90f,
                                shape = CircleShape,
                                haptic = HapticStyle.LIGHT_IMPACT,
                                onClick = {
                                    val map = mapRef ?: return@pressableScale
                                    if (isDisposed || mapView.isDestroyed || sizePx.width <= 0 || sizePx.height <= 0) return@pressableScale
                                    userPanned = true
                                    val cur = runCatching { map.cameraPosition }.getOrNull() ?: return@pressableScale
                                    val target = cur.target ?: safeLatLng(fallbackCenter.first, fallbackCenter.second) ?: return@pressableScale
                                    val nextZ = ((cur.zoom.takeIf { it.isFinite() && it > 0.5 } ?: fallbackZoom) + delta).coerceIn(2.0, 19.0)
                                    moveMapTo(target.latitude, target.longitude, nextZ, animate = true)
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
