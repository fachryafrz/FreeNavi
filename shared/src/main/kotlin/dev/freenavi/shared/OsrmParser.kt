package dev.freenavi.shared

import kotlinx.serialization.json.*
import java.util.UUID

object OsrmParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseRouteResponse(body: String, mode: TravelMode): NavRoute? {
        val root = json.parseToJsonElement(body).jsonObject
        val code = root["code"]?.jsonPrimitive?.contentOrNull
        if (code != "Ok") return null

        val routes = root["routes"]?.jsonArray ?: return null
        val firstRoute = routes.firstOrNull()?.jsonObject ?: return null

        val geometry = firstRoute["geometry"]?.jsonPrimitive?.contentOrNull ?: return null
        val points = GeoMath.decodePolyline(geometry, precision = 6)
        val totalDistance = firstRoute["distance"]?.jsonPrimitive?.doubleOrNull ?: 0.0
        val totalDuration = firstRoute["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0

        val legs = firstRoute["legs"]?.jsonArray ?: JsonArray(emptyList())
        val steps = mutableListOf<RouteStep>()
        val maxSpeeds = mutableListOf<Int?>()

        var stepIdx = 0
        for (legEl in legs) {
            val legObj = legEl.jsonObject
            val annotation = legObj["annotation"]?.jsonObject
            val maxspeedArr = annotation?.get("maxspeed")?.jsonArray
            maxspeedArr?.forEach { msEl ->
                val msObj = msEl.jsonObject
                val unknown = msObj["unknown"]?.jsonPrimitive?.booleanOrNull == true
                val speed = if (!unknown) msObj["speed"]?.jsonPrimitive?.intOrNull else null
                maxSpeeds.add(speed)
            }

            val legSteps = legObj["steps"]?.jsonArray ?: continue
            for (stepEl in legSteps) {
                val sObj = stepEl.jsonObject
                val dist = sObj["distance"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val dur = sObj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val name = sObj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    .ifBlank { "Unnamed road" }

                val maneuverObj = sObj["maneuver"]?.jsonObject
                val mType = maneuverObj?.get("type")?.jsonPrimitive?.contentOrNull.orEmpty()
                val mMod = maneuverObj?.get("modifier")?.jsonPrimitive?.contentOrNull.orEmpty()
                val exit = maneuverObj?.get("exit")?.jsonPrimitive?.intOrNull
                val locArr = maneuverObj?.get("location")?.jsonArray
                val lon = locArr?.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: 0.0
                val lat = locArr?.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: 0.0

                val maneuver = mapManeuver(mType, mMod)
                val instruction = buildInstruction(maneuver, name, exit)

                steps.add(
                    RouteStep(
                        index = stepIdx++,
                        maneuver = maneuver,
                        instruction = instruction,
                        streetName = name,
                        distanceMeters = dist,
                        durationSeconds = dur,
                        location = LatLng(lat, lon),
                        roundaboutExit = exit,
                    )
                )
            }
        }

        return NavRoute(
            id = UUID.randomUUID().toString(),
            mode = mode,
            points = points,
            steps = steps,
            totalDistanceMeters = totalDistance,
            totalDurationSeconds = totalDuration,
            maxSpeedsKmh = maxSpeeds,
        )
    }

    fun mapManeuver(type: String, modifier: String): ManeuverType = when (type) {
        "depart" -> ManeuverType.DEPART
        "arrive" -> ManeuverType.ARRIVE
        "roundabout", "rotary" -> ManeuverType.ROUNDABOUT
        else -> when (modifier) {
            "straight" -> ManeuverType.STRAIGHT
            "slight right" -> ManeuverType.SLIGHT_RIGHT
            "right" -> ManeuverType.RIGHT
            "sharp right" -> ManeuverType.SHARP_RIGHT
            "slight left" -> ManeuverType.SLIGHT_LEFT
            "left" -> ManeuverType.LEFT
            "sharp left" -> ManeuverType.SHARP_LEFT
            "uturn" -> ManeuverType.UTURN
            else -> ManeuverType.STRAIGHT
        }
    }

    private fun buildInstruction(maneuver: ManeuverType, streetName: String, exit: Int?): String =
        when (maneuver) {
            ManeuverType.ARRIVE -> "Arrive at your destination"
            ManeuverType.ROUNDABOUT -> if (exit != null) {
                "Take exit $exit onto $streetName"
            } else {
                "Enter roundabout onto $streetName"
            }
            else -> "${maneuver.spokenVerb} onto $streetName"
        }
}
