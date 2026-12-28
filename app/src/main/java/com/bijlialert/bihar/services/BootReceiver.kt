package com.bijlialert.bihar.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bijlialert.bihar.BijliAlertApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores WorkManager periodic balance monitoring after device reboot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) return

        val app = context.applicationContext as? BijliAlertApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.monitoringCoordinator.onDeviceBootCompleted()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
