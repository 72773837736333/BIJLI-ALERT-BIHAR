package com.bijlialert.bihar.services

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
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
 * Strictly scoped AccessibilityService for the official Bihar Bijli Smart Meter app
 * (package: com.sew.scm.eesl). Reads only visible balance text on the BBSM dashboard
 * to update Bijli Alert Bihar automatically without manual typing.
 */
class BbsmAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lastParsedBalance: Double? = null

    @Volatile
    private var lastUpdateMillis: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != BBSM_PACKAGE_NAME) return

        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collectText(root, sb, 0)
        val screenText = sb.toString()

        // Skip login / OTP screens so we never parse partial or unrelated numbers
        val lower = screenText.lowercase()
        if (lower.contains("enter password") || lower.contains("verify otp")) return
        if (!lower.contains("balance") && !screenText.contains("₹") && !lower.contains("rs")) return

        val balance = BalanceTextParser.extractBalanceFromText(screenText) ?: return
        val now = System.currentTimeMillis()
        if (lastParsedBalance == balance && (now - lastUpdateMillis) < DEBOUNCE_MS) return

        lastParsedBalance = balance
        lastUpdateMillis = now

        val app = application as? BijliAlertApp ?: return
        scope.launch {
            val container = app.container
            val account = container.repository.getActiveAccount() ?: ConsumerAccount(
                consumerNumber = "00000000",
                nickname = "BBSM App Auto"
            ).also { container.repository.saveAccount(it) }

            val status = BalanceEvaluator.evaluate(balance, isVerifiedLive = true)
            val snapshot = BalanceSnapshot(
                accountId = account.id,
                balanceAmount = balance,
                status = status,
                fetchedAtMillis = now,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
            )
            container.repository.saveBalanceSnapshot(snapshot)
            container.repository.settings.updateSyncStatus(PortalSyncStatus.SUCCESS, now, now)
            container.alertStateMachine.onBalanceSnapshot(snapshot)
        }
    }

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 18) return
        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let {
            sb.append(it).append('
')
        }
        node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let {
            sb.append(it).append('
')
        }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), sb, depth + 1)
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    companion object {
        const val BBSM_PACKAGE_NAME = "com.sew.scm.eesl"
        private const val DEBOUNCE_MS = 15_000L
    }
}
