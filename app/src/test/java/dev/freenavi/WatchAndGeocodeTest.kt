package dev.freenavi

import dev.freenavi.data.RoutingService
import dev.freenavi.sync.BluetoothWatchDetector
import org.junit.Assert.*
import org.junit.Test

class WatchAndGeocodeTest {

    @Test
    fun `bluetooth detector identifies Huawei Watch GT 6 and other smartwatches`() {
        val (isHuaweiWatch, huaweiBrand) = BluetoothWatchDetector.classifyDeviceName("HUAWEI WATCH GT 6-7D4")
        assertTrue(isHuaweiWatch)
        assertEquals("Huawei HarmonyOS", huaweiBrand)

        val (isAmazfit, amazfitBrand) = BluetoothWatchDetector.classifyDeviceName("Amazfit GTR 4")
        assertTrue(isAmazfit)
        assertEquals("Amazfit (Zepp OS)", amazfitBrand)

        val (isXiaomi, xiaomiBrand) = BluetoothWatchDetector.classifyDeviceName("Xiaomi Smart Band 9")
        assertTrue(isXiaomi)
        assertEquals("Xiaomi (Mi Fitness)", xiaomiBrand)

        val (isSpeaker, _) = BluetoothWatchDetector.classifyDeviceName("JBL Flip 6")
        assertFalse(isSpeaker)
    }

    @Test
    fun `reverse geocode parser extracts display_name cleanly`() {
        val service = RoutingService()
        val json = """
            {
              "place_id": 12345,
              "display_name": "Gg. Kancil I No.100, Lenteng Agung, Jagakarsa, Jakarta Selatan"
            }
        """.trimIndent()
        assertEquals(
            "Gg. Kancil I No.100, Lenteng Agung, Jagakarsa, Jakarta Selatan",
            service.parseReverseGeocodeResponse(json)
        )
        assertNull(service.parseReverseGeocodeResponse("{}"))
    }
}
