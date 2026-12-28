package com.bijlialert.bihar.domain.alerts

import com.bijlialert.bihar.data.models.BalanceSnapshot
import com.bijlialert.bihar.data.models.BalanceStatus
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.data.repository.SettingsRepository
import com.bijlialert.bihar.domain.balance.BalanceEvaluator

interface VoiceAlertController {
    fun speakNegativeAlert(hindiVoiceName: String?, volumePercent: Int)
    fun stopImmediately()
    fun scheduleReminder(delayMinutes: Long)
    fun cancelPendingReminders()
}

interface AlertNotifier {
    fun showNegativeBalanceNotification(balanceAmount: Double)
    fun showAlertClearedNotification(newBalanceAmount: Double)
    fun showPositiveBalanceUpdatedNotification(newBalanceAmount: Double)
    fun showUnknownBalanceNotification(reasonHindi: String)
    fun cancelNegativeNotification()
}

sealed class AlertDecision {
    data object SpokeNegativeAlert : AlertDecision()
    data object SuppressedByManualMute : AlertDecision()
    data object SuppressedByDuplicateCooldown : AlertDecision()
    data object SuppressedVoiceDisabled : AlertDecision()
    data object ClearedNegativeAlertAutomatically : AlertDecision()
    data object UpdatedPositiveOrZeroNoPriorAlert : AlertDecision()
    data object RetainedPriorAlertOnUnverifiedOrError : AlertDecision()
}

/**
 * Core safety-critical alert state machine implementing:
 * - Negative balance Hindi voice alert with deduplication & reminder scheduling.
 * - Automatic voice stop ONLY on a verified live positive/non-negative balance update.
 * - Never clears negative alert on internet disconnect, expired login, extraction error,
 *   stale cached balance, or unknown balance.
 * - Persistent manual mute via CHUP KAREIN + separate UNMUTE control.
 */
class AlertStateMachine(
    private val settingsRepository: SettingsRepository,
    private val voiceController: VoiceAlertController,
    private val notifier: AlertNotifier,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    /**
     * Handles a new balance snapshot.
     * Enforces Section 7: ONLY verified live non-negative snapshots clear active negative alerts.
     */
    suspend fun onBalanceSnapshot(snapshot: BalanceSnapshot): AlertDecision {
        val currentSettings = settingsRepository.getSettings()
        val evaluatedStatus = BalanceEvaluator.evaluate(snapshot.balanceAmount, snapshot.isVerifiedLive)

        // Guardrail: Unverified or UNKNOWN snapshots must NEVER stop an active negative alert.
        if (!snapshot.isVerifiedLive || evaluatedStatus == BalanceStatus.UNKNOWN) {
            if (currentSettings.activeNegativeAlert) {
                return AlertDecision.RetainedPriorAlertOnUnverifiedOrError
            }
            notifier.showUnknownBalanceNotification(
                snapshot.statusReasonHindi ?: "बिजली बैलेंस अभी अपडेट नहीं हो सका।"
            )
            return AlertDecision.RetainedPriorAlertOnUnverifiedOrError
        }

        // Case 1: Verified NEGATIVE balance
        if (evaluatedStatus == BalanceStatus.NEGATIVE) {
            val amount = snapshot.balanceAmount ?: 0.0
            settingsRepository.setActiveNegativeAlert(true)
            notifier.showNegativeBalanceNotification(amount)

            if (currentSettings.isManuallyMuted) {
                return AlertDecision.SuppressedByManualMute
            }
            if (!currentSettings.voiceAlertsEnabled) {
                return AlertDecision.SuppressedVoiceDisabled
            }

            val now = clockMillis()
            val minGapMs = currentSettings.reminderFrequencyMinutes * 60_000L
            val elapsedMs = now - currentSettings.lastAnnouncementMillis
            if (currentSettings.lastAnnouncementMillis > 0L && elapsedMs in 0 until minGapMs) {
                return AlertDecision.SuppressedByDuplicateCooldown
            }

            voiceController.speakNegativeAlert(
                hindiVoiceName = currentSettings.selectedHindiVoiceName,
                volumePercent = currentSettings.voiceVolumePercent
            )
            settingsRepository.recordAnnouncementTime(now)
            voiceController.scheduleReminder(currentSettings.reminderFrequencyMinutes)
            return AlertDecision.SpokeNegativeAlert
        }

        // Case 2: Verified POSITIVE or ZERO balance (negative cleared!)
        if (BalanceEvaluator.isNegativeCleared(evaluatedStatus, snapshot.isVerifiedLive)) {
            val amount = snapshot.balanceAmount ?: 0.0
            if (currentSettings.activeNegativeAlert) {
                // Automatic Voice Stop (Section 7)
                voiceController.stopImmediately()
                voiceController.cancelPendingReminders()
                settingsRepository.setActiveNegativeAlert(false)
                settingsRepository.setManualMute(false)
                notifier.cancelNegativeNotification()
                notifier.showAlertClearedNotification(amount)
                return AlertDecision.ClearedNegativeAlertAutomatically
            } else {
                notifier.showPositiveBalanceUpdatedNotification(amount)
                return AlertDecision.UpdatedPositiveOrZeroNoPriorAlert
            }
        }

        return AlertDecision.RetainedPriorAlertOnUnverifiedOrError
    }

    /**
     * Handles portal/network failures.
     * Explicitly preserves any active negative alert — never silences on error.
     */
    suspend fun onSyncFailure(status: PortalSyncStatus, reasonHindi: String): AlertDecision {
        val currentSettings = settingsRepository.getSettings()
        if (!currentSettings.activeNegativeAlert) {
            notifier.showUnknownBalanceNotification(reasonHindi)
        }
        return AlertDecision.RetainedPriorAlertOnUnverifiedOrError
    }

    /**
     * Emergency CHUP KAREIN action (Section 8).
     * Stops TTS & pending reminders immediately and persists manual mute without altering balance.
     */
    suspend fun onEmergencySilence() {
        voiceController.stopImmediately()
        voiceController.cancelPendingReminders()
        settingsRepository.setManualMute(true)
    }

    /**
     * Manual UNMUTE / VOICE ON control.
     * Re-enables voice alerts; if negative balance is still active, announces immediately.
     */
    suspend fun onManualUnmute() {
        settingsRepository.setManualMute(false)
        settingsRepository.updateVoiceAlertsEnabled(true)
        val updated = settingsRepository.getSettings()
        if (updated.activeNegativeAlert) {
            val now = clockMillis()
            voiceController.speakNegativeAlert(
                hindiVoiceName = updated.selectedHindiVoiceName,
                volumePercent = updated.voiceVolumePercent
            )
            settingsRepository.recordAnnouncementTime(now)
            voiceController.scheduleReminder(updated.reminderFrequencyMinutes)
        }
    }
}
