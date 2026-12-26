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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freenavi.nav.MainUiState
import dev.freenavi.sync.PairedWatchDevice

@Composable
fun ConnectionTab(
    state: MainUiState,
    onRefreshDevices: () -> Unit,
    onSelectWatch: (PairedWatchDevice) -> Unit,
    onTestConnection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDevicePicker by remember { mutableStateOf(false) }
    var showSetupGuide by remember { mutableStateOf(false) }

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
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Connection",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = FreeNaviColors.TextPrimary,
                )
                Text(
                    text = "Phone and watch",
                    fontSize = 14.sp,
                    color = FreeNaviColors.TextSecondary,
                )
            }
            TextButton(
                onClick = {
                    onRefreshDevices()
                    showDevicePicker = true
                }
            ) {
                Text("Change device", color = FreeNaviColors.AccentBlue, fontWeight = FontWeight.SemiBold)
            }
        }

        // Watch Connection Status Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FreeNaviColors.CardSurface)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Watch,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(34.dp),
                    )
                }
                Column {
                    Text(
                        text = state.selectedWatch?.name ?: "No Watch Selected",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = FreeNaviColors.TextPrimary,
                    )
                    Text(
                        text = state.selectedWatch?.brandHint ?: "Universal Watch Bridge",
                        fontSize = 13.sp,
                        color = FreeNaviColors.TextSecondary,
                    )
                    Text(
                        text = if (state.selectedWatch != null) "Connected" else "Pair via Bluetooth",
                        fontSize = 13.sp,
                        color = if (state.selectedWatch != null) FreeNaviColors.AccentGreen else FreeNaviColors.AccentAmber,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            HorizontalDivider(color = FreeNaviColors.Divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Phone", color = FreeNaviColors.TextPrimary, fontSize = 15.sp)
                Text("Ready", color = FreeNaviColors.TextSecondary, fontSize = 15.sp)
            }

            HorizontalDivider(color = FreeNaviColors.Divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Watch", color = FreeNaviColors.TextPrimary, fontSize = 15.sp)
                Text(
                    text = if (state.selectedWatch != null) "Connected" else "Not detected",
                    color = if (state.selectedWatch != null) FreeNaviColors.AccentGreen else FreeNaviColors.TextSecondary,
                    fontSize = 15.sp,
                )
            }
        }

        // Info Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(FreeNaviColors.CardSurface)
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = FreeNaviColors.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text("Ready", color = FreeNaviColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Guidance will be sent automatically to your watch when you start a journey.",
                    color = FreeNaviColors.TextSecondary,
                    fontSize = 13.sp,
                )
            }
        }

        // Primary Blue Test Connection Button
        Button(
            onClick = onTestConnection,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FreeNaviColors.AccentBlue,
                contentColor = Color.White,
            ),
        ) {
            Text("Test connection", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        // Setup Guide Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(FreeNaviColors.CardSurface)
                .clickable { showSetupGuide = true }
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Setup Huawei Watch GT 6 / Watch Bridge",
                color = FreeNaviColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = FreeNaviColors.TextSecondary,
            )
        }
    }

    if (showDevicePicker) {
        AlertDialog(
            onDismissRequest = { showDevicePicker = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("Select Paired Watch", color = FreeNaviColors.TextPrimary) },
            text = {
                if (state.pairedWatches.isEmpty()) {
                    Text(
                        "No paired Bluetooth devices found. Make sure Bluetooth is ON, your watch is paired in Huawei Health / Zepp / Mi Fitness, and Nearby Devices permission is granted.",
                        color = FreeNaviColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.pairedWatches.forEach { dev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (dev.address == state.selectedWatch?.address)
                                            FreeNaviColors.AccentBlue.copy(alpha = 0.22f)
                                        else FreeNaviColors.ElevatedSurface
                                    )
                                    .clickable {
                                        onSelectWatch(dev)
                                        showDevicePicker = false
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(dev.name, color = FreeNaviColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                    Text(dev.brandHint, color = FreeNaviColors.TextSecondary, fontSize = 12.sp)
                                }
                                if (dev.address == state.selectedWatch?.address) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = FreeNaviColors.AccentBlue)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDevicePicker = false }) { Text("Close") }
            },
        )
    }

    if (showSetupGuide) {
        AlertDialog(
            onDismissRequest = { showSetupGuide = false },
            containerColor = FreeNaviColors.CardSurface,
            title = { Text("Huawei Watch GT 6 Setup", color = FreeNaviColors.TextPrimary) },
            text = {
                Text(
                    text = "1. Pair your Huawei Watch GT 6 in the Huawei Health app.\n\n" +
                        "2. In Huawei Health → Devices → HUAWEI WATCH GT 6 → Notifications, turn ON notifications for FreeNavi.\n\n" +
                        "3. In FreeNavi Home → Reliable operation, enable 'Ignore battery optimisation' so turn updates keep sending with the screen off.\n\n" +
                        "4. Tap 'Test connection' to verify your GT 6 vibrates and displays the test turn.",
                    color = FreeNaviColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { showSetupGuide = false }) { Text("Got it") }
            },
        )
    }
}
