package dev.freenavi.data

import dev.freenavi.shared.LatLng
import dev.freenavi.shared.NavRoute
import dev.freenavi.shared.OsrmParser
import dev.freenavi.shared.TravelMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class SearchPlaceResult(
    val displayName: String,
    val location: LatLng,
)

class RoutingService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Free geocoding via OpenStreetMap Nominatim (no API key).
     */
    suspend fun searchPlaces(query: String, limit: Int = 6): List<SearchPlaceResult> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=$limit"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "FreeNavi/1.0 (Open Source Watch Navigation)")
                .build()

            runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val body = resp.body?.string().orEmpty()
                    val arr = json.parseToJsonElement(body).jsonArray
                    arr.mapNotNull { el ->
                        val obj = el.jsonObject
                        val name = obj["display_name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        val lat = obj["lat"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
                        val lon = obj["lon"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
                        SearchPlaceResult(name, LatLng(lat, lon))
                    }
                }
            }.getOrDefault(emptyList())
        }

    /**
     * Free turn-by-turn routing via OSRM public server (supports multi-stop waypoints + maxspeed).
     */
    suspend fun calculateRoute(
        waypoints: List<LatLng>,
        mode: TravelMode,
    ): NavRoute? = withContext(Dispatchers.IO) {
        if (waypoints.size < 2) return@withContext null
        val coords = waypoints.joinToString(";") { "${it.lon},${it.lat}" }
        val url = "https://router.project-osrm.org/route/v1/${mode.osrmProfile}/$coords" +
            "?overview=full&geometries=polyline6&steps=true&annotations=maxspeed"

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "FreeNavi/1.0 (Open Source Watch Navigation)")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                OsrmParser.parseRouteResponse(body, mode)
            }
        }.getOrNull()
    }
}
