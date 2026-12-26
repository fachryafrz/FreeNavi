package dev.freenavi.ui

import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import dev.freenavi.shared.LatLng
import dev.freenavi.shared.NavRoute
import dev.freenavi.shared.PoiPlace
import dev.freenavi.shared.RoadIncident
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay

@Composable
fun OsmMapView(
    userLocation: LatLng,
    route: NavRoute?,
    pois: List<PoiPlace>,
    speedCameras: List<PoiPlace>,
    incidents: List<RoadIncident>,
    isNightMode: Boolean,
    isNavigating: Boolean,
    onPoiClick: (PoiPlace) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mapView = remember {
        Configuration.getInstance().userAgentValue = "FreeNavi/1.0"
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.5)
            controller.setCenter(GeoPoint(userLocation.lat, userLocation.lon))
        }
    }

    DisposableEffect(Unit) {
        mapView.onResume()
        onDispose { mapView.onPause() }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlayManager.tilesOverlay.setColorFilter(
                if (isNightMode) TilesOverlay.INVERT_COLORS else null
            )

            map.overlays.clear()

            // Route polyline
            if (route != null && route.points.isNotEmpty()) {
                val line = Polyline(map).apply {
                    setPoints(route.points.map { GeoPoint(it.lat, it.lon) })
                    outlinePaint.color = Color.parseColor("#38BDF8")
                    outlinePaint.strokeWidth = 14f
                }
                map.overlays.add(line)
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

            // User location marker
            val userMarker = Marker(map).apply {
                position = GeoPoint(userLocation.lat, userLocation.lon)
                title = "You"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
            map.overlays.add(userMarker)

            if (isNavigating) {
                map.controller.animateTo(GeoPoint(userLocation.lat, userLocation.lon))
            }

            map.invalidate()
        }
    )
}
