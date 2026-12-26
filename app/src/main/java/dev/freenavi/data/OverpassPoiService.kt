package dev.freenavi.data

import dev.freenavi.shared.GeoMath
import dev.freenavi.shared.LatLng
import dev.freenavi.shared.PoiCategory
import dev.freenavi.shared.PoiPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class OverpassPoiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun buildOverpassQuery(center: LatLng, category: PoiCategory, radiusMeters: Int): String {
        val k = category.osmTagKey
        val v = category.osmTagValue
        return """
            [out:json][timeout:15];
            (
              node["$k"="$v"](around:$radiusMeters,${center.lat},${center.lon});
              way["$k"="$v"](around:$radiusMeters,${center.lat},${center.lon});
            );
            out center 25;
        """.trimIndent()
    }

    suspend fun findNearby(
        center: LatLng,
        category: PoiCategory,
        radiusMeters: Int = 5000,
    ): List<PoiPlace> = withContext(Dispatchers.IO) {
        val query = buildOverpassQuery(center, category, radiusMeters)
        val form = FormBody.Builder().add("data", query).build()
        val req = Request.Builder()
            .url("https://overpass-api.de/api/interpreter")
            .post(form)
            .header("User-Agent", "FreeNavi/1.0")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                parseOverpassResponse(body, center, category)
            }
        }.getOrDefault(emptyList())
    }

    fun parseOverpassResponse(
        body: String,
        origin: LatLng,
        category: PoiCategory,
    ): List<PoiPlace> {
        val root = json.parseToJsonElement(body).jsonObject
        val elements = root["elements"]?.jsonArray ?: return emptyList()

        return elements.mapNotNull { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val lat = obj["lat"]?.jsonPrimitive?.doubleOrNull
                ?: obj["center"]?.jsonObject?.get("lat")?.jsonPrimitive?.doubleOrNull
                ?: return@mapNotNull null
            val lon = obj["lon"]?.jsonPrimitive?.doubleOrNull
                ?: obj["center"]?.jsonObject?.get("lon")?.jsonPrimitive?.doubleOrNull
                ?: return@mapNotNull null

            val tags = obj["tags"]?.jsonObject
            val name = tags?.get("name")?.jsonPrimitive?.contentOrNull
                ?: tags?.get("brand")?.jsonPrimitive?.contentOrNull
                ?: category.label
            val street = tags?.get("addr:street")?.jsonPrimitive?.contentOrNull
            val loc = LatLng(lat, lon)
            val dist = GeoMath.distanceMeters(origin, loc)

            PoiPlace(
                id = "${category.name}_$id",
                name = name,
                category = category,
                location = loc,
                distanceMeters = dist,
                address = street,
            )
        }.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
    }
}
