package com.bijlialert.bihar.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.bijlialert.bihar.services.BbsmAccessibilityService
import com.bijlialert.bihar.services.BbsmNotificationListenerService

object BbsmAppBridge {
    const val BBSM_PACKAGE = BbsmAccessibilityService.BBSM_PACKAGE_NAME

    fun openBbsmApp(context: Context): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(BBSM_PACKAGE)
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } else {
            val playIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$BBSM_PACKAGE")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(playIntent)
            false
        }
    }

    fun isAccessibilityReaderEnabled(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = ComponentName(context, BbsmAccessibilityService::class.java).flattenToString()
        return enabledServices.contains(expected, ignoreCase = true) ||
            enabledServices.contains(BbsmAccessibilityService::class.java.simpleName, ignoreCase = true)
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val listeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(context, BbsmNotificationListenerService::class.java).flattenToString()
        return listeners.contains(expected, ignoreCase = true) ||
            listeners.contains(BbsmNotificationListenerService::class.java.simpleName, ignoreCase = true)
    }

    fun openAccessibilitySettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openNotificationListenerSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
