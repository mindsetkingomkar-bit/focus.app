package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SankalpDao {

    // Wallet State
    @Query("SELECT * FROM wallet_state WHERE id = 1")
    fun observeWalletState(): Flow<WalletStateEntity?>

    @Query("SELECT * FROM wallet_state WHERE id = 1")
    suspend fun getWalletState(): WalletStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWalletState(state: WalletStateEntity)

    // Rank Thresholds (Hidden progression)
    @Query("SELECT * FROM rank_thresholds ORDER BY rankOrdinal ASC")
    fun observeRankThresholds(): Flow<List<RankThresholdEntity>>

    @Query("SELECT * FROM rank_thresholds ORDER BY rankOrdinal ASC")
    suspend fun getRankThresholds(): List<RankThresholdEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRankThresholds(thresholds: List<RankThresholdEntity>)

    // Study Sessions
    @Query("SELECT * FROM study_sessions ORDER BY startTimeMs DESC")
    fun observeAllSessions(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions ORDER BY startTimeMs DESC")
    suspend fun getAllSessions(): List<StudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySession(session: StudySessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySessions(sessions: List<StudySessionEntity>)

    // Coin Transactions
    @Query("SELECT * FROM coin_transactions ORDER BY timestampMs DESC LIMIT 200")
    fun observeRecentTransactions(): Flow<List<CoinTransactionEntity>>

    @Query("SELECT * FROM coin_transactions ORDER BY timestampMs DESC")
    suspend fun getAllTransactions(): List<CoinTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: CoinTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<CoinTransactionEntity>)

    // Daily Summaries
    @Query("SELECT * FROM daily_summaries ORDER BY dateKey DESC")
    fun observeDailySummaries(): Flow<List<DailySummaryEntity>>

    @Query("SELECT * FROM daily_summaries ORDER BY dateKey DESC")
    suspend fun getAllDailySummaries(): List<DailySummaryEntity>

    @Query("SELECT * FROM daily_summaries WHERE dateKey = :dateKey")
    suspend fun getDailySummary(dateKey: String): DailySummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySummary(summary: DailySummaryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailySummaries(summaries: List<DailySummaryEntity>)

    // Daily Habits
    @Query("SELECT * FROM daily_habits ORDER BY id ASC")
    fun observeDailyHabits(): Flow<List<DailyHabitEntity>>

    @Query("SELECT * FROM daily_habits ORDER BY id ASC")
    suspend fun getAllDailyHabits(): List<DailyHabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: DailyHabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<DailyHabitEntity>)

    @Query("DELETE FROM daily_habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    // Oath History
    @Query("SELECT * FROM oath_history ORDER BY achievedAtMs DESC")
    fun observeOathHistory(): Flow<List<OathHistoryEntity>>

    @Query("SELECT * FROM oath_history ORDER BY achievedAtMs DESC")
    suspend fun getAllOathHistory(): List<OathHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOathHistory(oath: OathHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOathHistories(oaths: List<OathHistoryEntity>)

    // Whitelisted Apps
    @Query("SELECT * FROM whitelisted_apps ORDER BY appName ASC")
    fun observeWhitelistedApps(): Flow<List<WhitelistedAppEntity>>

    @Query("SELECT * FROM whitelisted_apps ORDER BY appName ASC")
    suspend fun getAllWhitelistedApps(): List<WhitelistedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWhitelistedApp(app: WhitelistedAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWhitelistedApps(apps: List<WhitelistedAppEntity>)

    @Query("DELETE FROM whitelisted_apps WHERE packageName = :packageName")
    suspend fun deleteWhitelistedApp(packageName: String)

    // Full Restore Helper
    @Query("DELETE FROM rank_thresholds")
    suspend fun clearRankThresholds()

    @Query("DELETE FROM study_sessions")
    suspend fun clearStudySessions()

    @Query("DELETE FROM coin_transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM daily_summaries")
    suspend fun clearDailySummaries()

    @Query("DELETE FROM daily_habits")
    suspend fun clearHabits()

    @Query("DELETE FROM oath_history")
    suspend fun clearOathHistory()

    @Query("DELETE FROM whitelisted_apps")
    suspend fun clearWhitelistedApps()

    @Transaction
    suspend fun restoreFullSnapshot(
        walletState: WalletStateEntity,
        thresholds: List<RankThresholdEntity>,
        sessions: List<StudySessionEntity>,
        transactions: List<CoinTransactionEntity>,
        summaries: List<DailySummaryEntity>,
        habits: List<DailyHabitEntity>,
        oaths: List<OathHistoryEntity>,
        whitelistedApps: List<WhitelistedAppEntity>
    ) {
        upsertWalletState(walletState)
        if (thresholds.isNotEmpty()) {
            clearRankThresholds()
            insertRankThresholds(thresholds)
        }
        clearStudySessions()
        if (sessions.isNotEmpty()) insertStudySessions(sessions)
        clearTransactions()
        if (transactions.isNotEmpty()) insertTransactions(transactions)
        clearDailySummaries()
        if (summaries.isNotEmpty()) insertDailySummaries(summaries)
        clearHabits()
        if (habits.isNotEmpty()) insertHabits(habits)
        clearOathHistory()
        if (oaths.isNotEmpty()) insertOathHistories(oaths)
        clearWhitelistedApps()
        if (whitelistedApps.isNotEmpty()) insertWhitelistedApps(whitelistedApps)
    }
}
