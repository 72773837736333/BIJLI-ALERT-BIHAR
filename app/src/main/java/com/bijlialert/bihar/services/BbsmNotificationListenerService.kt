package com.bijlialert.bihar.services

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.bijlialert.bihar.BijliAlertApp
import com.bijlialert.bihar.data.models.BalanceSnapshot
import com.bijlialert.bihar.data.models.ConsumerAccount
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.data.models.SyncSource
import com.bijlialert.bihar.domain.balance.BalanceEvaluator
import com.bijlialert.bihar.portal.extraction.BalanceTextParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Runs 24/7 in the background (when user grants Notification Access) to automatically capture
 * balance alerts and recharge confirmations sent by the official Bihar Bijli Smart Meter app
 * (com.sew.scm.eesl) or SBPDCL SMS notifications.
 */
class BbsmNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        // Ignore our own notifications to avoid feedback loops
        if (pkg == packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val combined = listOf(title, text, bigText).joinToString(" ")
        val lower = combined.lowercase()

        val isBbsmApp = pkg == BbsmAccessibilityService.BBSM_PACKAGE_NAME
        val isSbpdclAlert = lower.contains("sbpdcl") ||
            lower.contains("smart meter") ||
            lower.contains("bijli") ||
            lower.contains("prepaid meter")

        if (!isBbsmApp && !isSbpdclAlert) return

        val parsedBalance = BalanceTextParser.extractBalanceFromText(combined)
        val isExplicitNegativeWarning = parsedBalance == null && (
            lower.contains("negative balance") ||
                lower.contains("minus") ||
                lower.contains("balance is low") && lower.contains("disconnect")
            )

        val finalBalance = parsedBalance ?: if (isExplicitNegativeWarning) -1.0 else return
        val now = System.currentTimeMillis()
        val app = application as? BijliAlertApp ?: return

        scope.launch {
            val container = app.container
            val account = container.repository.getActiveAccount() ?: ConsumerAccount(
                consumerNumber = "00000000",
                nickname = "SBPDCL Auto"
            ).also { container.repository.saveAccount(it) }

            val status = BalanceEvaluator.evaluate(finalBalance, isVerifiedLive = true)
            val snapshot = BalanceSnapshot(
                accountId = account.id,
                balanceAmount = finalBalance,
                status = status,
                fetchedAtMillis = now,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_BACKGROUND
            )
            container.repository.saveBalanceSnapshot(snapshot)
            container.repository.settings.updateSyncStatus(PortalSyncStatus.SUCCESS, now, now)
            container.alertStateMachine.onBalanceSnapshot(snapshot)
        }
    }
}
