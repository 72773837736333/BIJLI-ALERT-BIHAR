package com.bijlialert.bihar

import com.bijlialert.bihar.data.models.AppSettings
import com.bijlialert.bihar.data.models.ConsumerAccount
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.data.models.ThemeMode
import com.bijlialert.bihar.data.repository.SettingsRepository
import com.bijlialert.bihar.domain.alerts.AlertNotifier
import com.bijlialert.bihar.domain.alerts.VoiceAlertController
import com.bijlialert.bihar.domain.monitoring.WorkScheduler
import com.bijlialert.bihar.security.AccountStore
import com.bijlialert.bihar.utils.ConnectivityChecker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settingsFlow: Flow<AppSettings> = state.asStateFlow()
    override suspend fun getSettings(): AppSettings = state.value
    override suspend fun updateAutoMonitoring(enabled: Boolean) { state.value = state.value.copy(autoMonitoringEnabled = enabled) }
    override suspend fun updateRefreshOnUnlock(enabled: Boolean) { state.value = state.value.copy(refreshOnUnlock = enabled) }
    override suspend fun updateMonitoringInterval(minutes: Long) { state.value = state.value.copy(monitoringIntervalMinutes = minutes.coerceAtLeast(15L)) }
    override suspend fun updateUnlockCooldown(minutes: Long) { state.value = state.value.copy(unlockCooldownMinutes = minutes.coerceAtLeast(1L)) }
    override suspend fun updateVoiceAlertsEnabled(enabled: Boolean) { state.value = state.value.copy(voiceAlertsEnabled = enabled) }
    override suspend fun updateSelectedHindiVoice(voiceName: String?) { state.value = state.value.copy(selectedHindiVoiceName = voiceName) }
    override suspend fun updateReminderFrequency(minutes: Long) { state.value = state.value.copy(reminderFrequencyMinutes = minutes.coerceAtLeast(5L)) }
    override suspend fun updateVoiceVolume(percent: Int) { state.value = state.value.copy(voiceVolumePercent = percent.coerceIn(10, 100)) }
    override suspend fun setManualMute(muted: Boolean) { state.value = state.value.copy(isManuallyMuted = muted) }
    override suspend fun setActiveNegativeAlert(active: Boolean) { state.value = state.value.copy(activeNegativeAlert = active) }
    override suspend fun recordAnnouncementTime(timestampMillis: Long) { state.value = state.value.copy(lastAnnouncementMillis = timestampMillis) }
    override suspend fun updateSyncStatus(status: PortalSyncStatus, attemptMillis: Long, successMillis: Long?) {
        state.value = state.value.copy(
            lastSyncStatus = status,
            lastSyncAttemptMillis = attemptMillis,
            lastSuccessfulSyncMillis = successMillis ?: state.value.lastSuccessfulSyncMillis
        )
    }
    override suspend fun updateThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
    override suspend fun updateLanguage(languageCode: String) { state.value = state.value.copy(languageCode = languageCode) }
    override suspend fun clearAll() { state.value = AppSettings() }
}

class FakeAccountStore : AccountStore {
    private val list = MutableStateFlow<List<ConsumerAccount>>(emptyList())
    private val active = MutableStateFlow<ConsumerAccount?>(null)
    override val accountsFlow: Flow<List<ConsumerAccount>> = list.asStateFlow()
    override val activeAccountFlow: Flow<ConsumerAccount?> = active.asStateFlow()
    override fun getAllAccounts(): List<ConsumerAccount> = list.value
    override fun getActiveAccount(): ConsumerAccount? = active.value
    override fun saveOrUpdateAccount(account: ConsumerAccount) {
        val updated = list.value.toMutableList()
        val idx = updated.indexOfFirst { it.id == account.id }
        if (idx >= 0) updated[idx] = account else updated.add(account)
        list.value = updated
        if (active.value == null || active.value?.id == account.id) active.value = account
    }
    override fun setActiveAccount(accountId: String) {
        active.value = list.value.firstOrNull { it.id == accountId }
    }
    override fun deleteAccount(accountId: String) {
        list.value = list.value.filterNot { it.id == accountId }
        if (active.value?.id == accountId) active.value = list.value.firstOrNull()
    }
    override fun clearAll() {
        list.value = emptyList()
        active.value = null
    }
}

class FakeVoiceController : VoiceAlertController {
    var speakCount = 0
    var stopCount = 0
    var scheduledReminderMinutes: Long? = null
    var cancelReminderCount = 0

    override fun speakNegativeAlert(hindiVoiceName: String?, volumePercent: Int) { speakCount++ }
    override fun stopImmediately() { stopCount++ }
    override fun scheduleReminder(delayMinutes: Long) { scheduledReminderMinutes = delayMinutes }
    override fun cancelPendingReminders() {
        cancelReminderCount++
        scheduledReminderMinutes = null
    }
}

class FakeAlertNotifier : AlertNotifier {
    var negativeNotifications = 0
    var clearedNotifications = 0
    var positiveNotifications = 0
    var unknownNotifications = 0
    var cancelledNegativeNotifications = 0

    override fun showNegativeBalanceNotification(balanceAmount: Double) { negativeNotifications++ }
    override fun showAlertClearedNotification(newBalanceAmount: Double) { clearedNotifications++ }
    override fun showPositiveBalanceUpdatedNotification(newBalanceAmount: Double) { positiveNotifications++ }
    override fun showUnknownBalanceNotification(reasonHindi: String) { unknownNotifications++ }
    override fun cancelNegativeNotification() { cancelledNegativeNotifications++ }
}

class FakeWorkScheduler : WorkScheduler {
    var scheduledIntervalMinutes: Long? = null
    var periodicCancelled = false
    val immediateTriggers = mutableListOf<String>()

    override fun schedulePeriodicSync(intervalMinutes: Long) {
        scheduledIntervalMinutes = intervalMinutes
        periodicCancelled = false
    }
    override fun cancelPeriodicSync() {
        periodicCancelled = true
        scheduledIntervalMinutes = null
    }
    override fun enqueueImmediateSync(triggerTag: String) {
        immediateTriggers.add(triggerTag)
    }
}

class FakeConnectivityChecker(var online: Boolean = true) : ConnectivityChecker {
    override fun isInternetAvailable(): Boolean = online
}
