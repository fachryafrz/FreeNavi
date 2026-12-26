package dev.freenavi.ui

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import dev.freenavi.nav.MapTileStyle
import dev.freenavi.shared.LatLng
import dev.freenavi.shared.NavRoute
import dev.freenavi.shared.PoiPlace
import dev.freenavi.shared.RoadIncident
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

private val CARTO_DARK_MATTER: OnlineTileSourceBase = XYTileSource(
    "CartoDBDarkMatter",
    0, 19, 256, ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/dark_all/",
        "https://b.basemaps.cartocdn.com/dark_all/",
        "https://c.basemaps.cartocdn.com/dark_all/",
    ),
    "© OpenStreetMap contributors © CARTO"
)

private val CARTO_VOYAGER: OnlineTileSourceBase = XYTileSource(
    "CartoDBVoyager",
    0, 19, 256, ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://c.basemaps.cartocdn.com/rastertiles/voyager/",
    ),
    "© OpenStreetMap contributors © CARTO"
)

private fun createNavigationPuckDrawable(context: Context): Drawable {
    val size = 84
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    // Soft outer glow
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(70, 47, 128, 237)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, 36f, glowPaint)

    // Arrow path pointing up (north)
    val arrow = Path().apply {
        moveTo(cx, 12f)
        lineTo(size - 16f, size - 16f)
        lineTo(cx, size - 28f)
        lineTo(16f, size - 16f)
        close()
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2F80ED")
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeJoin = Paint.Join.ROUND
    }

    canvas.drawPath(arrow, fillPaint)
    canvas.drawPath(arrow, strokePaint)
    return BitmapDrawable(context.resources, bmp)
}

@Composable
fun OsmMapView(
    userLocation: LatLng,
    userBearing: Float,
    route: NavRoute?,
    pois: List<PoiPlace>,
    speedCameras: List<PoiPlace>,
    incidents: List<RoadIncident>,
    mapStyle: MapTileStyle,
    isHeadingUp3D: Boolean,
    isNavigating: Boolean,
    recenterTrigger: Int,
    onPoiClick: (PoiPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val navPuckDrawable = remember { createNavigationPuckDrawable(context) }

    val mapView = remember {
        Configuration.getInstance().userAgentValue = "FreeNavi/2.0"
        MapView(context).apply {
            setTileSource(CARTO_DARK_MATTER)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            controller.setCenter(GeoPoint(userLocation.lat, userLocation.lon))
        }
    }

    var lastRecenter = remember { 0 }

    DisposableEffect(Unit) {
        mapView.onResume()
        onDispose { mapView.onPause() }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            val desiredSource = when (mapStyle) {
                MapTileStyle.DARK_MATTER -> CARTO_DARK_MATTER
                MapTileStyle.VOYAGER_DAY -> CARTO_VOYAGER
                MapTileStyle.OSM_STANDARD -> TileSourceFactory.MAPNIK
            }
            if (map.tileProvider.tileSource.name() != desiredSource.name()) {
                map.setTileSource(desiredSource)
            }

            map.mapOrientation = if (isHeadingUp3D) -userBearing else 0f

            map.overlays.clear()

            // Route polyline
            if (route != null && route.points.isNotEmpty()) {
                val borderLine = Polyline(map).apply {
                    setPoints(route.points.map { GeoPoint(it.lat, it.lon) })
                    outlinePaint.color = Color.parseColor("#1D4ED8")
                    outlinePaint.strokeWidth = 20f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                }
                val innerLine = Polyline(map).apply {
                    setPoints(route.points.map { GeoPoint(it.lat, it.lon) })
                    outlinePaint.color = Color.parseColor("#38BDF8")
                    outlinePaint.strokeWidth = 12f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                }
                map.overlays.add(borderLine)
                map.overlays.add(innerLine)
            }

            // POI markers
            for (poi in pois) {
                val m = Marker(map).apply {
                    position = GeoPoint(poi.location.lat, poi.location.lon)
                    title = "${poi.category.label}: ${poi.name}"
                    snippet = poi.address ?: "Tap to route here"
                    setOnMarkerClickListener { _, _ ->
                        onPoiClick(poi)
                        true
                    }
                }
                map.overlays.add(m)
            }

            // Speed camera markers
            for (cam in speedCameras) {
                val m = Marker(map).apply {
                    position = GeoPoint(cam.location.lat, cam.location.lon)
                    title = "📷 Speed Camera"
                }
                map.overlays.add(m)
            }

            // Incident markers
            for (inc in incidents) {
                val m = Marker(map).apply {
                    position = GeoPoint(inc.location.lat, inc.location.lon)
                    title = "${inc.type.emoji} ${inc.type.label}"
                }
                map.overlays.add(m)
            }

            // Blue directional navigation puck
            val userMarker = Marker(map).apply {
                position = GeoPoint(userLocation.lat, userLocation.lon)
                title = "You"
                icon = navPuckDrawable
                rotation = if (isHeadingUp3D) 0f else userBearing
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
            map.overlays.add(userMarker)

            if (isNavigating || recenterTrigger != lastRecenter) {
                lastRecenter = recenterTrigger
                map.controller.animateTo(GeoPoint(userLocation.lat, userLocation.lon))
            }

            map.invalidate()
        }
    )
}
