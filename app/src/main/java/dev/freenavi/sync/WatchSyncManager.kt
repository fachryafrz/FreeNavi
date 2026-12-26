package dev.freenavi.sync

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.google.android.gms.wearable.Wearable
import dev.freenavi.shared.ManeuverType
import dev.freenavi.shared.WatchDisplayConfig
import dev.freenavi.shared.WatchNavPacket
import dev.freenavi.shared.WatchSyncProtocol
import dev.freenavi.shared.WatchVibrationStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Syncs live turn-by-turn directions, test pings, and caller alerts to smartwatches via:
 * 1. Wear OS MessageClient (for the FreeNavi Wear OS companion app)
 * 2. Universal Watch Notification Bridge (mirrors turns to Huawei Health, Amazfit/Zepp, Xiaomi/Mi Fitness, Garmin)
 */
class WatchSyncManager(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_WATCH_BRIDGE = "freenavi_watch_bridge"
        const val NOTIF_WATCH_BRIDGE_ID = 2002
        const val NOTIF_CALLER_BRIDGE_ID = 2003
        const val NOTIF_TEST_PING_ID = 2004
    }

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_WATCH_BRIDGE,
            "Smartwatch Turn Bridge",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Mirrors turn-by-turn directions to Huawei, Amazfit, Xiaomi, and other watches"
            setShowBadge(false)
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun syncNavigationUpdate(
        packet: WatchNavPacket,
        config: WatchDisplayConfig,
        enableNotificationBridge: Boolean,
        vibrateOnPhone: Boolean = false,
    ) {
        sendToWearOs(WatchSyncProtocol.WEAR_PATH_NAV_UPDATE, WatchSyncProtocol.encodePacket(packet))

        if (enableNotificationBridge && packet.isNavigating) {
            postWatchBridgeNotification(packet, config)
        } else if (!packet.isNavigating) {
            notificationManager.cancel(NOTIF_WATCH_BRIDGE_ID)
        }

        if (vibrateOnPhone) {
            triggerVibration(config.vibrationStyle)
        }
    }

    fun sendTestConnection(watchName: String?, config: WatchDisplayConfig) {
        val target = watchName?.takeIf { it.isNotBlank() } ?: "Smartwatch"
        val testPacket = WatchNavPacket(
            isNavigating = true,
            maneuver = ManeuverType.RIGHT,
            arrow = ManeuverType.RIGHT.arrow,
            distanceToTurnMeters = 150,
            streetName = "Test Connection • $target",
            nextInstruction = "FreeNavi watch bridge is ready",
            etaText = "14:30",
            remainingDistanceMeters = 1200,
            currentSpeedKmh = 45,
            speedLimitKmh = 60,
        )
        sendToWearOs(WatchSyncProtocol.WEAR_PATH_NAV_UPDATE, WatchSyncProtocol.encodePacket(testPacket))

        val notif = NotificationCompat.Builder(context, CHANNEL_WATCH_BRIDGE)
            .setSmallIcon(android.R.drawable.ic_menu_directions)
            .setContentTitle("↱ 150 m • FreeNavi Test")
            .setContentText("Connected to $target — turn guidance is ready!")
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIF_TEST_PING_ID, notif)
        triggerVibration(config.vibrationStyle)
    }

    fun forwardCallerName(appLabel: String, callerName: String) {
        val notif = NotificationCompat.Builder(context, CHANNEL_WATCH_BRIDGE)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle("📞 $callerName")
            .setContentText("Incoming $appLabel call")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(NOTIF_CALLER_BRIDGE_ID, notif)
    }

    fun forwardExternalNavigation(sourceApp: String, title: String, text: String) {
        val notif = NotificationCompat.Builder(context, CHANNEL_WATCH_BRIDGE)
            .setSmallIcon(android.R.drawable.ic_menu_directions)
            .setContentTitle("🧭 $title")
            .setContentText(if (text.isNotBlank()) "$text • via $sourceApp" else "via $sourceApp")
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(false)
            .build()
        notificationManager.notify(NOTIF_WATCH_BRIDGE_ID, notif)
    }

    fun syncConfig(config: WatchDisplayConfig) {
        sendToWearOs(WatchSyncProtocol.WEAR_PATH_CONFIG_UPDATE, WatchSyncProtocol.encodeConfig(config))
    }

    fun clearWatch() {
        notificationManager.cancel(NOTIF_WATCH_BRIDGE_ID)
        sendToWearOs(WatchSyncProtocol.WEAR_PATH_STOP_NAV, ByteArray(0))
    }

    private fun postWatchBridgeNotification(packet: WatchNavPacket, config: WatchDisplayConfig) {
        val distText = WatchSyncProtocol.formatDistance(packet.distanceToTurnMeters)
        val title = "${packet.arrow} $distText • ${packet.streetName}"
        val details = buildList {
            if (packet.nextInstruction.isNotBlank()) add(packet.nextInstruction)
            if (config.showEta && packet.etaText != "--:--") {
                add("ETA ${packet.etaText} (${WatchSyncProtocol.formatDistance(packet.remainingDistanceMeters)})")
            }
            if (config.showSpeed) {
                val limitStr = packet.speedLimitKmh?.let { " / Limit $it" }.orEmpty()
                add("${packet.currentSpeedKmh} km/h$limitStr")
            }
            packet.upcomingAlert?.let { add("⚠ $it") }
        }.joinToString(" • ")

        val notif = NotificationCompat.Builder(context, CHANNEL_WATCH_BRIDGE)
            .setSmallIcon(android.R.drawable.ic_menu_directions)
            .setContentTitle(title)
            .setContentText(details)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(false)
            .setOngoing(false) // Non-ongoing so Huawei Health / Zepp / Mi Fitness push it to the watch
            .build()

        notificationManager.notify(NOTIF_WATCH_BRIDGE_ID, notif)
    }

    private fun sendToWearOs(path: String, payload: ByteArray) {
        scope.launch {
            runCatching {
                val nodeClient = Wearable.getNodeClient(context)
                val msgClient = Wearable.getMessageClient(context)
                nodeClient.connectedNodes.addOnSuccessListener { nodes ->
                    for (node in nodes) {
                        msgClient.sendMessage(node.id, path, payload)
                    }
                }
            }
        }
    }

    private fun triggerVibration(style: WatchVibrationStyle) {
        if (style == WatchVibrationStyle.OFF) return
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val timings = when (style) {
            WatchVibrationStyle.GENTLE -> longArrayOf(0, 120)
            WatchVibrationStyle.DOUBLE_PULSE -> longArrayOf(0, 120, 90, 140)
            WatchVibrationStyle.STRONG -> longArrayOf(0, 280, 100, 280)
            WatchVibrationStyle.OFF -> return
        }
        vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
    }
}
