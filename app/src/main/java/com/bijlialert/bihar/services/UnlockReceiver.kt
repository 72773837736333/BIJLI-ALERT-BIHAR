package com.bijlialert.bihar.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bijlialert.bihar.BijliAlertApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Dynamically registered receiver for Intent.ACTION_USER_PRESENT.
 * Triggers a cooldown-gated, single-flight balance refresh check on phone unlock.
 */
class UnlockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_USER_PRESENT) return
        val app = context.applicationContext as? BijliAlertApp ?: return
        CoroutineScope(Dispatchers.IO).launch {
            app.container.monitoringCoordinator.onPhoneUnlocked()
        }
    }
}
