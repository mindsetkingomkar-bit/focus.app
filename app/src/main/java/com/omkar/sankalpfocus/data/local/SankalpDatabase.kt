package com.omkar.sankalpfocus.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WalletStateEntity::class,
        RankThresholdEntity::class,
        StudySessionEntity::class,
        CoinTransactionEntity::class,
        DailySummaryEntity::class,
        DailyHabitEntity::class,
        OathHistoryEntity::class,
        WhitelistedAppEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SankalpDatabase : RoomDatabase() {
    abstract fun sankalpDao(): SankalpDao

    companion object {
        @Volatile
        private var INSTANCE: SankalpDatabase? = null

        fun getInstance(context: Context): SankalpDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SankalpDatabase::class.java,
                    "sankalp_focus.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
