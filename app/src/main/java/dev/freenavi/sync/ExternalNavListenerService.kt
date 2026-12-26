package dev.freenavi.sync

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Optional NotificationListenerService that:
 * 1. Forwards incoming VoIP caller names (WhatsApp, Telegram, Messenger, Viber, Zalo) to the watch.
 * 2. Mirrors active navigation notifications from Google Maps / Petal Maps when enabled.
 */
class ExternalNavListenerService : NotificationListenerService() {

    private var watchSync: WatchSyncManager? = null

    override fun onCreate() {
        super.onCreate()
        watchSync = WatchSyncManager(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notif = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val extras = notif.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        // 1. VoIP Caller Names bridge
        if (callerNamesEnabled && pkg in VOIP_PACKAGES) {
            val isCall = notif.category == Notification.CATEGORY_CALL ||
                text.contains("calling", ignoreCase = true) ||
                text.contains("incoming", ignoreCase = true) ||
                text.contains("panggilan", ignoreCase = true)
            if (isCall && title.isNotBlank()) {
                val appLabel = VOIP_PACKAGES[pkg] ?: "Call"
                watchSync?.forwardCallerName(appLabel, title)
            }
        }

        // 2. External Maps (Google Maps / Petal Maps) navigation bridge
        if (externalNavBridgeEnabled && pkg in EXTERNAL_NAV_PACKAGES) {
            val isNav = notif.category == Notification.CATEGORY_NAVIGATION || sbn.isOngoing
            if (isNav) {
                val label = EXTERNAL_NAV_PACKAGES[pkg] ?: "Maps"
                watchSync?.forwardExternalNavigation(label, title, text)
            }
        }
    }

    companion object {
        @Volatile
        var callerNamesEnabled: Boolean = false

        @Volatile
        var externalNavBridgeEnabled: Boolean = false

        private val VOIP_PACKAGES = mapOf(
            "com.whatsapp" to "WhatsApp",
            "com.whatsapp.w4b" to "WhatsApp Business",
            "org.telegram.messenger" to "Telegram",
            "com.facebook.orca" to "Messenger",
            "com.viber.voip" to "Viber",
            "com.zing.zalo" to "Zalo",
        )

        private val EXTERNAL_NAV_PACKAGES = mapOf(
            "com.google.android.apps.maps" to "Google Maps",
            "com.huawei.maps.app" to "Petal Maps",
            "com.waze" to "Waze",
        )

        fun isNotificationAccessGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val cn = ComponentName(context, ExternalNavListenerService::class.java)
            return flat.contains(cn.flattenToString()) || flat.contains(context.packageName)
        }
    }
}
