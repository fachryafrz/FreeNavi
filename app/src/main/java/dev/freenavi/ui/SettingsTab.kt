package dev.freenavi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freenavi.nav.MainUiState
import dev.freenavi.nav.MapTileStyle
import dev.freenavi.shared.TravelMode

@Composable
fun SettingsTab(
    state: MainUiState,
    onOpenWatchDisplay: () -> Unit,
    onSetTravelMode: (TravelMode) -> Unit,
    onToggleVoiceMute: () -> Unit,
    onSetMapStyle: (MapTileStyle) -> Unit,
    onToggleCallerNames: () -> Unit,
    onToggleExternalNav: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onClearLocalData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGuidanceDialog by remember { mutableStateOf(false) }
    var showCallerDialog by remember { mutableStateOf(false) }
    var showAppDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FreeNaviColors.BlackBg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Settings",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = FreeNaviColors.TextPrimary,
        )

        // Open Source License Banner (replaces Account & Premium paywall)
        SettingsSectionLabel("License & Plan")
        SettingsGroupCard {
            SettingsItemRow(
                icon = Icons.Default.Verified,
                iconBg = FreeNaviColors.AccentAmber,
                title = "100% Free & Open Source",
                subtitle = "No subscription, no ads, powered by OSM & OSRM",
                onClick = { showAboutDialog = true },
            )
        }

        // Device & Navigation
        SettingsSectionLabel("Device & navigation")
        SettingsGroupCard {
            SettingsItemRow(
                icon = Icons.Default.TurnRight,
                iconBg = FreeNaviColors.AccentBlue,
                title = "On-road guidance",
                subtitle = "${state.travelMode.label} • Voice ${if (state.isVoiceMuted) "Muted" else "On"}",
                onClick = { showGuidanceDialog = true },
            )
            SettingsDivider()
            SettingsItemRow(
                icon = Icons.Default.Watch,
                iconBg = FreeNaviColors.AccentPurple,
                title = "Watch display",
                subtitle = "Text scale, accent color, vibration & bridge",
                onClick = onOpenWatchDisplay,
            )
            SettingsDivider()
            SettingsItemRow(
                icon = Icons.Default.Call,
                iconBg = FreeNaviColors.AccentGreen,
                title = "Caller names & Maps bridge",
                subtitle = if (state.isNotificationListenerGranted) "Notification access granted" else "Tap to configure",
                onClick = { showCallerDialog = true },
            )
            SettingsDivider()
            SettingsItemRow(
                icon = Icons.Default.Shield,
                iconBg = FreeNaviColors.AccentCyan,
                title = "Connection reliability",
                subtitle = if (state.isBatteryOptimizationIgnored) "Battery unrestricted" else "Tap to allow background run",
                onClick = onRequestBatteryOptimization,
            )
        }

        // App & Data
        SettingsSectionLabel("App & data")
        SettingsGroupCard {
            SettingsItemRow(
                icon = Icons.Default.Palette,
                iconBg = FreeNaviColors.AccentPink,
                title = "App",
                subtitle = "Map style: ${state.mapStyle.label}",
                onClick = { showAppDialog = true },
            )
            SettingsDivider()
            SettingsItemRow(
                icon = Icons.Default.DeleteOutline,
                iconBg = Color(0xFF9333EA),
                title = "Privacy & data",
                subtitle = "Clear saved road incidents (${state.incidents.size})",
                onClick = onClearLocalData,
            )
            SettingsDivider()
            SettingsItemRow(
                icon = Icons.Default.Info,
                iconBg = Color(0xFF64748B),
                title = "About FreeNavi",
                subtitle = "v2.0.0 • OpenStreetMap / OSRM / Overpass",
                onClick = { showAboutDialog = true },
            )
        }
    }

    if (showGuidanceDialog) {
        AlertDialog(
            onDismissRequest = { showGuidanceDialog = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("On-road guidance", color = FreeNaviColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Travel Mode", color = FreeNaviColors.TextSecondary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TravelMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.travelMode == mode,
                                onClick = { onSetTravelMode(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Spoken voice directions", color = FreeNaviColors.TextPrimary)
                        Switch(checked = !state.isVoiceMuted, onCheckedChange = { onToggleVoiceMute() })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuidanceDialog = false }) { Text("Done") }
            },
        )
    }

    if (showCallerDialog) {
        AlertDialog(
            onDismissRequest = { showCallerDialog = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("Caller Names & Maps Bridge", color = FreeNaviColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!state.isNotificationListenerGranted) {
                        Text(
                            "Grant Notification Access to FreeNavi so it can forward VoIP caller names (WhatsApp, Telegram, Messenger) or Google Maps/Petal Maps turns to your watch.",
                            color = FreeNaviColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                        Button(
                            onClick = onOpenNotificationAccessSettings,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Open Notification Access Settings")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Forward VoIP Caller Names", color = FreeNaviColors.TextPrimary)
                        Switch(checked = state.callerNamesEnabled, onCheckedChange = { onToggleCallerNames() })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Mirror Google / Petal Maps", color = FreeNaviColors.TextPrimary)
                        Switch(checked = state.externalNavBridgeEnabled, onCheckedChange = { onToggleExternalNav() })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCallerDialog = false }) { Text("Done") }
            },
        )
    }

    if (showAppDialog) {
        AlertDialog(
            onDismissRequest = { showAppDialog = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("Map Appearance", color = FreeNaviColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MapTileStyle.entries.forEach { style ->
                        FilterChip(
                            selected = state.mapStyle == style,
                            onClick = { onSetMapStyle(style) },
                            label = { Text("${style.label} Map Style") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppDialog = false }) { Text("Done") }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("About FreeNavi", color = FreeNaviColors.TextPrimary) },
            text = {
                Text(
                    "FreeNavi v2.0.0\n\nA free, open-source alternative to G Navigation.\n\n" +
                        "• Maps: OpenStreetMap & CartoDB\n" +
                        "• Routing: OSRM (Motorbike / Car / Bicycle)\n" +
                        "• Nearby POIs & Speed Cams: Overpass API\n" +
                        "• Watch Sync: Universal Notification Bridge (Huawei Watch GT 6, Amazfit, Xiaomi, Garmin) + Wear OS\n\n" +
                        "Source: github.com/fachryafrz/FreeNavi",
                    color = FreeNaviColors.TextSecondary,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = FreeNaviColors.TextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(FreeNaviColors.CardSurface),
        content = content,
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = FreeNaviColors.Divider, modifier = Modifier.padding(start = 66.dp, end = 16.dp))
}

@Composable
private fun SettingsItemRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = FreeNaviColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = FreeNaviColors.TextSecondary, fontSize = 12.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = FreeNaviColors.TextSecondary)
    }
}
