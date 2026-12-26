package dev.freenavi.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class WatchVibrationStyle {
    GENTLE,
    DOUBLE_PULSE,
    STRONG,
    OFF,
}

@Serializable
data class WatchDisplayConfig(
    val fontScale: Float = 1.0f,
    val accentHex: String = "#38BDF8",
    val vibrationStyle: WatchVibrationStyle = WatchVibrationStyle.DOUBLE_PULSE,
    val showEta: Boolean = true,
    val showSpeed: Boolean = true,
    val showStreetName: Boolean = true,
)

/**
 * Compact payload synced from Phone -> Watch (Wear OS Data Layer, BLE GATT, and Notification Bridge).
 */
@Serializable
data class WatchNavPacket(
    val isNavigating: Boolean = false,
    val maneuver: ManeuverType = ManeuverType.STRAIGHT,
    val arrow: String = "⬆",
    val distanceToTurnMeters: Int = 0,
    val streetName: String = "",
    val nextInstruction: String = "",
    val etaText: String = "--:--",
    val remainingDistanceMeters: Int = 0,
    val currentSpeedKmh: Int = 0,
    val speedLimitKmh: Int? = null,
    val isOverSpeed: Boolean = false,
    val upcomingAlert: String? = null,
    val timestampMs: Long = System.currentTimeMillis(),
)

object WatchSyncProtocol {
    const val WEAR_PATH_NAV_UPDATE = "/freenavi/nav_update"
    const val WEAR_PATH_CONFIG_UPDATE = "/freenavi/config_update"
    const val WEAR_PATH_STOP_NAV = "/freenavi/stop_nav"

    // Custom BLE GATT UUIDs for open smartwatch / Zepp OS / Gadgetbridge integration
    const val BLE_SERVICE_UUID = "6e400001-b5a3-f393-e0a9-e50e24dcca9e"
    const val BLE_NAV_CHAR_UUID = "6e400003-b5a3-f393-e0a9-e50e24dcca9e"

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodePacket(packet: WatchNavPacket): ByteArray =
        json.encodeToString(packet).encodeToByteArray()

    fun decodePacket(bytes: ByteArray): WatchNavPacket =
        json.decodeFromString(bytes.decodeToString())

    fun encodeConfig(config: WatchDisplayConfig): ByteArray =
        json.encodeToString(config).encodeToByteArray()

    fun decodeConfig(bytes: ByteArray): WatchDisplayConfig =
        json.decodeFromString(bytes.decodeToString())

    fun formatDistance(meters: Int): String = when {
        meters < 1000 -> "${(meters / 10) * 10} m"
        else -> String.format("%.1f km", meters / 1000.0)
    }
}
