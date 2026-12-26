package dev.freenavi.shared

import kotlin.math.*

object GeoMath {
    private const val EARTH_RADIUS_M = 6_371_000.0

    fun distanceMeters(a: LatLng, b: LatLng): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)

        val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_M * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    /**
     * Minimum distance in meters from [point] to any segment of [polyline].
     */
    fun distanceToPolylineMeters(point: LatLng, polyline: List<LatLng>): Double {
        if (polyline.isEmpty()) return Double.MAX_VALUE
        if (polyline.size == 1) return distanceMeters(point, polyline[0])

        var minDist = Double.MAX_VALUE
        for (i in 0 until polyline.lastIndex) {
            val d = distanceToSegmentMeters(point, polyline[i], polyline[i + 1])
            if (d < minDist) minDist = d
        }
        return minDist
    }

    private fun distanceToSegmentMeters(p: LatLng, v: LatLng, w: LatLng): Double {
        val refLat = Math.toRadians(p.lat)
        val cosLat = cos(refLat)
        val px = p.lon * cosLat
        val py = p.lat
        val vx = v.lon * cosLat
        val vy = v.lat
        val wx = w.lon * cosLat
        val wy = w.lat

        val dx = wx - vx
        val dy = wy - vy
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0.0) return distanceMeters(p, v)

        val t = (((px - vx) * dx + (py - vy) * dy) / lenSq).coerceIn(0.0, 1.0)
        val projLon = v.lon + t * (w.lon - v.lon)
        val projLat = v.lat + t * (w.lat - v.lat)
        return distanceMeters(p, LatLng(projLat, projLon))
    }

    /**
     * Decodes an OSRM polyline (precision 1e6 for polyline6, or 1e5 for polyline5).
     */
    fun decodePolyline(encoded: String, precision: Int = 6): List<LatLng> {
        val factor = 10.0.pow(precision)
        val result = ArrayList<LatLng>()
        var index = 0
        var lat = 0
        var lon = 0

        while (index < encoded.length) {
            var shift = 0
            var b: Int
            var res = 0
            do {
                b = encoded[index++].code - 63
                res = res or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20 && index < encoded.length)
            val dLat = if ((res and 1) != 0) (res shr 1).inv() else (res shr 1)
            lat += dLat

            if (index >= encoded.length) break
            shift = 0
            res = 0
            do {
                b = encoded[index++].code - 63
                res = res or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20 && index < encoded.length)
            val dLon = if ((res and 1) != 0) (res shr 1).inv() else (res shr 1)
            lon += dLon

            result.add(LatLng(lat / factor, lon / factor))
        }
        return result
    }
}
