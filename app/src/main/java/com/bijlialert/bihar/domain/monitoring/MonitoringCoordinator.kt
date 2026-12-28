package com.bijlialert.bihar.domain.monitoring

import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.data.repository.SettingsRepository
import com.bijlialert.bihar.utils.ConnectivityChecker
import java.util.concurrent.atomic.AtomicBoolean

interface WorkScheduler {
    fun schedulePeriodicSync(intervalMinutes: Long)
    fun cancelPeriodicSync()
    fun enqueueImmediateSync(triggerTag: String)
}

enum class RefreshTriggerResult {
    ENQUEUED,
    SKIPPED_DUPLICATE_IN_FLIGHT,
    SKIPPED_COOLDOWN,
    SKIPPED_NO_INTERNET,
    SKIPPED_DISABLED
}

/**
 * Coordinates automatic periodic sync, phone-unlock sync with cooldown,
 * single-flight deduplication, and post-reboot restoration.
 */
class MonitoringCoordinator(
    private val settingsRepository: SettingsRepository,
    private val connectivityChecker: ConnectivityChecker,
    private val workScheduler: WorkScheduler,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val syncInFlight = AtomicBoolean(false)

    @Volatile
    private var lastUnlockTriggerMillis: Long = 0L

    suspend fun syncPeriodicScheduleWithSettings() {
        val settings = settingsRepository.getSettings()
        if (settings.autoMonitoringEnabled) {
            workScheduler.schedulePeriodicSync(settings.monitoringIntervalMinutes.coerceAtLeast(15L))
        } else {
            workScheduler.cancelPeriodicSync()
        }
    }

    suspend fun onDeviceBootCompleted() {
        syncPeriodicScheduleWithSettings()
    }

    suspend fun onPhoneUnlocked(): RefreshTriggerResult {
        val settings = settingsRepository.getSettings()
        if (!settings.refreshOnUnlock) return RefreshTriggerResult.SKIPPED_DISABLED

        val now = clockMillis()
        val cooldownMs = settings.unlockCooldownMinutes * 60_000L
        if (lastUnlockTriggerMillis > 0L && (now - lastUnlockTriggerMillis) in 0 until cooldownMs) {
            return RefreshTriggerResult.SKIPPED_COOLDOWN
        }

        val result = requestSingleFlightSync("unlock_trigger")
        if (result == RefreshTriggerResult.ENQUEUED) {
            lastUnlockTriggerMillis = now
        }
        return result
    }

    suspend fun onManualRefreshRequested(): RefreshTriggerResult {
        return requestSingleFlightSync("manual_refresh")
    }

    private suspend fun requestSingleFlightSync(triggerTag: String): RefreshTriggerResult {
        if (!connectivityChecker.isInternetAvailable()) {
            settingsRepository.updateSyncStatus(PortalSyncStatus.NO_INTERNET, clockMillis())
            return RefreshTriggerResult.SKIPPED_NO_INTERNET
        }
        if (!syncInFlight.compareAndSet(false, true)) {
            return RefreshTriggerResult.SKIPPED_DUPLICATE_IN_FLIGHT
        }
        return try {
            settingsRepository.updateSyncStatus(PortalSyncStatus.SYNCING, clockMillis())
            workScheduler.enqueueImmediateSync(triggerTag)
            RefreshTriggerResult.ENQUEUED
        } finally {
            syncInFlight.set(false)
        }
    }
}
