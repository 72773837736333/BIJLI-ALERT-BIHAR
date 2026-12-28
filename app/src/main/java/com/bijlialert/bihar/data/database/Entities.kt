package com.bijlialert.bihar.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bijlialert.bihar.data.models.BalanceSnapshot
import com.bijlialert.bihar.data.models.BalanceStatus
import com.bijlialert.bihar.data.models.DailyDeductionRecord
import com.bijlialert.bihar.data.models.RechargeTransaction
import com.bijlialert.bihar.data.models.SyncSource

@Entity(
    tableName = "balance_snapshots",
    indices = [Index(value = ["accountId", "fetchedAtMillis"])]
)
data class BalanceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: String,
    val balanceAmount: Double?,
    val status: String,
    val todayConsumptionRupees: Double?,
    val todayConsumptionUnits: Double?,
    val fetchedAtMillis: Long,
    val isVerifiedLive: Boolean,
    val syncSource: String,
    val statusReasonHindi: String?
) {
    fun toDomain() = BalanceSnapshot(
        id = id,
        accountId = accountId,
        balanceAmount = balanceAmount,
        status = runCatching { BalanceStatus.valueOf(status) }.getOrDefault(BalanceStatus.UNKNOWN),
        todayConsumptionRupees = todayConsumptionRupees,
        todayConsumptionUnits = todayConsumptionUnits,
        fetchedAtMillis = fetchedAtMillis,
        isVerifiedLive = isVerifiedLive,
        syncSource = runCatching { SyncSource.valueOf(syncSource) }.getOrDefault(SyncSource.OFFICIAL_PORTAL_WEBVIEW),
        statusReasonHindi = statusReasonHindi
    )

    companion object {
        fun fromDomain(s: BalanceSnapshot) = BalanceSnapshotEntity(
            id = s.id,
            accountId = s.accountId,
            balanceAmount = s.balanceAmount,
            status = s.status.name,
            todayConsumptionRupees = s.todayConsumptionRupees,
            todayConsumptionUnits = s.todayConsumptionUnits,
            fetchedAtMillis = s.fetchedAtMillis,
            isVerifiedLive = s.isVerifiedLive,
            syncSource = s.syncSource.name,
            statusReasonHindi = s.statusReasonHindi
        )
    }
}

@Entity(
    tableName = "recharge_transactions",
    indices = [Index(value = ["accountId", "rechargeDateMillis"])]
)
data class RechargeTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: String,
    val rechargeDateMillis: Long,
    val rechargeAmount: Double,
    val previousBalance: Double?,
    val updatedBalance: Double?,
    val transactionStatus: String?,
    val referenceId: String?
) {
    fun toDomain() = RechargeTransaction(
        id = id,
        accountId = accountId,
        rechargeDateMillis = rechargeDateMillis,
        rechargeAmount = rechargeAmount,
        previousBalance = previousBalance,
        updatedBalance = updatedBalance,
        transactionStatus = transactionStatus,
        referenceId = referenceId
    )

    companion object {
        fun fromDomain(t: RechargeTransaction) = RechargeTransactionEntity(
            id = t.id,
            accountId = t.accountId,
            rechargeDateMillis = t.rechargeDateMillis,
            rechargeAmount = t.rechargeAmount,
            previousBalance = t.previousBalance,
            updatedBalance = t.updatedBalance,
            transactionStatus = t.transactionStatus,
            referenceId = t.referenceId
        )
    }
}

@Entity(
    tableName = "daily_deductions",
    indices = [Index(value = ["accountId", "dateMillis"])]
)
data class DailyDeductionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: String,
    val dateMillis: Long,
    val deductionAmount: Double?,
    val unitsConsumed: Double?,
    val closingBalance: Double?
) {
    fun toDomain() = DailyDeductionRecord(
        id = id,
        accountId = accountId,
        dateMillis = dateMillis,
        deductionAmount = deductionAmount,
        unitsConsumed = unitsConsumed,
        closingBalance = closingBalance
    )

    companion object {
        fun fromDomain(r: DailyDeductionRecord) = DailyDeductionEntity(
            id = r.id,
            accountId = r.accountId,
            dateMillis = r.dateMillis,
            deductionAmount = r.deductionAmount,
            unitsConsumed = r.unitsConsumed,
            closingBalance = r.closingBalance
        )
    }
}
