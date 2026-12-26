package dev.freenavi.wear

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import dev.freenavi.shared.WatchDisplayConfig
import dev.freenavi.shared.WatchNavPacket
import dev.freenavi.shared.WatchSyncProtocol

class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val packet by WearNavStateStore.packet.collectAsState()
            val config by WearNavStateStore.config.collectAsState()

            MaterialTheme {
                WearNavHud(packet = packet, config = config)
            }
        }
    }
}

@Composable
fun WearNavHud(packet: WatchNavPacket, config: WatchDisplayConfig) {
    val accent = runCatching {
        Color(android.graphics.Color.parseColor(config.accentHex))
    }.getOrDefault(Color(0xFF38BDF8))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!packet.isNavigating) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "FreeNavi",
                    color = accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Start a route on your phone",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = packet.arrow,
                    fontSize = (46 * config.fontScale).sp,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = WatchSyncProtocol.formatDistance(packet.distanceToTurnMeters),
                    fontSize = (22 * config.fontScale).sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                if (config.showStreetName) {
                    Text(
                        text = packet.streetName,
                        fontSize = (13 * config.fontScale).sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(4.dp))
                packet.upcomingAlert?.let { alert ->
                    Text(
                        text = alert,
                        fontSize = 11.sp,
                        color = Color(0xFFFBBF24),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (config.showEta) {
                        Text(
                            text = "ETA ${packet.etaText}",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8),
                        )
                    }
                    if (config.showSpeed) {
                        Text(
                            text = "${packet.currentSpeedKmh} km/h",
                            fontSize = 12.sp,
                            color = if (packet.isOverSpeed) Color(0xFFF87171) else Color(0xFF34D399),
                        )
                    }
                }
            }
        }
    }
}
