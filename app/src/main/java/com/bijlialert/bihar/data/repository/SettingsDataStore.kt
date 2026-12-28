package com.bijlialert.bihar.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bijlialert.bihar.data.models.AppSettings
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.data.models.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bijli_alert_settings"
)

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun updateAutoMonitoring(enabled: Boolean)
    suspend fun updateRefreshOnUnlock(enabled: Boolean)
    suspend fun updateMonitoringInterval(minutes: Long)
    suspend fun updateUnlockCooldown(minutes: Long)
    suspend fun updateVoiceAlertsEnabled(enabled: Boolean)
    suspend fun updateSelectedHindiVoice(voiceName: String?)
    suspend fun updateReminderFrequency(minutes: Long)
    suspend fun updateVoiceVolume(percent: Int)
    suspend fun setManualMute(muted: Boolean)
    suspend fun setActiveNegativeAlert(active: Boolean)
    suspend fun recordAnnouncementTime(timestampMillis: Long)
    suspend fun updateSyncStatus(status: PortalSyncStatus, attemptMillis: Long, successMillis: Long? = null)
    suspend fun updateThemeMode(mode: ThemeMode)
    suspend fun updateLanguage(languageCode: String)
    suspend fun clearAll()
}

class SettingsDataStore(context: Context) : SettingsRepository {
    private val dataStore = context.settingsDataStore

    private object Keys {
        val AUTO_MONITORING = booleanPreferencesKey("auto_monitoring")
        val REFRESH_ON_UNLOCK = booleanPreferencesKey("refresh_on_unlock")
        val MONITORING_INTERVAL_MIN = longPreferencesKey("monitoring_interval_min")
        val UNLOCK_COOLDOWN_MIN = longPreferencesKey("unlock_cooldown_min")
        val VOICE_ALERTS_ENABLED = booleanPreferencesKey("voice_alerts_enabled")
        val SELECTED_HINDI_VOICE = stringPreferencesKey("selected_hindi_voice")
        val REMINDER_FREQ_MIN = longPreferencesKey("reminder_freq_min")
        val VOICE_VOLUME = intPreferencesKey("voice_volume")
        val MANUAL_MUTE = booleanPreferencesKey("manual_mute")
        val ACTIVE_NEGATIVE_ALERT = booleanPreferencesKey("active_negative_alert")
        val LAST_ANNOUNCEMENT_MS = longPreferencesKey("last_announcement_ms")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val LAST_SYNC_ATTEMPT_MS = longPreferencesKey("last_sync_attempt_ms")
        val LAST_SUCCESS_SYNC_MS = longPreferencesKey("last_success_sync_ms")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    override val settingsFlow: Flow<AppSettings> = dataStore.data.map { p ->
        AppSettings(
            autoMonitoringEnabled = p[Keys.AUTO_MONITORING] ?: true,
            refreshOnUnlock = p[Keys.REFRESH_ON_UNLOCK] ?: true,
            monitoringIntervalMinutes = (p[Keys.MONITORING_INTERVAL_MIN] ?: 30L).coerceAtLeast(15L),
            unlockCooldownMinutes = (p[Keys.UNLOCK_COOLDOWN_MIN] ?: 5L).coerceAtLeast(1L),
            voiceAlertsEnabled = p[Keys.VOICE_ALERTS_ENABLED] ?: true,
            selectedHindiVoiceName = p[Keys.SELECTED_HINDI_VOICE],
            reminderFrequencyMinutes = (p[Keys.REMINDER_FREQ_MIN] ?: 15L).coerceAtLeast(5L),
            voiceVolumePercent = (p[Keys.VOICE_VOLUME] ?: 90).coerceIn(10, 100),
            isManuallyMuted = p[Keys.MANUAL_MUTE] ?: false,
            activeNegativeAlert = p[Keys.ACTIVE_NEGATIVE_ALERT] ?: false,
            lastAnnouncementMillis = p[Keys.LAST_ANNOUNCEMENT_MS] ?: 0L,
            lastSyncStatus = p[Keys.LAST_SYNC_STATUS]?.let {
                runCatching { PortalSyncStatus.valueOf(it) }.getOrDefault(PortalSyncStatus.IDLE)
            } ?: PortalSyncStatus.IDLE,
            lastSyncAttemptMillis = p[Keys.LAST_SYNC_ATTEMPT_MS] ?: 0L,
            lastSuccessfulSyncMillis = p[Keys.LAST_SUCCESS_SYNC_MS] ?: 0L,
            themeMode = p[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
            } ?: ThemeMode.SYSTEM,
            languageCode = p[Keys.LANGUAGE_CODE] ?: "hi"
        )
    }

    override suspend fun getSettings(): AppSettings = settingsFlow.first()

    override suspend fun updateAutoMonitoring(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_MONITORING] = enabled }
    }

    override suspend fun updateRefreshOnUnlock(enabled: Boolean) {
        dataStore.edit { it[Keys.REFRESH_ON_UNLOCK] = enabled }
    }

    override suspend fun updateMonitoringInterval(minutes: Long) {
        dataStore.edit { it[Keys.MONITORING_INTERVAL_MIN] = minutes.coerceAtLeast(15L) }
    }

    override suspend fun updateUnlockCooldown(minutes: Long) {
        dataStore.edit { it[Keys.UNLOCK_COOLDOWN_MIN] = minutes.coerceAtLeast(1L) }
    }

    override suspend fun updateVoiceAlertsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VOICE_ALERTS_ENABLED] = enabled }
    }

    override suspend fun updateSelectedHindiVoice(voiceName: String?) {
        dataStore.edit {
            if (voiceName == null) it.remove(Keys.SELECTED_HINDI_VOICE)
            else it[Keys.SELECTED_HINDI_VOICE] = voiceName
        }
    }

    override suspend fun updateReminderFrequency(minutes: Long) {
        dataStore.edit { it[Keys.REMINDER_FREQ_MIN] = minutes.coerceAtLeast(5L) }
    }

    override suspend fun updateVoiceVolume(percent: Int) {
        dataStore.edit { it[Keys.VOICE_VOLUME] = percent.coerceIn(10, 100) }
    }

    override suspend fun setManualMute(muted: Boolean) {
        dataStore.edit { it[Keys.MANUAL_MUTE] = muted }
    }

    override suspend fun setActiveNegativeAlert(active: Boolean) {
        dataStore.edit { it[Keys.ACTIVE_NEGATIVE_ALERT] = active }
    }

    override suspend fun recordAnnouncementTime(timestampMillis: Long) {
        dataStore.edit { it[Keys.LAST_ANNOUNCEMENT_MS] = timestampMillis }
    }

    override suspend fun updateSyncStatus(
        status: PortalSyncStatus,
        attemptMillis: Long,
        successMillis: Long?
    ) {
        dataStore.edit {
            it[Keys.LAST_SYNC_STATUS] = status.name
            it[Keys.LAST_SYNC_ATTEMPT_MS] = attemptMillis
            if (successMillis != null) {
                it[Keys.LAST_SUCCESS_SYNC_MS] = successMillis
            }
        }
    }

    override suspend fun updateThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun updateLanguage(languageCode: String) {
        dataStore.edit { it[Keys.LANGUAGE_CODE] = languageCode }
    }

    override suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}
