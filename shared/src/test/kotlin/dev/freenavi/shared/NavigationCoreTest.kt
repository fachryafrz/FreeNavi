package dev.freenavi.shared

import org.junit.Assert.*
import org.junit.Test

class NavigationCoreTest {

    @Test
    fun `haversine distance between Jakarta Monas and Bundaran HI is ~2km`() {
        val monas = LatLng(-6.175392, 106.827153)
        val hi = LatLng(-6.194957, 106.823045)
        val d = GeoMath.distanceMeters(monas, hi)
        assertTrue("Expected ~2200m, got $d", d in 2000.0..2400.0)
    }

    @Test
    fun `off-route distance detects deviation from polyline`() {
        val route = listOf(
            LatLng(-6.2000, 106.8000),
            LatLng(-6.2000, 106.8100),
        )
        val onRoute = LatLng(-6.2000, 106.8050)
        val offRoute = LatLng(-6.2010, 106.8050) // ~111m south

        assertTrue(GeoMath.distanceToPolylineMeters(onRoute, route) < 1.0)
        assertTrue(GeoMath.distanceToPolylineMeters(offRoute, route) > 90.0)
    }

    @Test
    fun `osrm parser extracts steps maneuvers and maxspeed`() {
        val sampleJson = """
            {
              "code": "Ok",
              "routes": [{
                "distance": 1250.5,
                "duration": 180.0,
                "geometry": "_p~iF~ps|U_ulLnnqC_mqNvxq`@",
                "legs": [{
                  "annotation": {
                    "maxspeed": [
                      {"speed": 50, "unit": "km/h"},
                      {"unknown": true}
                    ]
                  },
                  "steps": [
                    {
                      "distance": 400.0,
                      "duration": 50.0,
                      "name": "Jl. Thamrin",
                      "maneuver": {
                        "type": "depart",
                        "modifier": "straight",
                        "location": [106.823, -6.195]
                      }
                    },
                    {
                      "distance": 850.5,
                      "duration": 130.0,
                      "name": "Jl. Sudirman",
                      "maneuver": {
                        "type": "turn",
                        "modifier": "right",
                        "location": [106.822, -6.202]
                      }
                    }
                  ]
                }]
              }]
            }
        """.trimIndent()

        val route = OsrmParser.parseRouteResponse(sampleJson, TravelMode.MOTORBIKE)
        assertNotNull(route)
        assertEquals(2, route!!.steps.size)
        assertEquals(ManeuverType.DEPART, route.steps[0].maneuver)
        assertEquals(ManeuverType.RIGHT, route.steps[1].maneuver)
        assertEquals("Jl. Sudirman", route.steps[1].streetName)
        assertEquals(listOf(50, null), route.maxSpeedsKmh)
    }

    @Test
    fun `watch sync packet round trips cleanly`() {
        val packet = WatchNavPacket(
            isNavigating = true,
            maneuver = ManeuverType.LEFT,
            arrow = ManeuverType.LEFT.arrow,
            distanceToTurnMeters = 180,
            streetName = "Jl. Gatot Subroto",
            nextInstruction = "Turn left onto Jl. Gatot Subroto",
            etaText = "14:35",
            remainingDistanceMeters = 3400,
            currentSpeedKmh = 45,
            speedLimitKmh = 60,
            isOverSpeed = false,
            upcomingAlert = null,
        )
        val decoded = WatchSyncProtocol.decodePacket(WatchSyncProtocol.encodePacket(packet))
        assertEquals(packet, decoded)
        assertEquals("180 m", WatchSyncProtocol.formatDistance(180))
        assertEquals("3.4 km", WatchSyncProtocol.formatDistance(3400))
    }
}
