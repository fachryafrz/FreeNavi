package dev.freenavi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freenavi.nav.MainUiState
import dev.freenavi.nav.NavigationViewModel
import dev.freenavi.shared.*

@Composable
fun MapScreen(
    state: MainUiState,
    vm: NavigationViewModel,
    onBack: () -> Unit,
    onOpenWatchHud: () -> Unit,
) {
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showIncidentDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(FreeNaviColors.BlackBg)) {
        // 1. Fullscreen Dark/Styled Map
        OsmMapView(
            userLocation = state.userLocation,
            userBearing = state.userBearing,
            route = state.activeRoute,
            pois = state.nearbyPois,
            speedCameras = state.speedCameras,
            incidents = state.incidents,
            mapStyle = state.mapStyle,
            isHeadingUp3D = state.isHeadingUp3D,
            isNavigating = state.isNavigating,
            recenterTrigger = recenterTrigger,
            onPoiClick = { poi -> vm.routeToPoi(poi) },
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Top-Left Back Button (or Active Turn Banner)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.isNavigating) {
                ActiveTurnBanner(packet = state.watchPacket)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MapCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        onClick = onBack,
                    )
                    if (state.statusMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = FreeNaviColors.CardSurface.copy(alpha = 0.92f),
                        ) {
                            Text(
                                text = state.statusMessage,
                                color = FreeNaviColors.TextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Right-Side Vertical Floating Controls Stack (matches G Navigation Screenshot 4)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MapCircleButton(
                icon = Icons.Default.Layers,
                contentDescription = "Switch Map Style",
                onClick = vm::cycleMapStyle,
            )
            MapCircleButton(
                icon = Icons.Default.Tune,
                contentDescription = "Travel Mode",
                onClick = { showModeDialog = true },
            )
            MapCircleButton(
                icon = if (state.isVoiceMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                contentDescription = "Toggle Voice",
                onClick = vm::toggleVoiceMute,
            )
            MapTextCircleButton(
                text = if (state.isHeadingUp3D) "3D" else "2D",
                active = state.isHeadingUp3D,
                onClick = vm::toggleHeadingUp3D,
            )
            MapCircleButton(
                icon = Icons.Default.Explore,
                contentDescription = "Recenter",
                onClick = { recenterTrigger++ },
            )
            MapCircleButton(
                icon = Icons.Default.Warning,
                contentDescription = "Report Incident",
                tint = FreeNaviColors.AccentAmber,
                onClick = { showIncidentDialog = true },
            )
        }

        // 4. Speedometer Badge (Bottom-Left above bottom sheet)
        if (state.isNavigating || state.currentSpeedKmh > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 14.dp, bottom = 158.dp),
            ) {
                SpeedometerBadge(
                    speedKmh = state.currentSpeedKmh,
                    limitKmh = state.speedLimitKmh,
                    isOverSpeed = state.watchPacket.isOverSpeed,
                )
            }
        }

        // 5. Bottom Dark Rounded Sheet (Search places + POI bar OR Active Route Bar)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(FreeNaviColors.BlackBg)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Search results list above search bar
            if (state.searchResults.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FreeNaviColors.CardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                        items(state.searchResults) { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.addWaypointAndRoute(res) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Default.Place, contentDescription = null, tint = FreeNaviColors.AccentBlue)
                                Text(
                                    text = res.displayName,
                                    color = FreeNaviColors.TextPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                )
                            }
                            HorizontalDivider(color = FreeNaviColors.Divider)
                        }
                    }
                }
            }

            if (state.activeRoute != null) {
                // Active Route / Navigation Control Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(FreeNaviColors.CardSurface)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val distKm = String.format("%.1f km", state.activeRoute.totalDistanceMeters / 1000.0)
                        val mins = (state.activeRoute.totalDurationSeconds / 60).toInt()
                        Text(
                            text = "$distKm • $mins min",
                            color = FreeNaviColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = "${state.travelMode.label} • ${state.waypoints.size} stop(s)",
                            color = FreeNaviColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    if (!state.isNavigating) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { vm.startNavigation(simulate = true) },
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Text("Sim")
                            }
                            Button(
                                onClick = { vm.startNavigation(simulate = false) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FreeNaviColors.AccentBlue),
                            ) {
                                Text("Start")
                            }
                            IconButton(onClick = vm::clearRoute) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = FreeNaviColors.TextSecondary)
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = onOpenWatchHud) {
                                Icon(Icons.Default.Watch, contentDescription = "Watch HUD", tint = FreeNaviColors.AccentBlue)
                            }
                            Button(
                                onClick = vm::stopNavigation,
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            ) {
                                Text("Stop")
                            }
                        }
                    }
                }
            }

            if (!state.isNavigating) {
                // Dark Rounded "Search places" Input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(FreeNaviColors.CardSurface)
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = FreeNaviColors.TextSecondary)
                    TextField(
                        value = state.searchQuery,
                        onValueChange = vm::updateSearchQuery,
                        placeholder = { Text("Search places", color = FreeNaviColors.TextSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { vm.performSearch() }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = FreeNaviColors.TextPrimary,
                            unfocusedTextColor = FreeNaviColors.TextPrimary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    if (state.isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else if (state.searchQuery.isNotBlank()) {
                        IconButton(onClick = vm::performSearch) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Search", tint = FreeNaviColors.AccentBlue)
                        }
                    }
                }

                // Horizontal Icon + Label POI Quick Bar (matches G Navigation Screenshot 4)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    PoiQuickItem(Icons.Default.LocalGasStation, "Gas station", state.selectedPoiCategory == PoiCategory.FUEL) {
                        vm.searchNearbyPoi(PoiCategory.FUEL)
                    }
                    PoiQuickItem(Icons.Default.Bolt, "Charging station", state.selectedPoiCategory == PoiCategory.EV_CHARGING) {
                        vm.searchNearbyPoi(PoiCategory.EV_CHARGING)
                    }
                    PoiQuickItem(Icons.Default.BatteryChargingFull, "Battery swap", state.selectedPoiCategory == PoiCategory.BATTERY_SWAP) {
                        vm.searchNearbyPoi(PoiCategory.BATTERY_SWAP)
                    }
                    PoiQuickItem(Icons.Default.LocalCafe, "Café", state.selectedPoiCategory == PoiCategory.CAFE) {
                        vm.searchNearbyPoi(PoiCategory.CAFE)
                    }
                    PoiQuickItem(Icons.Default.Atm, "ATM", state.selectedPoiCategory == PoiCategory.ATM) {
                        vm.searchNearbyPoi(PoiCategory.ATM)
                    }
                    PoiQuickItem(Icons.Default.LocalParking, "Parking", state.selectedPoiCategory == PoiCategory.PARKING) {
                        vm.searchNearbyPoi(PoiCategory.PARKING)
                    }
                    PoiQuickItem(Icons.Default.LocalHospital, "Hospital", state.selectedPoiCategory == PoiCategory.HOSPITAL) {
                        vm.searchNearbyPoi(PoiCategory.HOSPITAL)
                    }
                    PoiQuickItem(Icons.Default.LocalPharmacy, "Pharmacy", state.selectedPoiCategory == PoiCategory.PHARMACY) {
                        vm.searchNearbyPoi(PoiCategory.PHARMACY)
                    }
                }
            }
        }
    }

    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("Route Profile", color = FreeNaviColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TravelMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.travelMode == mode,
                            onClick = {
                                vm.setTravelMode(mode)
                                showModeDialog = false
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModeDialog = false }) { Text("Close") }
            },
        )
    }

    if (showIncidentDialog) {
        AlertDialog(
            onDismissRequest = { showIncidentDialog = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("Report Road Incident", color = FreeNaviColors.TextPrimary) },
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
private fun MapCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = FreeNaviColors.TextPrimary,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color(0xD91E2025))
            .border(1.dp, FreeNaviColors.PillBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MapTextCircleButton(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (active) FreeNaviColors.AccentBlue else Color(0xD91E2025))
            .border(1.dp, FreeNaviColors.PillBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun PoiQuickItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) FreeNaviColors.AccentBlue else FreeNaviColors.TextPrimary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            color = if (selected) FreeNaviColors.AccentBlue else FreeNaviColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun ActiveTurnBanner(packet: WatchNavPacket) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF00F172A),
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
                .background(if (isOverSpeed) Color(0xFFDC2626) else Color(0xE60F172A))
                .border(2.dp, if (isOverSpeed) Color.White else FreeNaviColors.PillBorder, CircleShape),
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
                    .border(3.dp, Color(0xFFEF4444), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("$limitKmh", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
    }
}
