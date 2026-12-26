package dev.freenavi

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freenavi.data.SearchPlaceResult
import dev.freenavi.nav.MainUiState
import dev.freenavi.nav.NavigationViewModel
import dev.freenavi.shared.*
import dev.freenavi.ui.OsmMapView
import dev.freenavi.ui.WatchPreviewSheet

class MainActivity : ComponentActivity() {
    private val vm: NavigationViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleGeoIntent(intent)
        setContent {
            val state by vm.ui.collectAsState()
            val colorScheme = if (state.isNightMode) darkColorScheme() else lightColorScheme()

            MaterialTheme(colorScheme = colorScheme) {
                FreeNaviScreen(
                    state = state,
                    vm = vm,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGeoIntent(intent)
    }

    private fun handleGeoIntent(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (data.scheme == "geo") {
            val ssp = data.schemeSpecificPart.substringBefore("?")
            val parts = ssp.split(",")
            val lat = parts.getOrNull(0)?.toDoubleOrNull()
            val lon = parts.getOrNull(1)?.toDoubleOrNull()
            if (lat != null && lon != null && (lat != 0.0 || lon != 0.0)) {
                vm.addWaypointAndRoute(SearchPlaceResult("Shared Location", LatLng(lat, lon)))
            } else {
                val query = data.getQueryParameter("q")
                if (!query.isNullOrBlank()) {
                    vm.updateSearchQuery(query)
                    vm.performSearch()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreeNaviScreen(
    state: MainUiState,
    vm: NavigationViewModel,
) {
    var showWatchSheet by remember { mutableStateOf(false) }
    var showIncidentDialog by remember { mutableStateOf(false) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            vm.startLocationUpdates()
        }
    }

    LaunchedEffect(Unit) {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }.toTypedArray()
        permissionsLauncher.launch(perms)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Fullscreen OpenStreetMap
        OsmMapView(
            userLocation = state.userLocation,
            route = state.activeRoute,
            pois = state.nearbyPois,
            speedCameras = state.speedCameras,
            incidents = state.incidents,
            isNightMode = state.isNightMode,
            isNavigating = state.isNavigating,
            onPoiClick = { poi -> vm.routeToPoi(poi) },
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Top Overlay: Turn-by-Turn HUD or Search Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.isNavigating) {
                ActiveTurnBanner(packet = state.watchPacket)
            } else {
                // Search Bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = vm::updateSearchQuery,
                            placeholder = { Text("Search destination (free OSM)...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = vm::performSearch) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                        IconButton(onClick = { showWatchSheet = true }) {
                            Icon(Icons.Default.Watch, contentDescription = "Watch HUD")
                        }
                    }
                }

                // Travel Mode + Day/Night + Mute Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TravelMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.travelMode == mode,
                            onClick = { vm.setTravelMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                    AssistChip(
                        onClick = vm::toggleNightMode,
                        label = { Text(if (state.isNightMode) "Night" else "Day") },
                        leadingIcon = {
                            Icon(
                                if (state.isNightMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    )
                    AssistChip(
                        onClick = vm::toggleVoiceMute,
                        label = { Text(if (state.isVoiceMuted) "Muted" else "Voice") },
                    )
                }

                // One-Tap Nearby POI Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PoiCategory.entries
                        .filter { it != PoiCategory.SPEED_CAMERA }
                        .forEach { cat ->
                            FilterChip(
                                selected = state.selectedPoiCategory == cat,
                                onClick = { vm.searchNearbyPoi(cat) },
                                label = { Text(cat.label, fontSize = 12.sp) },
                            )
                        }
                }
            }

            // Search Results Dropdown
            if (state.searchResults.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(state.searchResults) { res ->
                            ListItem(
                                headlineContent = { Text(res.displayName, maxLines = 2) },
                                leadingContent = { Icon(Icons.Default.Place, contentDescription = null) },
                                modifier = Modifier.clickable { vm.addWaypointAndRoute(res) },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }

            state.statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        // 3. Speedometer & Incident Report Floating Controls (Bottom Left / Right)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpeedometerBadge(
                speedKmh = state.currentSpeedKmh,
                limitKmh = state.speedLimitKmh,
                isOverSpeed = state.watchPacket.isOverSpeed,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FloatingActionButton(
                onClick = { showIncidentDialog = true },
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Icon(Icons.Default.Warning, contentDescription = "Report Incident")
            }
            if (state.isNavigating) {
                FloatingActionButton(
                    onClick = { showWatchSheet = true },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(Icons.Default.Watch, contentDescription = "Watch HUD")
                }
            }
        }

        // 4. Bottom Route / Navigation Action Bar
        if (state.activeRoute != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(12.dp),
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val distKm = String.format("%.1f km", state.activeRoute.totalDistanceMeters / 1000.0)
                        val mins = (state.activeRoute.totalDurationSeconds / 60).toInt()
                        Text(
                            text = "$distKm • $mins min (${state.travelMode.label})",
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${state.waypoints.size} stop(s) • Free OSRM",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (!state.isNavigating) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { vm.startNavigation(simulate = true) }) {
                                Text("Sim")
                            }
                            Button(onClick = { vm.startNavigation(simulate = false) }) {
                                Text("Start")
                            }
                            IconButton(onClick = vm::clearRoute) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    } else {
                        Button(
                            onClick = vm::stopNavigation,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        ) {
                            Text("Stop")
                        }
                    }
                }
            }
        }
    }

    if (showWatchSheet) {
        ModalBottomSheet(onDismissRequest = { showWatchSheet = false }) {
            WatchPreviewSheet(
                packet = state.watchPacket,
                config = state.watchConfig,
                enableBridge = state.enableWatchNotificationBridge,
                onToggleBridge = vm::toggleWatchNotificationBridge,
                onUpdateConfig = vm::updateWatchConfig,
                onClose = { showWatchSheet = false },
            )
        }
    }

    if (showIncidentDialog) {
        AlertDialog(
            onDismissRequest = { showIncidentDialog = false },
            title = { Text("Report Road Incident") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IncidentType.entries.forEach { type ->
                        FilledTonalButton(
                            onClick = {
                                vm.reportIncident(type)
                                showIncidentDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${type.emoji}  ${type.label}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIncidentDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ActiveTurnBanner(packet: WatchNavPacket) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0F172A),
        contentColor = Color.White,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = packet.arrow,
                fontSize = 36.sp,
                color = Color(0xFF38BDF8),
                fontWeight = FontWeight.Bold,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = WatchSyncProtocol.formatDistance(packet.distanceToTurnMeters),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = packet.streetName,
                    fontSize = 14.sp,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                )
                packet.upcomingAlert?.let { alert ->
                    Text(
                        text = "⚠ $alert",
                        fontSize = 12.sp,
                        color = Color(0xFFFBBF24),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("ETA ${packet.etaText}", fontSize = 13.sp, color = Color(0xFF94A3B8))
                Text(
                    WatchSyncProtocol.formatDistance(packet.remainingDistanceMeters),
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8),
                )
            }
        }
    }
}

@Composable
private fun SpeedometerBadge(speedKmh: Int, limitKmh: Int?, isOverSpeed: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (isOverSpeed) Color(0xFFDC2626) else Color(0xFF0F172A)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$speedKmh", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("km/h", color = Color(0xFFCBD5E1), fontSize = 9.sp)
            }
        }
        if (limitKmh != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Text("$limitKmh", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
    }
}
