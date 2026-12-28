package com.bijlialert.bihar.services

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bijlialert.bihar.BijliAlertApp
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.domain.monitoring.WorkScheduler
import com.bijlialert.bihar.utils.HindiErrorMapper
import java.util.concurrent.TimeUnit

/**
 * WorkManager background worker.
 *
 * Important compliance & architecture note:
 * Because https://biharbijlismartmeter.edfeesl.com/portal/ uses authenticated web sessions
 * with manual login/OTP/CAPTCHA and we never bypass security or reverse-engineer private APIs,
 * this worker verifies network reachability and session cookie presence.
 * - If offline: retries with exponential backoff (never clears an active negative alert).
 * - If portal session expired / unauthenticated: updates status to LOGIN_EXPIRED with clear
 *   Hindi guidance to open the official portal (never fabricates a balance and never clears
 *   an active negative alert).
 */
class BalanceWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BijliAlertApp ?: return Result.failure()
        val container = app.container
        val now = System.currentTimeMillis()

        val account = container.repository.getActiveAccount()
        if (account == null) {
            container.repository.settings.updateSyncStatus(PortalSyncStatus.IDLE, now)
            return Result.success()
        }

        if (!container.networkMonitor.isInternetAvailable()) {
            container.repository.settings.updateSyncStatus(PortalSyncStatus.NO_INTERNET, now)
            container.alertStateMachine.onSyncFailure(
                PortalSyncStatus.NO_INTERNET,
                HindiErrorMapper.toHindiMessage(PortalSyncStatus.NO_INTERNET)
            )
            return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }

        val hasSession = container.sessionManager.hasPortalSessionCookie()
        if (!hasSession) {
            container.repository.settings.updateSyncStatus(PortalSyncStatus.LOGIN_EXPIRED, now)
            container.alertStateMachine.onSyncFailure(
                PortalSyncStatus.LOGIN_EXPIRED,
                HindiErrorMapper.toHindiMessage(PortalSyncStatus.LOGIN_EXPIRED)
            )
            return Result.success()
        }

        // Session cookie exists, but interactive portal rendering happens inside Official Portal WebView
        // so OTP/CAPTCHA and layout validation remain compliant and transparent.
        container.repository.settings.updateSyncStatus(PortalSyncStatus.EXTRACTION_UNSUPPORTED, now)
        container.alertStateMachine.onSyncFailure(
            PortalSyncStatus.EXTRACTION_UNSUPPORTED,
            HindiErrorMapper.toHindiMessage(PortalSyncStatus.LOGIN_EXPIRED)
        )
        return Result.success()
    }

    companion object {
        const val PERIODIC_WORK_NAME = "bijli_alert_periodic_balance_sync"
        const val IMMEDIATE_WORK_NAME = "bijli_alert_immediate_balance_sync"
        private const val MAX_RETRIES = 3
    }
}

class AndroidWorkScheduler(private val context: Context) : WorkScheduler {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    override fun schedulePeriodicSync(intervalMinutes: Long) {
        val safeMinutes = intervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<BalanceWorker>(safeMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            BalanceWorker.PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    override fun cancelPeriodicSync() {
        workManager.cancelUniqueWork(BalanceWorker.PERIODIC_WORK_NAME)
    }

    override fun enqueueImmediateSync(triggerTag: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<BalanceWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .addTag(triggerTag)
            .build()

        workManager.enqueueUniqueWork(
            BalanceWorker.IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
