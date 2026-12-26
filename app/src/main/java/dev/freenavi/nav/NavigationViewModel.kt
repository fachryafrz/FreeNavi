package dev.freenavi.nav

import android.annotation.SuppressLint
import android.app.Application
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.*
import dev.freenavi.data.IncidentRepository
import dev.freenavi.data.OverpassPoiService
import dev.freenavi.data.RoutingService
import dev.freenavi.data.SearchPlaceResult
import dev.freenavi.shared.*
import dev.freenavi.sync.WatchSyncManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class MainUiState(
    val userLocation: LatLng = LatLng(-6.2088, 106.8456), // Default Jakarta; updated by GPS
    val currentSpeedKmh: Int = 0,
    val speedLimitKmh: Int? = 60,
    val isNightMode: Boolean = false,
    val isVoiceMuted: Boolean = false,
    val travelMode: TravelMode = TravelMode.MOTORBIKE,
    val searchQuery: String = "",
    val searchResults: List<SearchPlaceResult> = emptyList(),
    val isSearching: Boolean = false,
    val waypoints: List<SearchPlaceResult> = emptyList(),
    val activeRoute: NavRoute? = null,
    val currentStepIndex: Int = 0,
    val isNavigating: Boolean = false,
    val isSimulating: Boolean = false,
    val nearbyPois: List<PoiPlace> = emptyList(),
    val selectedPoiCategory: PoiCategory? = null,
    val speedCameras: List<PoiPlace> = emptyList(),
    val incidents: List<RoadIncident> = emptyList(),
    val watchPacket: WatchNavPacket = WatchNavPacket(),
    val watchConfig: WatchDisplayConfig = WatchDisplayConfig(),
    val enableWatchNotificationBridge: Boolean = true,
    val statusMessage: String? = null,
)

class NavigationViewModel(app: Application) : AndroidViewModel(app) {
    private val routingService = RoutingService()
    private val poiService = OverpassPoiService()
    private val incidentRepo = IncidentRepository(app)
    private val watchSync = WatchSyncManager(app)
    private val voice = VoiceGuidanceManager(app)
    private val fusedLocation = LocationServices.getFusedLocationProviderClient(app)

    private val _ui = MutableStateFlow(MainUiState(incidents = incidentRepo.incidents.value))
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private var simJob: Job? = null
    private var lastRerouteTimeMs = 0L
    private var locationCallback: LocationCallback? = null

    init {
        viewModelScope.launch {
            incidentRepo.incidents.collect { list ->
                _ui.update { it.copy(incidents = list) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (locationCallback != null) return
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1500L)
            .setMinUpdateDistanceMeters(3f)
            .build()

        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (_ui.value.isSimulating) return
                val loc = result.lastLocation ?: return
                val pos = LatLng(loc.latitude, loc.longitude)
                val speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6f).roundToInt() else 0
                onPositionUpdated(pos, speedKmh)
            }
        }
        locationCallback = cb
        runCatching {
            fusedLocation.requestLocationUpdates(request, cb, Looper.getMainLooper())
        }
    }

    fun setTravelMode(mode: TravelMode) {
        _ui.update { it.copy(travelMode = mode) }
        if (_ui.value.waypoints.isNotEmpty()) {
            recalculateRoute()
        }
    }

    fun toggleNightMode() {
        _ui.update { it.copy(isNightMode = !it.isNightMode) }
    }

    fun toggleVoiceMute() {
        val next = !_ui.value.isVoiceMuted
        voice.isMuted = next
        _ui.update { it.copy(isVoiceMuted = next) }
    }

    fun updateSearchQuery(q: String) {
        _ui.update { it.copy(searchQuery = q) }
    }

    fun performSearch() {
        val q = _ui.value.searchQuery
        if (q.isBlank()) return
        viewModelScope.launch {
            _ui.update { it.copy(isSearching = true, statusMessage = null) }
            val results = routingService.searchPlaces(q)
            _ui.update {
                it.copy(
                    searchResults = results,
                    isSearching = false,
                    statusMessage = if (results.isEmpty()) "No places found for \"$q\"" else null,
                )
            }
        }
    }

    fun addWaypointAndRoute(place: SearchPlaceResult) {
        val current = _ui.value.waypoints
        val updated = if (current.size >= 5) current.drop(1) + place else current + place
        _ui.update {
            it.copy(
                waypoints = updated,
                searchResults = emptyList(),
                searchQuery = "",
            )
        }
        recalculateRoute()
    }

    fun routeToPoi(poi: PoiPlace) {
        addWaypointAndRoute(SearchPlaceResult(poi.name, poi.location))
    }

    fun clearRoute() {
        stopNavigation()
        _ui.update {
            it.copy(
                waypoints = emptyList(),
                activeRoute = null,
                currentStepIndex = 0,
                nearbyPois = emptyList(),
                selectedPoiCategory = null,
            )
        }
    }

    fun recalculateRoute() {
        val state = _ui.value
        if (state.waypoints.isEmpty()) return
        val allPoints = listOf(state.userLocation) + state.waypoints.map { it.location }

        viewModelScope.launch {
            _ui.update { it.copy(statusMessage = "Calculating route...") }
            val route = routingService.calculateRoute(allPoints, state.travelMode)
            if (route == null) {
                _ui.update { it.copy(statusMessage = "Could not calculate route. Check connection.") }
                return@launch
            }
            _ui.update {
                it.copy(
                    activeRoute = route,
                    currentStepIndex = 0,
                    statusMessage = null,
                )
            }
            // Fetch speed cameras near the route start/midpoint
            val cameras = poiService.findNearby(state.userLocation, PoiCategory.SPEED_CAMERA, 8000)
            _ui.update { it.copy(speedCameras = cameras) }
        }
    }

    fun startNavigation(simulate: Boolean = false) {
        val route = _ui.value.activeRoute ?: return
        _ui.update { it.copy(isNavigating = true, isSimulating = simulate, currentStepIndex = 0) }
        NavigationForegroundService.startOrUpdate(
            getApplication(),
            "FreeNavi Active",
            "Navigating (${route.mode.label})"
        )
        syncStepToWatch(route, 0, _ui.value.userLocation, _ui.value.currentSpeedKmh)

        if (simulate) {
            startSimulation(route)
        }
    }

    fun stopNavigation() {
        simJob?.cancel()
        simJob = null
        _ui.update {
            it.copy(
                isNavigating = false,
                isSimulating = false,
                watchPacket = WatchNavPacket(isNavigating = false),
            )
        }
        watchSync.clearWatch()
        NavigationForegroundService.stop(getApplication())
    }

    private fun startSimulation(route: NavRoute) {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            val pts = route.points
            if (pts.isEmpty()) return@launch
            val stepCount = maxOf(1, pts.size / 40)
            var idx = 0
            while (idx < pts.size && _ui.value.isSimulating) {
                val simSpeed = if (idx % 12 in 8..10) 72 else 48
                onPositionUpdated(pts[idx], simSpeed)
                idx += stepCount
                delay(1200L)
            }
            if (_ui.value.isSimulating && route.steps.isNotEmpty()) {
                val lastIdx = route.steps.lastIndex
                _ui.update { it.copy(currentStepIndex = lastIdx) }
                syncStepToWatch(route, lastIdx, pts.last(), 0)
            }
        }
    }

    private fun onPositionUpdated(pos: LatLng, speedKmh: Int) {
        val state = _ui.value
        val route = state.activeRoute

        _ui.update { it.copy(userLocation = pos, currentSpeedKmh = speedKmh) }

        if (!state.isNavigating || route == null || route.steps.isEmpty()) return

        // Off-route detection (> 50m from route polyline)
        if (!state.isSimulating) {
            val offRouteDist = GeoMath.distanceToPolylineMeters(pos, route.points)
            val now = System.currentTimeMillis()
            if (offRouteDist > 50.0 && now - lastRerouteTimeMs > 12_000L) {
                lastRerouteTimeMs = now
                voice.speakAlert("Off route. Recalculating.")
                recalculateRoute()
                return
            }
        }

        // Advance step if within 30m of the next step's maneuver point
        var stepIdx = state.currentStepIndex.coerceIn(0, route.steps.lastIndex)
        if (stepIdx < route.steps.lastIndex) {
            val nextStep = route.steps[stepIdx + 1]
            val distToNext = GeoMath.distanceMeters(pos, nextStep.location)
            if (distToNext < 35.0) {
                stepIdx++
                _ui.update { it.copy(currentStepIndex = stepIdx) }
            }
        }

        syncStepToWatch(route, stepIdx, pos, speedKmh)
    }

    private fun syncStepToWatch(route: NavRoute, stepIdx: Int, pos: LatLng, speedKmh: Int) {
        val state = _ui.value
        val step = route.steps[stepIdx]
        val nextStep = route.steps.getOrNull(stepIdx + 1)
        val distToTurn = if (nextStep != null) {
            GeoMath.distanceMeters(pos, nextStep.location).roundToInt()
        } else {
            step.distanceMeters.roundToInt()
        }

        val remainingDist = route.steps.drop(stepIdx).sumOf { it.distanceMeters }.roundToInt()
        val remainingSec = route.steps.drop(stepIdx).sumOf { it.durationSeconds }.toLong()
        val etaMs = System.currentTimeMillis() + remainingSec * 1000L
        val etaText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(etaMs))

        val limit = state.speedLimitKmh
        val isOverSpeed = limit != null && speedKmh > limit + 3

        val nearbyCam = state.speedCameras.firstOrNull {
            GeoMath.distanceMeters(pos, it.location) < 350.0
        }
        val nearbyIncident = state.incidents.firstOrNull {
            GeoMath.distanceMeters(pos, it.location) < 450.0
        }

        val alertText = when {
            isOverSpeed -> "Slow down! Limit $limit km/h"
            nearbyCam != null -> "Speed camera ahead"
            nearbyIncident != null -> "${nearbyIncident.type.emoji} ${nearbyIncident.type.label} ahead"
            else -> null
        }

        val packet = WatchNavPacket(
            isNavigating = true,
            maneuver = nextStep?.maneuver ?: step.maneuver,
            arrow = (nextStep?.maneuver ?: step.maneuver).arrow,
            distanceToTurnMeters = distToTurn,
            streetName = nextStep?.streetName ?: step.streetName,
            nextInstruction = nextStep?.instruction ?: step.instruction,
            etaText = etaText,
            remainingDistanceMeters = remainingDist,
            currentSpeedKmh = speedKmh,
            speedLimitKmh = limit,
            isOverSpeed = isOverSpeed,
            upcomingAlert = alertText,
        )

        _ui.update { it.copy(watchPacket = packet) }

        val shouldVibrate = distToTurn in 1..60 || isOverSpeed || nearbyCam != null
        watchSync.syncNavigationUpdate(
            packet = packet,
            config = state.watchConfig,
            enableNotificationBridge = state.enableWatchNotificationBridge,
            vibrateOnPhone = shouldVibrate,
        )

        if (distToTurn <= 250 && nextStep != null) {
            voice.speakTurn("step_${nextStep.index}", "In ${WatchSyncProtocol.formatDistance(distToTurn)}, ${nextStep.instruction}")
        }
        if (isOverSpeed) {
            voice.speakAlert("Speed limit $limit kilometers per hour.")
        }

        NavigationForegroundService.startOrUpdate(
            getApplication(),
            "${packet.arrow} ${WatchSyncProtocol.formatDistance(distToTurn)} • ${packet.streetName}",
            "ETA $etaText • ${WatchSyncProtocol.formatDistance(remainingDist)}"
        )
    }

    fun searchNearbyPoi(category: PoiCategory) {
        viewModelScope.launch {
            _ui.update { it.copy(selectedPoiCategory = category, statusMessage = "Searching ${category.label}...") }
            val places = poiService.findNearby(_ui.value.userLocation, category)
            _ui.update {
                it.copy(
                    nearbyPois = places,
                    statusMessage = if (places.isEmpty()) "No ${category.label} found within 5 km" else null,
                )
            }
        }
    }

    fun reportIncident(type: IncidentType) {
        incidentRepo.reportIncident(type, _ui.value.userLocation)
        _ui.update { it.copy(statusMessage = "Reported ${type.emoji} ${type.label}") }
    }

    fun updateWatchConfig(transform: (WatchDisplayConfig) -> WatchDisplayConfig) {
        val next = transform(_ui.value.watchConfig)
        _ui.update { it.copy(watchConfig = next) }
        watchSync.syncConfig(next)
    }

    fun toggleWatchNotificationBridge() {
        _ui.update { it.copy(enableWatchNotificationBridge = !it.enableWatchNotificationBridge) }
    }

    override fun onCleared() {
        super.onCleared()
        locationCallback?.let { fusedLocation.removeLocationUpdates(it) }
        voice.shutdown()
    }
}
