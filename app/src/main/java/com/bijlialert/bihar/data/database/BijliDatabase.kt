package com.bijlialert.bihar.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BalanceSnapshotEntity::class,
        RechargeTransactionEntity::class,
        DailyDeductionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BijliDatabase : RoomDatabase() {
    abstract fun balanceSnapshotDao(): BalanceSnapshotDao
    abstract fun rechargeTransactionDao(): RechargeTransactionDao
    abstract fun dailyDeductionDao(): DailyDeductionDao

    companion object {
        @Volatile
        private var INSTANCE: BijliDatabase? = null

        fun getInstance(context: Context): BijliDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BijliDatabase::class.java,
                    "bijli_alert_bihar.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
