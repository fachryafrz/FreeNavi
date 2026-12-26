package dev.freenavi.wear

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import dev.freenavi.shared.WatchDisplayConfig
import dev.freenavi.shared.WatchNavPacket
import dev.freenavi.shared.WatchSyncProtocol
import dev.freenavi.shared.WatchVibrationStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object WearNavStateStore {
    private val _packet = MutableStateFlow(WatchNavPacket())
    val packet: StateFlow<WatchNavPacket> = _packet.asStateFlow()

    private val _config = MutableStateFlow(WatchDisplayConfig())
    val config: StateFlow<WatchDisplayConfig> = _config.asStateFlow()

    fun updatePacket(p: WatchNavPacket) {
        _packet.value = p
    }

    fun updateConfig(c: WatchDisplayConfig) {
        _config.value = c
    }
}

class WearNavListenerService : WearableListenerService() {
    override fun onMessageReceived(messageEvent: MessageEvent) {
        when (messageEvent.path) {
            WatchSyncProtocol.WEAR_PATH_NAV_UPDATE -> {
                val packet = runCatching { WatchSyncProtocol.decodePacket(messageEvent.data) }.getOrNull() ?: return
                val prevDist = WearNavStateStore.packet.value.distanceToTurnMeters
                WearNavStateStore.updatePacket(packet)
                if (packet.isNavigating && (packet.distanceToTurnMeters in 1..60 && prevDist > 60 || packet.isOverSpeed)) {
                    vibrateWatch(WearNavStateStore.config.value.vibrationStyle)
                }
            }
            WatchSyncProtocol.WEAR_PATH_CONFIG_UPDATE -> {
                val cfg = runCatching { WatchSyncProtocol.decodeConfig(messageEvent.data) }.getOrNull() ?: return
                WearNavStateStore.updateConfig(cfg)
            }
            WatchSyncProtocol.WEAR_PATH_STOP_NAV -> {
                WearNavStateStore.updatePacket(WatchNavPacket(isNavigating = false))
            }
        }
    }

    private fun vibrateWatch(style: WatchVibrationStyle) {
        if (style == WatchVibrationStyle.OFF) return
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val timings = when (style) {
            WatchVibrationStyle.GENTLE -> longArrayOf(0, 120)
            WatchVibrationStyle.DOUBLE_PULSE -> longArrayOf(0, 120, 90, 140)
            WatchVibrationStyle.STRONG -> longArrayOf(0, 280, 100, 280)
            WatchVibrationStyle.OFF -> return
        }
        vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
    }
}
