package com.omkar.sankalpfocus.data.sync

import com.omkar.sankalpfocus.data.local.CoinTransactionEntity
import com.omkar.sankalpfocus.data.local.DailyHabitEntity
import com.omkar.sankalpfocus.data.local.DailySummaryEntity
import com.omkar.sankalpfocus.data.local.OathHistoryEntity
import com.omkar.sankalpfocus.data.local.RankThresholdEntity
import com.omkar.sankalpfocus.data.local.StudySessionEntity
import com.omkar.sankalpfocus.data.local.WalletStateEntity
import com.omkar.sankalpfocus.data.local.WhitelistedAppEntity
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long,
    val fileName: String = "habit_app",
    val walletState: WalletStateDto,
    val rankThresholds: List<RankThresholdDto>,
    val studySessions: List<StudySessionDto>,
    val coinTransactions: List<CoinTransactionDto>,
    val dailySummaries: List<DailySummaryDto>,
    val dailyHabits: List<DailyHabitDto>,
    val oathHistory: List<OathHistoryDto>,
    val whitelistedApps: List<WhitelistedAppDto>
)

@JsonClass(generateAdapter = true)
data class WalletStateDto(
    val semesterJarCoins: Int,
    val spendableCoins: Int,
    val currentRankOrdinal: Int,
    val boxADailyTarget: Int,
    val boxBEarnedToday: Int,
    val zeroStudyDaysStreak: Int,
    val streakShields: Int,
    val presidentialVetoes: Int,
    val doubleCoinBoosterLastUsedEpochDay: Long,
    val doubleCoinBoosterActiveUntilMs: Long,
    val activeTimerSecondsToday: Int,
    val todayDateKey: String
) {
    fun toEntity() = WalletStateEntity(
        id = 1,
        semesterJarCoins = semesterJarCoins,
        spendableCoins = spendableCoins,
        currentRankOrdinal = currentRankOrdinal,
        boxADailyTarget = boxADailyTarget,
        boxBEarnedToday = boxBEarnedToday,
        zeroStudyDaysStreak = zeroStudyDaysStreak,
        streakShields = streakShields,
        presidentialVetoes = presidentialVetoes,
        doubleCoinBoosterLastUsedEpochDay = doubleCoinBoosterLastUsedEpochDay,
        doubleCoinBoosterActiveUntilMs = doubleCoinBoosterActiveUntilMs,
        activeTimerSecondsToday = activeTimerSecondsToday,
        todayDateKey = todayDateKey
    )

    companion object {
        fun fromEntity(e: WalletStateEntity) = WalletStateDto(
            semesterJarCoins = e.semesterJarCoins,
            spendableCoins = e.spendableCoins,
            currentRankOrdinal = e.currentRankOrdinal,
            boxADailyTarget = e.boxADailyTarget,
            boxBEarnedToday = e.boxBEarnedToday,
            zeroStudyDaysStreak = e.zeroStudyDaysStreak,
            streakShields = e.streakShields,
            presidentialVetoes = e.presidentialVetoes,
            doubleCoinBoosterLastUsedEpochDay = e.doubleCoinBoosterLastUsedEpochDay,
            doubleCoinBoosterActiveUntilMs = e.doubleCoinBoosterActiveUntilMs,
            activeTimerSecondsToday = e.activeTimerSecondsToday,
            todayDateKey = e.todayDateKey
        )
    }
}

@JsonClass(generateAdapter = true)
data class RankThresholdDto(val rankOrdinal: Int, val thresholdCoins: Int) {
    fun toEntity() = RankThresholdEntity(rankOrdinal, thresholdCoins)
    companion object {
        fun fromEntity(e: RankThresholdEntity) = RankThresholdDto(e.rankOrdinal, e.thresholdCoins)
    }
}

@JsonClass(generateAdapter = true)
data class StudySessionDto(
    val id: Long,
    val dateKey: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationSeconds: Int,
    val coinsEarned: Int,
    val modeLabel: String
) {
    fun toEntity() = StudySessionEntity(id, dateKey, startTimeMs, endTimeMs, durationSeconds, coinsEarned, modeLabel)
    companion object {
        fun fromEntity(e: StudySessionEntity) = StudySessionDto(e.id, e.dateKey, e.startTimeMs, e.endTimeMs, e.durationSeconds, e.coinsEarned, e.modeLabel)
    }
}

@JsonClass(generateAdapter = true)
data class CoinTransactionDto(
    val id: Long,
    val timestampMs: Long,
    val dateKey: String,
    val deltaCoins: Int,
    val walletType: String,
    val reason: String,
    val category: String
) {
    fun toEntity() = CoinTransactionEntity(id, timestampMs, dateKey, deltaCoins, walletType, reason, category)
    companion object {
        fun fromEntity(e: CoinTransactionEntity) = CoinTransactionDto(e.id, e.timestampMs, e.dateKey, e.deltaCoins, e.walletType, e.reason, e.category)
    }
}

@JsonClass(generateAdapter = true)
data class DailySummaryDto(
    val dateKey: String,
    val studyMinutes: Int,
    val coinsEarned: Int,
    val instagramCoinsSpent: Int,
    val youtubeCoinsSpent: Int,
    val penaltyCoins: Int,
    val habitsCompleted: Int
) {
    fun toEntity() = DailySummaryEntity(dateKey, studyMinutes, coinsEarned, instagramCoinsSpent, youtubeCoinsSpent, penaltyCoins, habitsCompleted)
    companion object {
        fun fromEntity(e: DailySummaryEntity) = DailySummaryDto(e.dateKey, e.studyMinutes, e.coinsEarned, e.instagramCoinsSpent, e.youtubeCoinsSpent, e.penaltyCoins, e.habitsCompleted)
    }
}

@JsonClass(generateAdapter = true)
data class DailyHabitDto(
    val id: Long,
    val title: String,
    val bonusCoins: Int,
    val lastCompletedDateKey: String,
    val isBadHabit: Boolean
) {
    fun toEntity() = DailyHabitEntity(id, title, bonusCoins, lastCompletedDateKey, isBadHabit)
    companion object {
        fun fromEntity(e: DailyHabitEntity) = DailyHabitDto(e.id, e.title, e.bonusCoins, e.lastCompletedDateKey, e.isBadHabit)
    }
}

@JsonClass(generateAdapter = true)
data class OathHistoryDto(
    val id: Long,
    val rankOrdinal: Int,
    val rankTitle: String,
    val achievedAtMs: Long,
    val semesterCoinsAtPromotion: Int,
    val perkUnlocked: String
) {
    fun toEntity() = OathHistoryEntity(id, rankOrdinal, rankTitle, achievedAtMs, semesterCoinsAtPromotion, perkUnlocked)
    companion object {
        fun fromEntity(e: OathHistoryEntity) = OathHistoryDto(e.id, e.rankOrdinal, e.rankTitle, e.achievedAtMs, e.semesterCoinsAtPromotion, e.perkUnlocked)
    }
}

@JsonClass(generateAdapter = true)
data class WhitelistedAppDto(val packageName: String, val appName: String) {
    fun toEntity() = WhitelistedAppEntity(packageName, appName)
    companion object {
        fun fromEntity(e: WhitelistedAppEntity) = WhitelistedAppDto(e.packageName, e.appName)
    }
}
