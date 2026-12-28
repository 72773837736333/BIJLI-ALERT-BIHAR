package com.bijlialert.bihar.data.models

import java.util.UUID

enum class BalanceStatus {
    POSITIVE,
    ZERO,
    NEGATIVE,
    UNKNOWN
}

enum class PortalSyncStatus {
    IDLE,
    SYNCING,
    SUCCESS,
    NO_INTERNET,
    PORTAL_UNAVAILABLE,
    LOGIN_EXPIRED,
    CAPTCHA_REQUIRED,
    OTP_REQUIRED,
    INVALID_CONSUMER_NUMBER,
    PORTAL_LAYOUT_CHANGED,
    BALANCE_NOT_FOUND,
    EXTRACTION_UNSUPPORTED,
    DUPLICATE_REFRESH,
    BACKGROUND_RESTRICTED,
    ERROR
}

enum class SyncSource {
    OFFICIAL_PORTAL_WEBVIEW,
    OFFICIAL_PORTAL_BACKGROUND,
    USER_CONFIRMED_FROM_PORTAL
}

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

data class ConsumerAccount(
    val id: String = UUID.randomUUID().toString(),
    val consumerNumber: String,
    val consumerName: String? = null,
    val provider: String = "SBPDCL",
    val meterType: String = "Smart Prepaid",
    val nickname: String = "",
    val isVerifiedOnPortal: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun maskedConsumerNumber(): String {
        val clean = consumerNumber.trim()
        if (clean.length <= 4) return clean
        return "X".repeat(clean.length - 4) + clean.takeLast(4)
    }
}

data class BalanceSnapshot(
    val id: Long = 0L,
    val accountId: String,
    val balanceAmount: Double?,
    val status: BalanceStatus,
    val todayConsumptionRupees: Double? = null,
    val todayConsumptionUnits: Double? = null,
    val fetchedAtMillis: Long,
    val isVerifiedLive: Boolean,
    val syncSource: SyncSource,
    val statusReasonHindi: String? = null
)

data class RechargeTransaction(
    val id: Long = 0L,
    val accountId: String,
    val rechargeDateMillis: Long,
    val rechargeAmount: Double,
    val previousBalance: Double? = null,
    val updatedBalance: Double? = null,
    val transactionStatus: String? = null,
    val referenceId: String? = null
)

data class DailyDeductionRecord(
    val id: Long = 0L,
    val accountId: String,
    val dateMillis: Long,
    val deductionAmount: Double? = null,
    val unitsConsumed: Double? = null,
    val closingBalance: Double? = null
)

data class AppSettings(
    val autoMonitoringEnabled: Boolean = true,
    val refreshOnUnlock: Boolean = true,
    val monitoringIntervalMinutes: Long = 30L,
    val unlockCooldownMinutes: Long = 5L,
    val voiceAlertsEnabled: Boolean = true,
    val selectedHindiVoiceName: String? = null,
    val reminderFrequencyMinutes: Long = 15L,
    val voiceVolumePercent: Int = 90,
    val isManuallyMuted: Boolean = false,
    val activeNegativeAlert: Boolean = false,
    val lastAnnouncementMillis: Long = 0L,
    val lastSyncStatus: PortalSyncStatus = PortalSyncStatus.IDLE,
    val lastSyncAttemptMillis: Long = 0L,
    val lastSuccessfulSyncMillis: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String = "hi"
)
