package com.bijlialert.bihar.data.repository

import com.bijlialert.bihar.data.database.BalanceSnapshotDao
import com.bijlialert.bihar.data.database.BalanceSnapshotEntity
import com.bijlialert.bihar.data.database.DailyDeductionDao
import com.bijlialert.bihar.data.database.DailyDeductionEntity
import com.bijlialert.bihar.data.database.RechargeTransactionDao
import com.bijlialert.bihar.data.database.RechargeTransactionEntity
import com.bijlialert.bihar.data.models.BalanceSnapshot
import com.bijlialert.bihar.data.models.ConsumerAccount
import com.bijlialert.bihar.data.models.DailyDeductionRecord
import com.bijlialert.bihar.data.models.RechargeTransaction
import com.bijlialert.bihar.security.AccountStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BijliRepository(
    private val accountStore: AccountStore,
    private val snapshotDao: BalanceSnapshotDao,
    private val rechargeDao: RechargeTransactionDao,
    private val deductionDao: DailyDeductionDao,
    val settings: SettingsRepository
) {
    val accountsFlow: Flow<List<ConsumerAccount>> = accountStore.accountsFlow
    val activeAccountFlow: Flow<ConsumerAccount?> = accountStore.activeAccountFlow

    fun getActiveAccount(): ConsumerAccount? = accountStore.getActiveAccount()
    fun getAllAccounts(): List<ConsumerAccount> = accountStore.getAllAccounts()

    fun saveAccount(account: ConsumerAccount) = accountStore.saveOrUpdateAccount(account)
    fun switchAccount(accountId: String) = accountStore.setActiveAccount(accountId)

    suspend fun deleteAccount(accountId: String) {
        accountStore.deleteAccount(accountId)
        snapshotDao.deleteForAccount(accountId)
        rechargeDao.deleteForAccount(accountId)
        deductionDao.deleteForAccount(accountId)
    }

    suspend fun clearAllAccountData() {
        accountStore.clearAll()
        snapshotDao.deleteAll()
        rechargeDao.deleteAll()
        deductionDao.deleteAll()
        settings.clearAll()
    }

    fun observeLatestSnapshot(accountId: String): Flow<BalanceSnapshot?> =
        snapshotDao.observeLatest(accountId).map { it?.toDomain() }

    fun observeSnapshotHistory(accountId: String): Flow<List<BalanceSnapshot>> =
        snapshotDao.observeHistory(accountId).map { list -> list.map { it.toDomain() } }

    suspend fun saveBalanceSnapshot(snapshot: BalanceSnapshot) {
        snapshotDao.insert(BalanceSnapshotEntity.fromDomain(snapshot))
    }

    fun observeRecharges(accountId: String): Flow<List<RechargeTransaction>> =
        rechargeDao.observeAll(accountId).map { list -> list.map { it.toDomain() } }

    fun observeLatestRecharge(accountId: String): Flow<RechargeTransaction?> =
        rechargeDao.observeLatest(accountId).map { it?.toDomain() }

    suspend fun saveRechargesDeduplicated(accountId: String, items: List<RechargeTransaction>) {
        val fresh = mutableListOf<RechargeTransactionEntity>()
        for (item in items) {
            if (!rechargeDao.exists(accountId, item.rechargeDateMillis, item.rechargeAmount)) {
                fresh.add(RechargeTransactionEntity.fromDomain(item.copy(accountId = accountId)))
            }
        }
        if (fresh.isNotEmpty()) {
            rechargeDao.insertAll(fresh)
        }
    }

    fun observeDeductions(accountId: String): Flow<List<DailyDeductionRecord>> =
        deductionDao.observeAll(accountId).map { list -> list.map { it.toDomain() } }

    suspend fun saveDeductions(items: List<DailyDeductionRecord>) {
        if (items.isNotEmpty()) {
            deductionDao.insertAll(items.map { DailyDeductionEntity.fromDomain(it) })
        }
    }

    suspend fun getSnapshotsBetween(accountId: String, startMillis: Long, endMillis: Long): List<BalanceSnapshot> =
        snapshotDao.getBetween(accountId, startMillis, endMillis).map { it.toDomain() }

    suspend fun getRechargesBetween(accountId: String, startMillis: Long, endMillis: Long): List<RechargeTransaction> =
        rechargeDao.getBetween(accountId, startMillis, endMillis).map { it.toDomain() }
}
