package com.bijlialert.bihar.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bijlialert.bihar.AppContainer
import com.bijlialert.bihar.data.models.AppSettings
import com.bijlialert.bihar.data.models.BalanceSnapshot
import com.bijlialert.bihar.data.models.BalanceStatus
import com.bijlialert.bihar.data.models.ConsumerAccount
import com.bijlialert.bihar.data.models.DailyDeductionRecord
import com.bijlialert.bihar.data.models.PortalSyncStatus
import com.bijlialert.bihar.data.models.RechargeTransaction
import com.bijlialert.bihar.data.models.SyncSource
import com.bijlialert.bihar.data.models.ThemeMode
import com.bijlialert.bihar.domain.balance.BalanceEvaluator
import com.bijlialert.bihar.portal.authentication.SessionState
import com.bijlialert.bihar.portal.extraction.ExtractionResult
import com.bijlialert.bihar.utils.ConsumerNumberValidator
import com.bijlialert.bihar.utils.HindiErrorMapper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainAppViewModel(private val container: AppContainer) : ViewModel() {

    val accounts: StateFlow<List<ConsumerAccount>> = container.repository.accountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeAccount: StateFlow<ConsumerAccount?> = container.repository.activeAccountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings> = container.repository.settings.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val latestSnapshot: StateFlow<BalanceSnapshot?> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(null) else container.repository.observeLatestSnapshot(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val snapshotHistory: StateFlow<List<BalanceSnapshot>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else container.repository.observeSnapshotHistory(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val rechargeHistory: StateFlow<List<RechargeTransaction>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else container.repository.observeRecharges(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deductionHistory: StateFlow<List<DailyDeductionRecord>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else container.repository.observeDeductions(acc.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isOnline = MutableStateFlow(container.networkMonitor.isInternetAvailable())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _statusBannerHindi = MutableStateFlow<String?>(null)
    val statusBannerHindi: StateFlow<String?> = _statusBannerHindi.asStateFlow()

    fun refreshConnectivity() {
        _isOnline.value = container.networkMonitor.isInternetAvailable()
    }

    fun refreshNow() {
        refreshConnectivity()
        viewModelScope.launch {
            container.monitoringCoordinator.onManualRefreshRequested()
        }
    }

    fun emergencySilence() {
        viewModelScope.launch {
            container.alertStateMachine.onEmergencySilence()
        }
    }

    fun unmuteVoice() {
        viewModelScope.launch {
            container.alertStateMachine.onManualUnmute()
        }
    }

    fun testHindiVoice() {
        val s = settings.value
        container.voiceEngine.speakTestVoice(s.selectedHindiVoiceName, s.voiceVolumePercent)
    }

    fun getAvailableHindiVoiceNames(): List<String> =
        container.voiceEngine.getAvailableHindiVoices().map { it.name }

    fun saveAccount(
        existingId: String?,
        consumerNumber: String,
        consumerName: String?,
        nickname: String,
        isVerified: Boolean
    ): Boolean {
        if (!ConsumerNumberValidator.isValid(consumerNumber)) {
            _statusBannerHindi.value = HindiErrorMapper.toHindiMessage(PortalSyncStatus.INVALID_CONSUMER_NUMBER)
            return false
        }
        val account = ConsumerAccount(
            id = existingId ?: java.util.UUID.randomUUID().toString(),
            consumerNumber = consumerNumber.trim(),
            consumerName = consumerName?.trim()?.ifBlank { null },
            provider = "SBPDCL",
            meterType = "Smart Prepaid",
            nickname = nickname.trim(),
            isVerifiedOnPortal = isVerified
        )
        container.repository.saveAccount(account)
        _statusBannerHindi.value = null
        return true
    }

    fun switchAccount(accountId: String) {
        container.repository.switchAccount(accountId)
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch {
            container.repository.deleteAccount(accountId)
        }
    }

    fun clearAllAccountData() {
        viewModelScope.launch {
            container.alertStateMachine.onEmergencySilence()
            container.sessionManager.clearSessionCookies()
            container.repository.clearAllAccountData()
        }
    }

    /**
     * Processes a verified result extracted from the official Smart Meter WebView page.
     */
    fun onPortalExtractionResult(result: ExtractionResult) {
        val account = activeAccount.value ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            when (result) {
                is ExtractionResult.VerifiedPortalData -> {
                    container.sessionManager.updateState(SessionState.AUTHENTICATED)
                    val status = BalanceEvaluator.evaluate(result.balanceAmount, isVerifiedLive = true)
                    val snapshot = BalanceSnapshot(
                        accountId = account.id,
                        balanceAmount = result.balanceAmount,
                        status = status,
                        todayConsumptionRupees = result.todayConsumptionRupees,
                        todayConsumptionUnits = result.todayConsumptionUnits,
                        fetchedAtMillis = result.extractedAtMillis,
                        isVerifiedLive = true,
                        syncSource = SyncSource.OFFICIAL_PORTAL_WEBVIEW
                    )
                    container.repository.saveBalanceSnapshot(snapshot)
                    if (result.recharges.isNotEmpty()) {
                        container.repository.saveRechargesDeduplicated(account.id, result.recharges)
                    }
                    if (!result.consumerName.isNullOrBlank() && account.consumerName.isNullOrBlank()) {
                        container.repository.saveAccount(
                            account.copy(consumerName = result.consumerName, isVerifiedOnPortal = true)
                        )
                    } else if (!account.isVerifiedOnPortal) {
                        container.repository.saveAccount(account.copy(isVerifiedOnPortal = true))
                    }
                    container.repository.settings.updateSyncStatus(PortalSyncStatus.SUCCESS, now, now)
                    container.alertStateMachine.onBalanceSnapshot(snapshot)
                    _statusBannerHindi.value = HindiErrorMapper.toHindiMessage(PortalSyncStatus.SUCCESS)
                }

                ExtractionResult.LoginRequired -> {
                    container.sessionManager.updateState(SessionState.EXPIRED)
                    recordPortalFailure(PortalSyncStatus.LOGIN_EXPIRED, now)
                }

                ExtractionResult.CaptchaRequired -> {
                    container.sessionManager.updateState(SessionState.CAPTCHA_REQUIRED)
                    recordPortalFailure(PortalSyncStatus.CAPTCHA_REQUIRED, now)
                }

                ExtractionResult.OtpRequired -> {
                    container.sessionManager.updateState(SessionState.OTP_REQUIRED)
                    recordPortalFailure(PortalSyncStatus.OTP_REQUIRED, now)
                }

                ExtractionResult.PortalMaintenance -> {
                    recordPortalFailure(PortalSyncStatus.PORTAL_UNAVAILABLE, now)
                }

                is ExtractionResult.LayoutChanged -> {
                    recordPortalFailure(PortalSyncStatus.PORTAL_LAYOUT_CHANGED, now)
                }

                ExtractionResult.BalanceNotFound -> {
                    recordPortalFailure(PortalSyncStatus.BALANCE_NOT_FOUND, now)
                }

                is ExtractionResult.Unsupported -> {
                    recordPortalFailure(PortalSyncStatus.EXTRACTION_UNSUPPORTED, now)
                }
            }
        }
    }

    /**
     * Explicit manual fallback when automatic portal DOM extraction is blocked or unsupported.
     * Clearly tagged as USER_CONFIRMED_FROM_PORTAL — never fabricated automatically.
     */
    fun recordManualPortalBalance(confirmedAmount: Double) {
        val account = activeAccount.value ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            val status = BalanceEvaluator.evaluate(confirmedAmount, isVerifiedLive = true)
            val snapshot = BalanceSnapshot(
                accountId = account.id,
                balanceAmount = confirmedAmount,
                status = status,
                fetchedAtMillis = now,
                isVerifiedLive = true,
                syncSource = SyncSource.USER_CONFIRMED_FROM_PORTAL
            )
            container.repository.saveBalanceSnapshot(snapshot)
            container.repository.settings.updateSyncStatus(PortalSyncStatus.SUCCESS, now, now)
            container.alertStateMachine.onBalanceSnapshot(snapshot)
            _statusBannerHindi.value = HindiErrorMapper.toHindiMessage(PortalSyncStatus.SUCCESS)
        }
    }

    private suspend fun recordPortalFailure(status: PortalSyncStatus, now: Long) {
        val msg = HindiErrorMapper.toHindiMessage(status)
        container.repository.settings.updateSyncStatus(status, now)
        container.alertStateMachine.onSyncFailure(status, msg)
        _statusBannerHindi.value = msg
    }

    // Settings updates
    fun setAutoMonitoring(enabled: Boolean) = viewModelScope.launch {
        container.repository.settings.updateAutoMonitoring(enabled)
        container.monitoringCoordinator.syncPeriodicScheduleWithSettings()
    }

    fun setRefreshOnUnlock(enabled: Boolean) = viewModelScope.launch {
        container.repository.settings.updateRefreshOnUnlock(enabled)
    }

    fun setMonitoringInterval(minutes: Long) = viewModelScope.launch {
        container.repository.settings.updateMonitoringInterval(minutes)
        container.monitoringCoordinator.syncPeriodicScheduleWithSettings()
    }

    fun setVoiceAlertsEnabled(enabled: Boolean) = viewModelScope.launch {
        container.repository.settings.updateVoiceAlertsEnabled(enabled)
        if (!enabled) container.voiceEngine.stopImmediately()
    }

    fun setHindiVoice(name: String?) = viewModelScope.launch {
        container.repository.settings.updateSelectedHindiVoice(name)
    }

    fun setReminderFrequency(minutes: Long) = viewModelScope.launch {
        container.repository.settings.updateReminderFrequency(minutes)
    }

    fun setVoiceVolume(percent: Int) = viewModelScope.launch {
        container.repository.settings.updateVoiceVolume(percent)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        container.repository.settings.updateThemeMode(mode)
    }

    fun setLanguage(code: String) = viewModelScope.launch {
        container.repository.settings.updateLanguage(code)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainAppViewModel(container) as T
        }
    }
}
