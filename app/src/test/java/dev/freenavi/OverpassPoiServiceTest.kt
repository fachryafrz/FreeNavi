package dev.freenavi

import dev.freenavi.data.OverpassPoiService
import dev.freenavi.shared.LatLng
import dev.freenavi.shared.PoiCategory
import org.junit.Assert.*
import org.junit.Test

class OverpassPoiServiceTest {

    @Test
    fun `overpass response parses nodes and ways sorted by distance`() {
        val service = OverpassPoiService()
        val origin = LatLng(-6.2000, 106.8000)
        val json = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 101,
                  "lat": -6.2050,
                  "lon": 106.8000,
                  "tags": {"name": "Pertamina Far", "amenity": "fuel"}
                },
                {
                  "type": "way",
                  "id": 202,
                  "center": {"lat": -6.2010, "lon": 106.8000},
                  "tags": {"brand": "Shell Near", "amenity": "fuel", "addr:street": "Jl. Merdeka"}
                }
              ]
            }
        """.trimIndent()

        val places = service.parseOverpassResponse(json, origin, PoiCategory.FUEL)
        assertEquals(2, places.size)
        assertEquals("Shell Near", places[0].name)
        assertEquals("Jl. Merdeka", places[0].address)
        assertEquals("Pertamina Far", places[1].name)
    }
}
