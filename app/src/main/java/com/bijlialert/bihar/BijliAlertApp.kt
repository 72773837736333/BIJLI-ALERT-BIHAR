package com.bijlialert.bihar

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import com.bijlialert.bihar.data.database.BijliDatabase
import com.bijlialert.bihar.data.repository.BijliRepository
import com.bijlialert.bihar.data.repository.SettingsDataStore
import com.bijlialert.bihar.domain.alerts.AlertStateMachine
import com.bijlialert.bihar.domain.monitoring.MonitoringCoordinator
import com.bijlialert.bihar.portal.authentication.PortalSessionManager
import com.bijlialert.bihar.security.EncryptedAccountStore
import com.bijlialert.bihar.services.AndroidWorkScheduler
import com.bijlialert.bihar.services.HindiVoiceEngine
import com.bijlialert.bihar.services.NotificationService
import com.bijlialert.bihar.services.UnlockReceiver
import com.bijlialert.bihar.utils.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: BijliDatabase = BijliDatabase.getInstance(application)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(application)
    val accountStore: EncryptedAccountStore = EncryptedAccountStore(application)
    val repository: BijliRepository = BijliRepository(
        accountStore = accountStore,
        snapshotDao = database.balanceSnapshotDao(),
        rechargeDao = database.rechargeTransactionDao(),
        deductionDao = database.dailyDeductionDao(),
        settings = settingsDataStore
    )
    val networkMonitor: NetworkMonitor = NetworkMonitor(application)
    val sessionManager: PortalSessionManager = PortalSessionManager()
    val notificationService: NotificationService = NotificationService(application)
    val voiceEngine: HindiVoiceEngine = HindiVoiceEngine(application)
    val alertStateMachine: AlertStateMachine = AlertStateMachine(
        settingsRepository = settingsDataStore,
        voiceController = voiceEngine,
        notifier = notificationService
    )
    val monitoringCoordinator: MonitoringCoordinator = MonitoringCoordinator(
        settingsRepository = settingsDataStore,
        connectivityChecker = networkMonitor,
        workScheduler = AndroidWorkScheduler(application)
    )
}

class BijliAlertApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val unlockReceiver = UnlockReceiver()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationService.createChannels()

        // Dynamically register ACTION_USER_PRESENT receiver as required by Android 8+
        registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT))

        appScope.launch {
            container.monitoringCoordinator.syncPeriodicScheduleWithSettings()
        }
    }

    fun triggerReminderIfStillNegative() {
        appScope.launch {
            val settings = container.settingsDataStore.getSettings()
            if (settings.activeNegativeAlert && !settings.isManuallyMuted && settings.voiceAlertsEnabled) {
                container.voiceEngine.speakNegativeAlert(
                    hindiVoiceName = settings.selectedHindiVoiceName,
                    volumePercent = settings.voiceVolumePercent
                )
                container.settingsDataStore.recordAnnouncementTime(System.currentTimeMillis())
                container.voiceEngine.scheduleReminder(settings.reminderFrequencyMinutes)
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        runCatching { unregisterReceiver(unlockReceiver) }
        container.voiceEngine.shutdown()
    }
}
