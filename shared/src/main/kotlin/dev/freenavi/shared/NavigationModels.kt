package dev.freenavi.shared

import kotlinx.serialization.Serializable

@Serializable
data class LatLng(
    val lat: Double,
    val lon: Double,
)

@Serializable
enum class TravelMode(val osrmProfile: String, val label: String) {
    MOTORBIKE("driving", "Motorbike"),
    CAR("driving", "Car"),
    BICYCLE("cycling", "Bicycle"),
}

@Serializable
enum class ManeuverType(val arrow: String, val spokenVerb: String) {
    STRAIGHT("⬆", "Continue straight"),
    SLIGHT_RIGHT("↗", "Keep right"),
    RIGHT("↱", "Turn right"),
    SHARP_RIGHT("⤴", "Make a sharp right"),
    SLIGHT_LEFT("↖", "Keep left"),
    LEFT("↰", "Turn left"),
    SHARP_LEFT("⤵", "Make a sharp left"),
    UTURN("↺", "Make a U-turn"),
    ROUNDABOUT("⟳", "Enter the roundabout"),
    ARRIVE("🏁", "Arrive at destination"),
    DEPART("▶", "Head out"),
}

@Serializable
data class RouteStep(
    val index: Int,
    val maneuver: ManeuverType,
    val instruction: String,
    val streetName: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val location: LatLng,
    val roundaboutExit: Int? = null,
)

@Serializable
data class NavRoute(
    val id: String,
    val mode: TravelMode,
    val points: List<LatLng>,
    val steps: List<RouteStep>,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val maxSpeedsKmh: List<Int?> = emptyList(),
)

@Serializable
enum class PoiCategory(
    val label: String,
    val osmTagKey: String,
    val osmTagValue: String,
) {
    FUEL("Fuel", "amenity", "fuel"),
    EV_CHARGING("EV Charge", "amenity", "charging_station"),
    BATTERY_SWAP("Battery Swap", "amenity", "battery_swap"),
    CAFE("Café", "amenity", "cafe"),
    ATM("ATM", "amenity", "atm"),
    PARKING("Parking", "amenity", "parking"),
    HOSPITAL("Hospital", "amenity", "hospital"),
    PHARMACY("Pharmacy", "amenity", "pharmacy"),
    SPEED_CAMERA("Speed Cam", "highway", "speed_camera"),
}

@Serializable
data class PoiPlace(
    val id: String,
    val name: String,
    val category: PoiCategory,
    val location: LatLng,
    val distanceMeters: Double? = null,
    val address: String? = null,
)

@Serializable
enum class IncidentType(val label: String, val emoji: String) {
    TRAFFIC_JAM("Traffic Jam", "🚦"),
    ACCIDENT("Accident", "⚠️"),
    FLOOD("Flood", "🌊"),
    ROADWORK("Roadwork", "🚧"),
    SPEED_TRAP("Speed Camera", "📷"),
}

@Serializable
data class RoadIncident(
    val id: String,
    val type: IncidentType,
    val location: LatLng,
    val note: String = "",
    val reportedAtEpochMs: Long,
)
