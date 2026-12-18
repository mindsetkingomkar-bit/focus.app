package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallet_state")
data class WalletStateEntity(
    @PrimaryKey val id: Int = 1,
    val semesterJarCoins: Int = 0,
    val spendableCoins: Int = 0,
    val currentRankOrdinal: Int = 0,
    val boxADailyTarget: Int = 5,
    val boxBEarnedToday: Int = 0,
    val zeroStudyDaysStreak: Int = 0,
    val streakShields: Int = 0,
    val presidentialVetoes: Int = 0,
    val doubleCoinBoosterLastUsedEpochDay: Long = -1L,
    val doubleCoinBoosterActiveUntilMs: Long = 0L,
    val activeTimerSecondsToday: Int = 0,
    val todayDateKey: String = ""
)

@Entity(tableName = "rank_thresholds")
data class RankThresholdEntity(
    @PrimaryKey val rankOrdinal: Int,
    val thresholdCoins: Int
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationSeconds: Int,
    val coinsEarned: Int,
    val modeLabel: String
)

@Entity(tableName = "coin_transactions")
data class CoinTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val dateKey: String,
    val deltaCoins: Int,
    val walletType: String, // "BOTH", "SPENDABLE", "SEMESTER_ONLY"
    val reason: String,
    val category: String // "STUDY", "BONUS", "HABIT", "INSTAGRAM", "YOUTUBE", "PENALTY"
)

@Entity(tableName = "daily_summaries")
data class DailySummaryEntity(
    @PrimaryKey val dateKey: String,
    val studyMinutes: Int = 0,
    val coinsEarned: Int = 0,
    val instagramCoinsSpent: Int = 0,
    val youtubeCoinsSpent: Int = 0,
    val penaltyCoins: Int = 0,
    val habitsCompleted: Int = 0
)

@Entity(tableName = "daily_habits")
data class DailyHabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val bonusCoins: Int = 1,
    val lastCompletedDateKey: String = "",
    val isBadHabit: Boolean = false
)

@Entity(tableName = "oath_history")
data class OathHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rankOrdinal: Int,
    val rankTitle: String,
    val achievedAtMs: Long,
    val semesterCoinsAtPromotion: Int,
    val perkUnlocked: String
)

@Entity(tableName = "whitelisted_apps")
data class WhitelistedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String
)
