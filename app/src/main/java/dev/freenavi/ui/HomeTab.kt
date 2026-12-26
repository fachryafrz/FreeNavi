package dev.freenavi.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freenavi.nav.MainUiState
import dev.freenavi.shared.WatchNavPacket
import dev.freenavi.shared.WatchSyncProtocol

@Composable
fun HomeTab(
    state: MainUiState,
    onOpenMap: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenWatchDisplay: () -> Unit,
    onOpenCallerNames: () -> Unit,
    onOpenExternalNav: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onTestConnection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FreeNaviColors.BlackBg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "FreeNavi",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = FreeNaviColors.TextPrimary,
                )
                Text(
                    text = "100% Free Watch Navigation",
                    fontSize = 11.sp,
                    color = FreeNaviColors.AccentAmber,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(onClick = onTestConnection) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Send Test Turn",
                        tint = FreeNaviColors.TextPrimary,
                    )
                }
                WatchStatusPill(
                    isConnected = state.selectedWatch != null,
                    onClick = onOpenConnection,
                )
            }
        }

        // 2. Hero Circular Smartwatch Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            WatchHardwareHero(
                packet = state.watchPacket,
                onClick = onOpenWatchDisplay,
            )
        }

        // 3. Search & Current Location Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FreeNaviColors.CardSurface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FreeNaviColors.ElevatedSurface)
                    .clickable(onClick = onOpenMap)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = FreeNaviColors.TextSecondary,
                )
                Text(
                    text = "Where do you want to go?",
                    color = FreeNaviColors.TextSecondary,
                    fontSize = 16.sp,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenMap)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = FreeNaviColors.AccentBlue,
                    modifier = Modifier.padding(top = 2.dp).size(20.dp),
                )
                Column {
                    Text(
                        text = "Current location",
                        color = FreeNaviColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = state.currentAddress,
                        color = FreeNaviColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 4. 2-Column Quick Cards (Device + Watch HUD)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuickTileCard(
                icon = Icons.Default.Watch,
                iconBg = FreeNaviColors.AccentPurple,
                title = "Device",
                subtitle = state.selectedWatch?.name ?: "Tap to pair watch",
                onClick = onOpenConnection,
                modifier = Modifier.weight(1f),
            )
            QuickTileCard(
                icon = Icons.Default.Palette,
                iconBg = FreeNaviColors.AccentPink,
                title = "Watch HUD",
                subtitle = "Text, color & haptic",
                onClick = onOpenWatchDisplay,
                modifier = Modifier.weight(1f),
            )
        }

        // 5. Caller Names & External Nav Bridge Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FreeNaviColors.CardSurface),
        ) {
            HomeActionRow(
                icon = Icons.Default.Call,
                iconBg = FreeNaviColors.AccentGreen,
                title = "Caller names",
                subtitle = if (state.callerNamesEnabled) "Active for WhatsApp, Telegram & Messenger" else "Show VoIP caller on your watch",
                onClick = onOpenCallerNames,
            )
            HorizontalDivider(color = FreeNaviColors.Divider, modifier = Modifier.padding(horizontal = 16.dp))
            HomeActionRow(
                icon = Icons.Default.NearMe,
                iconBg = FreeNaviColors.AccentBlue,
                title = "Mirror Google Maps / Petal Maps",
                subtitle = if (state.externalNavBridgeEnabled) "Listening for external turn alerts" else "Forward directions from other map apps",
                onClick = onOpenExternalNav,
            )
        }

        // 6. Reliable Operation Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FreeNaviColors.CardSurface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Reliable operation",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = FreeNaviColors.TextPrimary,
            )
            Text(
                text = "These settings help your phone stay connected to your Huawei Watch GT 6 while the screen is off.",
                fontSize = 13.sp,
                color = FreeNaviColors.TextSecondary,
                lineHeight = 18.sp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ignore battery optimisation",
                    color = FreeNaviColors.TextPrimary,
                    fontSize = 14.sp,
                )
                Text(
                    text = if (state.isBatteryOptimizationIgnored) "On" else "Off",
                    color = if (state.isBatteryOptimizationIgnored) FreeNaviColors.AccentGreen else FreeNaviColors.AccentAmber,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
            }

            if (!state.isBatteryOptimizationIgnored) {
                Button(
                    onClick = onRequestBatteryOptimization,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeNaviColors.ElevatedSurface,
                        contentColor = FreeNaviColors.AccentBlue,
                    ),
                ) {
                    Text("Turn on ignore battery optimisation", fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Watch notification bridge",
                    color = FreeNaviColors.TextPrimary,
                    fontSize = 14.sp,
                )
                Text(
                    text = if (state.enableWatchNotificationBridge) "Confirmed" else "Paused",
                    color = if (state.enableWatchNotificationBridge) FreeNaviColors.TextSecondary else FreeNaviColors.AccentAmber,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun WatchStatusPill(isConnected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(FreeNaviColors.CardSurface)
            .border(1.dp, FreeNaviColors.PillBorder, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(FreeNaviColors.AccentBlue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Navigation,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
        Column {
            Text("Watch", color = FreeNaviColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (isConnected) "Ready" else "Setup",
                color = if (isConnected) FreeNaviColors.AccentGreen else FreeNaviColors.TextSecondary,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun WatchHardwareHero(
    packet: WatchNavPacket,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 180.dp, height = 210.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Watch straps + bezel
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strapW = size.width * 0.46f
            val strapX = (size.width - strapW) / 2f
            drawRoundRect(
                color = Color(0xFF1F2229),
                topLeft = Offset(strapX, 0f),
                size = Size(strapW, size.height),
                cornerRadius = CornerRadius(24f, 24f),
            )
            // Crown button
            drawRoundRect(
                color = Color(0xFF3E424D),
                topLeft = Offset(size.width * 0.88f, size.height * 0.36f),
                size = Size(14f, 34f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            // Outer watch case
            val radius = size.width * 0.45f
            drawCircle(
                color = Color(0xFF2B2F3A),
                radius = radius + 6f,
                center = center,
            )
            drawCircle(
                color = Color(0xFF0E131D),
                radius = radius,
                center = center,
            )
            // Stylized mini map roads & blue route inside watch screen
            val c = center
            drawLine(
                color = Color(0xFF283040),
                start = Offset(c.x - 52f, c.y - 24f),
                end = Offset(c.x + 56f, c.y - 24f),
                strokeWidth = 7f,
            )
            drawLine(
                color = Color(0xFF283040),
                start = Offset(c.x, c.y - 62f),
                end = Offset(c.x, c.y + 52f),
                strokeWidth = 7f,
            )
            val routePath = Path().apply {
                moveTo(c.x, c.y + 30f)
                lineTo(c.x, c.y - 24f)
                lineTo(c.x - 38f, c.y - 24f)
            }
            drawPath(
                path = routePath,
                color = Color(0xFF38BDF8),
                style = Stroke(width = 9f, cap = StrokeCap.Round),
            )
        }

        // Live HUD overlay inside circular screen
        Column(
            modifier = Modifier
                .size(144.dp)
                .clip(CircleShape)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (packet.isNavigating) packet.etaText else "14:02",
                color = Color(0xFFCBD5E1),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, Color(0xFFEF4444), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${packet.speedLimitKmh ?: 60}",
                        color = Color.Black,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC0B101A))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (packet.isNavigating) packet.arrow else "↰",
                        color = Color(0xFF38BDF8),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (packet.isNavigating) WatchSyncProtocol.formatDistance(packet.distanceToTurnMeters) else "150 m",
                        color = Color(0xFFFBBF24),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = if (packet.isNavigating) packet.streetName else "Jl. Sudirman",
                    color = Color.White,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickTileCard(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(FreeNaviColors.CardSurface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                color = FreeNaviColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            )
        }
        Text(
            text = subtitle,
            color = FreeNaviColors.TextSecondary,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeActionRow(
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
            Text(title, color = FreeNaviColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = FreeNaviColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = FreeNaviColors.TextSecondary,
        )
    }
}
