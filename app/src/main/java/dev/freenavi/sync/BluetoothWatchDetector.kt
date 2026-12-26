package dev.freenavi.sync

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class PairedWatchDevice(
    val name: String,
    val address: String,
    val brandHint: String,
    val isLikelyWatch: Boolean,
)

class BluetoothWatchDetector(private val context: Context) {

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<PairedWatchDevice> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return emptyList()
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()

        return runCatching {
            adapter.bondedDevices.orEmpty().map { device ->
                val name = device.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Device"
                val (isWatch, brand) = classifyDeviceName(name)
                PairedWatchDevice(
                    name = name,
                    address = device.address.orEmpty(),
                    brandHint = brand,
                    isLikelyWatch = isWatch,
                )
            }.sortedWith(compareByDescending<PairedWatchDevice> { it.isLikelyWatch }.thenBy { it.name })
        }.getOrDefault(emptyList())
    }

    companion object {
        private val WATCH_BRANDS = listOf(
            "HUAWEI" to "Huawei HarmonyOS",
            "HONOR" to "Honor Watch",
            "AMAZFIT" to "Amazfit (Zepp OS)",
            "ZEPP" to "Amazfit (Zepp OS)",
            "XIAOMI" to "Xiaomi (Mi Fitness)",
            "REDMI WATCH" to "Xiaomi (Mi Fitness)",
            "MI BAND" to "Xiaomi (Mi Fitness)",
            "GARMIN" to "Garmin",
            "GALAXY WATCH" to "Wear OS / Galaxy",
            "PIXEL WATCH" to "Wear OS",
            "TICWATCH" to "Wear OS",
            "COROS" to "Coros",
            "SUUNTO" to "Suunto",
        )

        fun classifyDeviceName(name: String): Pair<Boolean, String> {
            val upper = name.uppercase()
            for ((keyword, brand) in WATCH_BRANDS) {
                if (upper.contains(keyword)) {
                    val isWatch = upper.contains("WATCH") || upper.contains("GT") ||
                        upper.contains("BAND") || upper.contains("FIT") ||
                        upper.contains("AMAZFIT") || upper.contains("GARMIN") ||
                        upper.contains("ZEPP") || upper.contains("COROS") ||
                        upper.contains("SUUNTO") || upper.contains("TICWATCH")
                    if (isWatch) return true to brand
                }
            }
            if (upper.contains("WATCH") || upper.contains("BAND") || upper.contains("GT ")) {
                return true to "Smartwatch"
            }
            return false to "Bluetooth Device"
        }
    }
}
