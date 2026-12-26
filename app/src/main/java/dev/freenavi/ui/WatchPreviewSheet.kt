package dev.freenavi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freenavi.shared.WatchDisplayConfig
import dev.freenavi.shared.WatchNavPacket
import dev.freenavi.shared.WatchSyncProtocol
import dev.freenavi.shared.WatchVibrationStyle

@Composable
fun WatchPreviewSheet(
    packet: WatchNavPacket,
    config: WatchDisplayConfig,
    enableBridge: Boolean,
    onToggleBridge: () -> Unit,
    onUpdateConfig: ((WatchDisplayConfig) -> WatchDisplayConfig) -> Unit,
    onClose: () -> Unit,
) {
    val accent = runCatching {
        Color(android.graphics.Color.parseColor(config.accentHex))
    }.getOrDefault(Color(0xFF38BDF8))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Smartwatch HUD & Sync", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // Live Circular Watch Preview
        Box(
            modifier = Modifier
                .size(190.dp)
                .clip(CircleShape)
                .background(Color(0xFF0B1220))
                .border(4.dp, accent, CircleShape)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = packet.arrow,
                    fontSize = (40 * config.fontScale).sp,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (packet.isNavigating) WatchSyncProtocol.formatDistance(packet.distanceToTurnMeters) else "250 m",
                    fontSize = (20 * config.fontScale).sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                if (config.showStreetName) {
                    Text(
                        text = packet.streetName.ifBlank { "Jl. Sudirman" },
                        fontSize = (12 * config.fontScale).sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (config.showEta) {
                        Text(
                            text = "ETA ${packet.etaText}",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                        )
                    }
                    if (config.showSpeed) {
                        Text(
                            text = "${packet.currentSpeedKmh} km/h",
                            fontSize = 11.sp,
                            color = if (packet.isOverSpeed) Color(0xFFF87171) else Color(0xFF34D399),
                        )
                    }
                }
            }
        }

        // Notification Bridge toggle (for Huawei, Amazfit/Zepp, Xiaomi/Mi Fitness)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Universal Watch Notification Bridge", fontWeight = FontWeight.SemiBold)
                Text(
                    "Pushes turns to Huawei Health, Zepp OS (Amazfit), Mi Fitness & Garmin",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(checked = enableBridge, onCheckedChange = { onToggleBridge() })
        }

        // Text Scale Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Watch Text Scale: ${String.format("%.1fx", config.fontScale)}")
            Slider(
                value = config.fontScale,
                onValueChange = { scale -> onUpdateConfig { it.copy(fontScale = scale) } },
                valueRange = 0.8f..1.3f,
            )
        }

        // Accent Color Picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Accent:")
            listOf("#38BDF8", "#34D399", "#FBBF24", "#F472B6", "#FFFFFF").forEach { hex ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(hex)))
                        .border(
                            width = if (config.accentHex == hex) 3.dp else 1.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape
                        )
                        .clickable { onUpdateConfig { it.copy(accentHex = hex) } }
                )
            }
        }

        // Vibration Style
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WatchVibrationStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.vibrationStyle == style,
                    onClick = { onUpdateConfig { it.copy(vibrationStyle = style) } },
                    label = { Text(style.name.lowercase().replace('_', ' '), fontSize = 11.sp) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Info lines toggles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            FilterChip(
                selected = config.showStreetName,
                onClick = { onUpdateConfig { it.copy(showStreetName = !it.showStreetName) } },
                label = { Text("Street") },
            )
            FilterChip(
                selected = config.showEta,
                onClick = { onUpdateConfig { it.copy(showEta = !it.showEta) } },
                label = { Text("ETA") },
            )
            FilterChip(
                selected = config.showSpeed,
                onClick = { onUpdateConfig { it.copy(showSpeed = !it.showSpeed) } },
                label = { Text("Speed") },
            )
        }

        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text("Done")
        }
    }
}
