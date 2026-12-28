package com.bijlialert.bihar.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BalanceSnapshotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: BalanceSnapshotEntity): Long

    @Query("SELECT * FROM balance_snapshots WHERE accountId = :accountId ORDER BY fetchedAtMillis DESC LIMIT 1")
    fun observeLatest(accountId: String): Flow<BalanceSnapshotEntity?>

    @Query("SELECT * FROM balance_snapshots WHERE accountId = :accountId ORDER BY fetchedAtMillis DESC LIMIT 1")
    suspend fun getLatest(accountId: String): BalanceSnapshotEntity?

    @Query("SELECT * FROM balance_snapshots WHERE accountId = :accountId ORDER BY fetchedAtMillis DESC")
    fun observeHistory(accountId: String): Flow<List<BalanceSnapshotEntity>>

    @Query("SELECT * FROM balance_snapshots WHERE accountId = :accountId AND fetchedAtMillis BETWEEN :startMillis AND :endMillis ORDER BY fetchedAtMillis DESC")
    suspend fun getBetween(accountId: String, startMillis: Long, endMillis: Long): List<BalanceSnapshotEntity>

    @Query("DELETE FROM balance_snapshots WHERE accountId = :accountId")
    suspend fun deleteForAccount(accountId: String)

    @Query("DELETE FROM balance_snapshots")
    suspend fun deleteAll()
}

@Dao
interface RechargeTransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RechargeTransactionEntity>)

    @Query("SELECT * FROM recharge_transactions WHERE accountId = :accountId ORDER BY rechargeDateMillis DESC")
    fun observeAll(accountId: String): Flow<List<RechargeTransactionEntity>>

    @Query("SELECT * FROM recharge_transactions WHERE accountId = :accountId ORDER BY rechargeDateMillis DESC LIMIT 1")
    fun observeLatest(accountId: String): Flow<RechargeTransactionEntity?>

    @Query("SELECT * FROM recharge_transactions WHERE accountId = :accountId AND rechargeDateMillis BETWEEN :startMillis AND :endMillis ORDER BY rechargeDateMillis DESC")
    suspend fun getBetween(accountId: String, startMillis: Long, endMillis: Long): List<RechargeTransactionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM recharge_transactions WHERE accountId = :accountId AND rechargeDateMillis = :dateMillis AND rechargeAmount = :amount)")
    suspend fun exists(accountId: String, dateMillis: Long, amount: Double): Boolean

    @Query("DELETE FROM recharge_transactions WHERE accountId = :accountId")
    suspend fun deleteForAccount(accountId: String)

    @Query("DELETE FROM recharge_transactions")
    suspend fun deleteAll()
}

@Dao
interface DailyDeductionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DailyDeductionEntity>)

    @Query("SELECT * FROM daily_deductions WHERE accountId = :accountId ORDER BY dateMillis DESC")
    fun observeAll(accountId: String): Flow<List<DailyDeductionEntity>>

    @Query("DELETE FROM daily_deductions WHERE accountId = :accountId")
    suspend fun deleteForAccount(accountId: String)

    @Query("DELETE FROM daily_deductions")
    suspend fun deleteAll()
}
