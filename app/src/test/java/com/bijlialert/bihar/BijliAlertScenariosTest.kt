package com.bijlialert.bihar

import com.bijlialert.bihar.data.models.BalanceSnapshot
import com.bijlialert.bihar.data.models.BalanceStatus
import com.bijlialert.bihar.data.models.ConsumerAccount
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.data.models.RechargeTransaction
import com.bijlialert.bihar.data.models.SyncSource
import com.bijlialert.bihar.domain.alerts.AlertDecision
import com.bijlialert.bihar.domain.alerts.AlertStateMachine
import com.bijlialert.bihar.domain.balance.BalanceEvaluator
import com.bijlialert.bihar.domain.monitoring.MonitoringCoordinator
import com.bijlialert.bihar.domain.monitoring.RefreshTriggerResult
import com.bijlialert.bihar.portal.extraction.ExtractionResult
import com.bijlialert.bihar.portal.extraction.PortalDomExtractor
import com.bijlialert.bihar.utils.ConsumerNumberValidator
import com.bijlialert.bihar.utils.ReportExporter
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated unit tests covering all 18 required verification scenarios (Section 16).
 * Mock portal payloads are strictly isolated to automated tests and never shown to real users.
 */
class BijliAlertScenariosTest {

    // Scenario 1: New Consumer Number registration
    @Test
    fun scenario01_newConsumerNumberRegistration() {
        val store = FakeAccountStore()
        assertTrue(ConsumerNumberValidator.isValid("1029384756"))
        assertFalse(ConsumerNumberValidator.isValid("123"))

        val account = ConsumerAccount(consumerNumber = "1029384756", nickname = "Home Meter")
        store.saveOrUpdateAccount(account)

        assertEquals(1, store.getAllAccounts().size)
        assertEquals("XXXXXX4756", store.getActiveAccount()?.maskedConsumerNumber())
    }

    // Scenario 2: Consumer Number editing
    @Test
    fun scenario02_consumerNumberEditing() {
        val store = FakeAccountStore()
        val acc = ConsumerAccount(id = "acc-1", consumerNumber = "1029384756", nickname = "Old")
        store.saveOrUpdateAccount(acc)

        store.saveOrUpdateAccount(acc.copy(consumerNumber = "9988776655", nickname = "Updated"))
        assertEquals("9988776655", store.getActiveAccount()?.consumerNumber)
        assertEquals("Updated", store.getActiveAccount()?.nickname)
    }

    // Scenario 3: Successful portal login & verified extraction (mock test payload)
    @Test
    fun scenario03_successfulPortalLoginExtraction() {
        val mockPortalJson = """
            {
              "schemaVersion": "2026.12.v1",
              "url": "https://biharbijlismartmeter.edfeesl.com/portal/Dashboard.aspx",
              "hasPasswordInput": false,
              "hasCaptcha": false,
              "hasOtp": false,
              "isMaintenance": false,
              "visibleTextSample": "Consumer Name: Test Consumer\nCurrent Balance: ₹ 245.50\nToday's Consumption: ₹ 18.25",
              "tableRows": [
                ["Date", "Amount", "Status"],
                ["15/12/2026", "500.00", "Success"]
              ]
            }
        """.trimIndent()

        val result = PortalDomExtractor.parsePayloadJson(mockPortalJson, "acc-1", 1_700_000_000_000L)
        assertTrue(result is ExtractionResult.VerifiedPortalData)
        val data = result as ExtractionResult.VerifiedPortalData
        assertEquals(245.50, data.balanceAmount, 0.001)
        assertEquals(18.25, data.todayConsumptionRupees ?: 0.0, 0.001)
        assertEquals(1, data.recharges.size)
    }

    // Scenario 4: Negative balance detection
    @Test
    fun scenario04_negativeBalanceDetection() {
        assertEquals(BalanceStatus.NEGATIVE, BalanceEvaluator.evaluate(-42.75, isVerifiedLive = true))
        assertEquals(BalanceStatus.UNKNOWN, BalanceEvaluator.evaluate(-42.75, isVerifiedLive = false))
    }

    // Scenario 5: Positive balance detection
    @Test
    fun scenario05_positiveBalanceDetection() {
        assertEquals(BalanceStatus.POSITIVE, BalanceEvaluator.evaluate(150.0, isVerifiedLive = true))
    }

    // Scenario 6: Zero balance detection
    @Test
    fun scenario06_zeroBalanceDetection() {
        assertEquals(BalanceStatus.ZERO, BalanceEvaluator.evaluate(0.0, isVerifiedLive = true))
    }

    // Scenario 7: Automatic Hindi voice alert on negative balance
    @Test
    fun scenario07_automaticHindiVoiceAlert() = runTest {
        val settings = FakeSettingsRepository()
        val voice = FakeVoiceController()
        val notifier = FakeAlertNotifier()
        val machine = AlertStateMachine(settings, voice, notifier) { 1_000_000L }

        val decision = machine.onBalanceSnapshot(
            BalanceSnapshot(
                accountId = "acc-1",
                balanceAmount = -15.50,
                status = BalanceStatus.NEGATIVE,
                fetchedAtMillis = 1_000_000L,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
            )
        )

        assertEquals(AlertDecision.SpokeNegativeAlert, decision)
        assertEquals(1, voice.speakCount)
        assertEquals(15L, voice.scheduledReminderMinutes)
        assertEquals(1, notifier.negativeNotifications)
        assertTrue(settings.getSettings().activeNegativeAlert)
    }

    // Scenario 8: Automatic voice stop after verified positive recharge update
    @Test
    fun scenario08_automaticVoiceStopAfterVerifiedRecharge() = runTest {
        val settings = FakeSettingsRepository()
        val voice = FakeVoiceController()
        val notifier = FakeAlertNotifier()
        val machine = AlertStateMachine(settings, voice, notifier) { 1_000_000L }

        // First trigger negative alert
        machine.onBalanceSnapshot(
            BalanceSnapshot(
                accountId = "acc-1",
                balanceAmount = -25.0,
                status = BalanceStatus.NEGATIVE,
                fetchedAtMillis = 1_000_000L,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
            )
        )
        // Now verified recharge clears balance
        val clearDecision = machine.onBalanceSnapshot(
            BalanceSnapshot(
                accountId = "acc-1",
                balanceAmount = 475.0,
                status = BalanceStatus.POSITIVE,
                fetchedAtMillis = 2_000_000L,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
            )
        )

        assertEquals(AlertDecision.ClearedNegativeAlertAutomatically, clearDecision)
        assertEquals(1, voice.stopCount)
        assertEquals(1, voice.cancelReminderCount)
        assertEquals(1, notifier.clearedNotifications)
        assertFalse(settings.getSettings().activeNegativeAlert)
    }

    // Scenario 9 & 10: Manual CHUP KAREIN & Notification silence action
    @Test
    fun scenario09_and_10_manualChupKareinAndNotificationSilence() = runTest {
        val settings = FakeSettingsRepository()
        val voice = FakeVoiceController()
        val notifier = FakeAlertNotifier()
        val machine = AlertStateMachine(settings, voice, notifier) { 1_000_000L }

        machine.onBalanceSnapshot(
            BalanceSnapshot(
                accountId = "acc-1",
                balanceAmount = -10.0,
                status = BalanceStatus.NEGATIVE,
                fetchedAtMillis = 1_000_000L,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
            )
        )

        machine.onEmergencySilence()
        assertEquals(1, voice.stopCount)
        assertTrue(settings.getSettings().isManuallyMuted)
        // Must NOT falsely clear negative alert state!
        assertTrue(settings.getSettings().activeNegativeAlert)

        // Subsequent negative sync must respect manual mute
        val nextDecision = machine.onBalanceSnapshot(
            BalanceSnapshot(
                accountId = "acc-1",
                balanceAmount = -12.0,
                status = BalanceStatus.NEGATIVE,
                fetchedAtMillis = 5_000_000L,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
            )
        )
        assertEquals(AlertDecision.SuppressedByManualMute, nextDecision)
        assertEquals(1, voice.speakCount)
    }

    // Scenario 11: Manual unmute
    @Test
    fun scenario11_manualUnmuteReenablesVoice() = runTest {
        val settings = FakeSettingsRepository()
        val voice = FakeVoiceController()
        val notifier = FakeAlertNotifier()
        val machine = AlertStateMachine(settings, voice, notifier) { 1_000_000L }

        settings.setActiveNegativeAlert(true)
        settings.setManualMute(true)

        machine.onManualUnmute()
        assertFalse(settings.getSettings().isManuallyMuted)
        assertEquals(1, voice.speakCount)
    }

    // Scenario 12: Phone unlock refresh with cooldown
    @Test
    fun scenario12_phoneUnlockRefreshAndCooldown() = runTest {
        var now = 10_000_000L
        val settings = FakeSettingsRepository()
        val connectivity = FakeConnectivityChecker(online = true)
        val scheduler = FakeWorkScheduler()
        val coordinator = MonitoringCoordinator(settings, connectivity, scheduler) { now }

        assertEquals(RefreshTriggerResult.ENQUEUED, coordinator.onPhoneUnlocked())
        // Immediate second unlock within 5-minute cooldown must be skipped
        now += 60_000L
        assertEquals(RefreshTriggerResult.SKIPPED_COOLDOWN, coordinator.onPhoneUnlocked())
        // After cooldown elapses, unlock refresh runs again
        now += 5 * 60_000L
        assertEquals(RefreshTriggerResult.ENQUEUED, coordinator.onPhoneUnlocked())
    }

    // Scenario 13: Background monitoring schedule (min 15 min enforced)
    @Test
    fun scenario13_backgroundMonitoringSchedule() = runTest {
        val settings = FakeSettingsRepository()
        settings.updateMonitoringInterval(10L) // Should clamp to 15 min
        val scheduler = FakeWorkScheduler()
        val coordinator = MonitoringCoordinator(settings, FakeConnectivityChecker(), scheduler)

        coordinator.syncPeriodicScheduleWithSettings()
        assertEquals(15L, scheduler.scheduledIntervalMinutes)
    }

    // Scenario 14: Internet disconnection never clears active negative alert
    @Test
    fun scenario14_internetDisconnectionPreservesAlert() = runTest {
        val settings = FakeSettingsRepository()
        val voice = FakeVoiceController()
        val notifier = FakeAlertNotifier()
        val machine = AlertStateMachine(settings, voice, notifier)
        settings.setActiveNegativeAlert(true)

        val decision = machine.onSyncFailure(PortalSyncStatus.NO_INTERNET, "No internet")
        assertEquals(AlertDecision.RetainedPriorAlertOnUnverifiedOrError, decision)
        assertTrue(settings.getSettings().activeNegativeAlert)
        assertEquals(0, voice.stopCount)
    }

    // Scenario 15: Expired portal session detected & never stops active negative alert
    @Test
    fun scenario15_expiredPortalSessionDetected() = runTest {
        val loginPageJson = """
            {
              "hasPasswordInput": true,
              "hasCaptcha": false,
              "hasOtp": false,
              "isMaintenance": false,
              "visibleTextSample": "Welcome. Username / Registered Mobile number. Password."
            }
        """.trimIndent()
        val parsed = PortalDomExtractor.parsePayloadJson(loginPageJson, "acc-1")
        assertEquals(ExtractionResult.LoginRequired, parsed)

        val settings = FakeSettingsRepository()
        settings.setActiveNegativeAlert(true)
        val voice = FakeVoiceController()
        val machine = AlertStateMachine(settings, voice, FakeAlertNotifier())
        machine.onSyncFailure(PortalSyncStatus.LOGIN_EXPIRED, "Session expired")
        assertTrue(settings.getSettings().activeNegativeAlert)
        assertEquals(0, voice.stopCount)
    }

    // Scenario 16: Device restart restores periodic monitoring
    @Test
    fun scenario16_deviceRestartRestoresSchedule() = runTest {
        val settings = FakeSettingsRepository()
        settings.updateAutoMonitoring(true)
        settings.updateMonitoringInterval(30L)
        val scheduler = FakeWorkScheduler()
        val coordinator = MonitoringCoordinator(settings, FakeConnectivityChecker(), scheduler)

        coordinator.onDeviceBootCompleted()
        assertEquals(30L, scheduler.scheduledIntervalMinutes)
    }

    // Scenario 17: Duplicate alert prevention
    @Test
    fun scenario17_duplicateAlertPrevention() = runTest {
        var now = 1_000_000L
        val settings = FakeSettingsRepository()
        val voice = FakeVoiceController()
        val machine = AlertStateMachine(settings, voice, FakeAlertNotifier()) { now }

        val snap = BalanceSnapshot(
            accountId = "acc-1",
            balanceAmount = -50.0,
            status = BalanceStatus.NEGATIVE,
            fetchedAtMillis = now,
            isVerifiedLive = true,
            syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
        )
        assertEquals(AlertDecision.SpokeNegativeAlert, machine.onBalanceSnapshot(snap))
        // 2 minutes later (within 15-minute reminder window): suppressed
        now += 120_000L
        assertEquals(
            AlertDecision.SuppressedByDuplicateCooldown,
            machine.onBalanceSnapshot(snap.copy(fetchedAtMillis = now))
        )
        assertEquals(1, voice.speakCount)
    }

    // Scenario 18: Historical report CSV generation without fabricating missing fields
    @Test
    fun scenario18_historicalReportGeneration() {
        val acc = ConsumerAccount(consumerNumber = "1029384756", nickname = "Home")
        val recharges = listOf(
            RechargeTransaction(
                accountId = acc.id,
                rechargeDateMillis = 1_700_000_000_000L,
                rechargeAmount = 500.0,
                transactionStatus = "Success"
            )
        )
        val snapshots = listOf(
            BalanceSnapshot(
                accountId = acc.id,
                balanceAmount = 420.50,
                status = BalanceStatus.POSITIVE,
                fetchedAtMillis = 1_700_010_000_000L,
                isVerifiedLive = true,
                syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
            )
        )
        val csv = ReportExporter.buildCsvContent(acc, recharges, snapshots)
        assertTrue(csv.contains("XXXXXX4756"))
        assertTrue(csv.contains("RECHARGE"))
        assertTrue(csv.contains("500.00"))
        assertTrue(csv.contains("BALANCE_SNAPSHOT"))
        assertTrue(csv.contains("420.50"))
    }
}
