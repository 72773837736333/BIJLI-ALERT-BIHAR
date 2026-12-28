package com.bijlialert.bihar.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bijlialert.bihar.BijliAlertApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles CHUP KAREIN and REFRESH BALANCE directly from the Android notification shade
 * even when the monitoring UI is not open.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? BijliAlertApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent?.action) {
                    ACTION_SILENCE_VOICE -> {
                        app.container.alertStateMachine.onEmergencySilence()
                    }
                    ACTION_REFRESH_BALANCE -> {
                        app.container.monitoringCoordinator.onManualRefreshRequested()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SILENCE_VOICE = "com.bijlialert.bihar.ACTION_SILENCE_VOICE"
        const val ACTION_REFRESH_BALANCE = "com.bijlialert.bihar.ACTION_REFRESH_BALANCE"
    }
}
