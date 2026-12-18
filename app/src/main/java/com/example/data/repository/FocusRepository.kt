package com.example.data.repository

import com.example.data.local.CoinTransactionEntity
import com.example.data.local.DailyHabitEntity
import com.example.data.local.DailySummaryEntity
import com.example.data.local.OathHistoryEntity
import com.example.data.local.RankThresholdEntity
import com.example.data.local.SankalpDao
import com.example.data.local.SettingsDataStore
import com.example.data.local.StudySessionEntity
import com.example.data.local.UserPreferences
import com.example.data.local.WalletStateEntity
import com.example.data.local.WhitelistedAppEntity
import com.example.data.sync.AppsScriptSyncManager
import com.example.data.sync.SyncResult
import com.example.domain.DateUtils
import com.example.domain.PoliticalRank
import com.example.domain.RankThresholdGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PromotionEvent(
    val newRank: PoliticalRank,
    val semesterCoins: Int,
    val perkUnlocked: String,
    val timestampMs: Long
)

class FocusRepository(
    private val dao: SankalpDao,
    private val settingsDataStore: SettingsDataStore,
    private val syncManager: AppsScriptSyncManager
) {
    private val mutex = Mutex()

    private val _pendingPromotion = MutableStateFlow<PromotionEvent?>(null)
    val pendingPromotion: StateFlow<PromotionEvent?> = _pendingPromotion.asStateFlow()

    val walletStateFlow: Flow<WalletStateEntity?> = dao.observeWalletState()
    val rankThresholdsFlow: Flow<List<RankThresholdEntity>> = dao.observeRankThresholds()
    val sessionsFlow: Flow<List<StudySessionEntity>> = dao.observeAllSessions()
    val transactionsFlow: Flow<List<CoinTransactionEntity>> = dao.observeRecentTransactions()
    val dailySummariesFlow: Flow<List<DailySummaryEntity>> = dao.observeDailySummaries()
    val habitsFlow: Flow<List<DailyHabitEntity>> = dao.observeDailyHabits()
    val oathHistoryFlow: Flow<List<OathHistoryEntity>> = dao.observeOathHistory()
    val whitelistedAppsFlow: Flow<List<WhitelistedAppEntity>> = dao.observeWhitelistedApps()
    val preferencesFlow: Flow<UserPreferences> = settingsDataStore.preferencesFlow

    suspend fun ensureInitialized() = mutex.withLock {
        val today = DateUtils.todayDateKey()
        val existingWallet = dao.getWalletState()
        if (existingWallet == null) {
            dao.upsertWalletState(WalletStateEntity(todayDateKey = today))
        } else if (existingWallet.todayDateKey != today) {
            dao.upsertWalletState(
                existingWallet.copy(
                    boxBEarnedToday = 0,
                    activeTimerSecondsToday = 0,
                    todayDateKey = today
                )
            )
        }

        if (dao.getRankThresholds().isEmpty()) {
            val generated = RankThresholdGenerator.generateThresholds().map { (ord, coins) ->
                RankThresholdEntity(rankOrdinal = ord, thresholdCoins = coins)
            }
            dao.insertRankThresholds(generated)
        }

        if (dao.getAllDailyHabits().isEmpty()) {
            dao.insertHabits(
                listOf(
                    DailyHabitEntity(title = "Desk Prepared & Phone Away", bonusCoins = 1),
                    DailyHabitEntity(title = "Morning Active Recall Review", bonusCoins = 1),
                    DailyHabitEntity(title = "15m Outdoor Walk / Stretch", bonusCoins = 1)
                )
            )
        }
    }

    fun dismissPromotionModal() {
        _pendingPromotion.value = null
    }

    suspend fun incrementBoxATarget() = mutex.withLock {
        val current = getOrEnsureTodayWalletLocked()
        val next = (current.boxADailyTarget + 1).coerceAtMost(20)
        dao.upsertWalletState(current.copy(boxADailyTarget = next))
    }

    suspend fun decrementBoxATarget() = mutex.withLock {
        val current = getOrEnsureTodayWalletLocked()
        val next = (current.boxADailyTarget - 1).coerceAtLeast(1)
        dao.upsertWalletState(current.copy(boxADailyTarget = next))
    }

    /**
     * Records active timer seconds and awards:
     * - +1 coin (or +2 with PM 2x Coin Hour) for every 10-minute (600s) block
     * - +1 Bonus Coin upon completing Box A daily mission target
     * - +1 Zero-Pause Combo Coin for every 30-minute (1800s) uninterrupted block
     */
    suspend fun recordTenMinuteBlock(
        isZeroPauseComboReached: Boolean,
        modeLabel: String
    ): Int = mutex.withLock {
        val now = System.currentTimeMillis()
        val today = DateUtils.todayDateKey(now)
        var wallet = getOrEnsureTodayWalletLocked(today)

        val isDoubleActive = wallet.doubleCoinBoosterActiveUntilMs > now
        val baseCoins = if (isDoubleActive) 2 else 1

        var totalEarned = baseCoins
        val prevBoxB = wallet.boxBEarnedToday
        val newBoxB = prevBoxB + baseCoins

        // Box A completion bonus (+1 Bonus Coin when reaching Box A daily mission)
        val completedBoxABonus = if (prevBoxB < wallet.boxADailyTarget && newBoxB >= wallet.boxADailyTarget) 1 else 0
        totalEarned += completedBoxABonus

        // 30-min continuous zero-pause combo (+1 Coin)
        val comboBonus = if (isZeroPauseComboReached) 1 else 0
        totalEarned += comboBonus

        wallet = wallet.copy(
            semesterJarCoins = wallet.semesterJarCoins + totalEarned,
            spendableCoins = wallet.spendableCoins + totalEarned,
            boxBEarnedToday = newBoxB,
            zeroStudyDaysStreak = 0,
            activeTimerSecondsToday = wallet.activeTimerSecondsToday + 600
        )

        dao.upsertWalletState(wallet)

        dao.insertTransaction(
            CoinTransactionEntity(
                timestampMs = now,
                dateKey = today,
                deltaCoins = baseCoins,
                walletType = "BOTH",
                reason = if (isDoubleActive) "10m Focus Block (2x PM Booster)" else "10m Focus Block",
                category = "STUDY"
            )
        )
        if (completedBoxABonus > 0) {
            dao.insertTransaction(
                CoinTransactionEntity(
                    timestampMs = now + 1,
                    dateKey = today,
                    deltaCoins = 1,
                    walletType = "BOTH",
                    reason = "Daily Mission (Box A) Completed Bonus",
                    category = "BONUS"
                )
            )
        }
        if (comboBonus > 0) {
            dao.insertTransaction(
                CoinTransactionEntity(
                    timestampMs = now + 2,
                    dateKey = today,
                    deltaCoins = 1,
                    walletType = "BOTH",
                    reason = "30m Zero-Pause Combo Bonus",
                    category = "BONUS"
                )
            )
        }

        val summary = dao.getDailySummary(today) ?: DailySummaryEntity(dateKey = today)
        dao.upsertDailySummary(
            summary.copy(
                studyMinutes = summary.studyMinutes + 10,
                coinsEarned = summary.coinsEarned + totalEarned
            )
        )

        dao.insertStudySession(
            StudySessionEntity(
                dateKey = today,
                startTimeMs = now - 600_000L,
                endTimeMs = now,
                durationSeconds = 600,
                coinsEarned = totalEarned,
                modeLabel = modeLabel
            )
        )

        if (settingsDataStore.getSnapshot().noConfidenceWarningLevel != 0) {
            settingsDataStore.setNoConfidenceWarningLevel(0)
        }

        evaluatePromotionsLocked(wallet, now)
        totalEarned
    }

    suspend fun logPartialStudySeconds(seconds: Int, modeLabel: String) = mutex.withLock {
        if (seconds < 10) return@withLock
        val now = System.currentTimeMillis()
        val today = DateUtils.todayDateKey(now)
        val wallet = getOrEnsureTodayWalletLocked(today)
        dao.upsertWalletState(
            wallet.copy(activeTimerSecondsToday = wallet.activeTimerSecondsToday + seconds)
        )
        val addedMinutes = seconds / 60
        if (addedMinutes > 0) {
            val summary = dao.getDailySummary(today) ?: DailySummaryEntity(dateKey = today)
            dao.upsertDailySummary(summary.copy(studyMinutes = summary.studyMinutes + addedMinutes))
        }
        dao.insertStudySession(
            StudySessionEntity(
                dateKey = today,
                startTimeMs = now - (seconds * 1000L),
                endTimeMs = now,
                durationSeconds = seconds,
                coinsEarned = 0,
                modeLabel = "$modeLabel (Partial)"
            )
        )
    }

    suspend fun completeHabit(habit: DailyHabitEntity): Boolean = mutex.withLock {
        val now = System.currentTimeMillis()
        val today = DateUtils.todayDateKey(now)
        if (habit.lastCompletedDateKey == today) return@withLock false

        var wallet = getOrEnsureTodayWalletLocked(today)
        val homeMinisterBonus = if (wallet.currentRankOrdinal >= PoliticalRank.HOME_MINISTER.levelOrdinal) 1 else 0
        val earned = habit.bonusCoins + homeMinisterBonus

        dao.insertHabit(habit.copy(lastCompletedDateKey = today))
        wallet = wallet.copy(
            semesterJarCoins = wallet.semesterJarCoins + earned,
            spendableCoins = wallet.spendableCoins + earned
        )
        dao.upsertWalletState(wallet)

        dao.insertTransaction(
            CoinTransactionEntity(
                timestampMs = now,
                dateKey = today,
                deltaCoins = earned,
                walletType = "BOTH",
                reason = if (homeMinisterBonus > 0) "${habit.title} (+Home Minister Bonus)" else habit.title,
                category = "HABIT"
            )
        )

        val summary = dao.getDailySummary(today) ?: DailySummaryEntity(dateKey = today)
        dao.upsertDailySummary(
            summary.copy(
                coinsEarned = summary.coinsEarned + earned,
                habitsCompleted = summary.habitsCompleted + 1
            )
        )

        evaluatePromotionsLocked(wallet, now)
        true
    }

    suspend fun addHabit(title: String) = mutex.withLock {
        val trimmed = title.trim()
        if (trimmed.isNotEmpty()) {
            dao.insertHabit(DailyHabitEntity(title = trimmed, bonusCoins = 1))
        }
    }

    suspend fun deleteHabit(id: Long) = mutex.withLock {
        dao.deleteHabitById(id)
    }

    suspend fun activatePmDoubleCoinHour(): Boolean = mutex.withLock {
        val now = System.currentTimeMillis()
        val wallet = getOrEnsureTodayWalletLocked(DateUtils.todayDateKey(now))
        if (wallet.currentRankOrdinal < PoliticalRank.PM.levelOrdinal) return@withLock false
        val currentDay = DateUtils.epochDay(now)
        if (wallet.doubleCoinBoosterLastUsedEpochDay >= 0 &&
            (currentDay - wallet.doubleCoinBoosterLastUsedEpochDay) < 7L
        ) {
            return@withLock false
        }
        dao.upsertWalletState(
            wallet.copy(
                doubleCoinBoosterLastUsedEpochDay = currentDay,
                doubleCoinBoosterActiveUntilMs = now + 3_600_000L
            )
        )
        true
    }

    /**
     * Purchases a timed entertainment pass:
     * - Instagram (`com.instagram.android`): 1 Coin = 5 Minutes
     * - YouTube (`com.google.android.youtube`): 1 Coin = 10 Minutes
     */
    suspend fun purchaseEntertainmentPass(packageName: String): Long? = mutex.withLock {
        val now = System.currentTimeMillis()
        val today = DateUtils.todayDateKey(now)
        val wallet = getOrEnsureTodayWalletLocked(today)
        if (wallet.spendableCoins < 1) return@withLock null

        val durationMs = when (packageName) {
            INSTAGRAM_PACKAGE -> 5 * 60 * 1000L
            YOUTUBE_PACKAGE -> 10 * 60 * 1000L
            else -> return@withLock null
        }

        val appLabel = if (packageName == INSTAGRAM_PACKAGE) "Instagram (5m Pass)" else "YouTube (10m Pass)"
        val category = if (packageName == INSTAGRAM_PACKAGE) "INSTAGRAM" else "YOUTUBE"

        dao.upsertWalletState(wallet.copy(spendableCoins = wallet.spendableCoins - 1))
        dao.insertTransaction(
            CoinTransactionEntity(
                timestampMs = now,
                dateKey = today,
                deltaCoins = -1,
                walletType = "SPENDABLE",
                reason = "Unlocked $appLabel",
                category = category
            )
        )

        val summary = dao.getDailySummary(today) ?: DailySummaryEntity(dateKey = today)
        dao.upsertDailySummary(
            if (packageName == INSTAGRAM_PACKAGE) {
                summary.copy(instagramCoinsSpent = summary.instagramCoinsSpent + 1)
            } else {
                summary.copy(youtubeCoinsSpent = summary.youtubeCoinsSpent + 1)
            }
        )

        val expiryMs = now + durationMs
        settingsDataStore.setActiveUnlockPass(packageName, expiryMs)
        expiryMs
    }

    suspend fun applyPenalty(amount: Int, reason: String) = mutex.withLock {
        val now = System.currentTimeMillis()
        val today = DateUtils.todayDateKey(now)
        val wallet = getOrEnsureTodayWalletLocked(today)
        val updatedWallet = wallet.copy(spendableCoins = wallet.spendableCoins - amount)
        dao.upsertWalletState(updatedWallet)
        dao.insertTransaction(
            CoinTransactionEntity(
                timestampMs = now,
                dateKey = today,
                deltaCoins = -amount,
                walletType = "SPENDABLE",
                reason = reason,
                category = "PENALTY"
            )
        )
        val summary = dao.getDailySummary(today) ?: DailySummaryEntity(dateKey = today)
        dao.upsertDailySummary(summary.copy(penaltyCoins = summary.penaltyCoins + amount))

        if (updatedWallet.spendableCoins <= -10) {
            settingsDataStore.setNoConfidenceWarningLevel(1)
        }
    }

    suspend fun evaluateMidnightZeroStudyPenalty() = mutex.withLock {
        val now = System.currentTimeMillis()
        val today = DateUtils.todayDateKey(now)
        val yesterday = DateUtils.yesterdayDateKey(now)
        val prefs = settingsDataStore.getSnapshot()
        if (prefs.lastMidnightPenaltyDateKey == today) return@withLock

        val yesterdaySummary = dao.getDailySummary(yesterday)
        // Only penalize if user already has prior activity or wallet state existed yesterday
        val hasAnyHistory = dao.getAllDailySummaries().isNotEmpty()
        if (!hasAnyHistory) {
            settingsDataStore.setLastMidnightPenaltyDateKey(today)
            return@withLock
        }

        val earnedYesterday = yesterdaySummary?.coinsEarned ?: 0
        if (earnedYesterday == 0) {
            var wallet = getOrEnsureTodayWalletLocked(today)
            val newStreak = wallet.zeroStudyDaysStreak + 1
            wallet = wallet.copy(
                spendableCoins = wallet.spendableCoins - 3,
                zeroStudyDaysStreak = newStreak
            )

            dao.insertTransaction(
                CoinTransactionEntity(
                    timestampMs = now,
                    dateKey = today,
                    deltaCoins = -3,
                    walletType = "SPENDABLE",
                    reason = "Zero-Study Day Penalty (-3 Coins)",
                    category = "PENALTY"
                )
            )
            val todaySummary = dao.getDailySummary(today) ?: DailySummaryEntity(dateKey = today)
            dao.upsertDailySummary(todaySummary.copy(penaltyCoins = todaySummary.penaltyCoins + 3))

            // No-Confidence Motion check
            if (newStreak == 2 || wallet.spendableCoins <= -10) {
                settingsDataStore.setNoConfidenceWarningLevel(1)
            } else if (newStreak >= 3 && wallet.currentRankOrdinal > 0) {
                when {
                    wallet.presidentialVetoes > 0 -> {
                        wallet = wallet.copy(
                            presidentialVetoes = wallet.presidentialVetoes - 1,
                            zeroStudyDaysStreak = 0
                        )
                        settingsDataStore.setNoConfidenceWarningLevel(0)
                    }
                    wallet.streakShields > 0 -> {
                        wallet = wallet.copy(
                            streakShields = wallet.streakShields - 1,
                            zeroStudyDaysStreak = 0
                        )
                        settingsDataStore.setNoConfidenceWarningLevel(0)
                    }
                    else -> {
                        wallet = wallet.copy(
                            currentRankOrdinal = (wallet.currentRankOrdinal - 1).coerceAtLeast(0),
                            zeroStudyDaysStreak = 0
                        )
                        settingsDataStore.setNoConfidenceWarningLevel(2)
                    }
                }
            }
            dao.upsertWalletState(wallet)
        }
        settingsDataStore.setLastMidnightPenaltyDateKey(today)
    }

    suspend fun toggleWhitelistApp(packageName: String, appName: String, whitelisted: Boolean) = mutex.withLock {
        if (whitelisted) {
            dao.insertWhitelistedApp(WhitelistedAppEntity(packageName, appName))
        } else {
            dao.deleteWhitelistedApp(packageName)
        }
    }

    suspend fun isPackageWhitelisted(packageName: String): Boolean {
        return dao.getAllWhitelistedApps().any { it.packageName == packageName }
    }

    suspend fun getSpendableCoinsSnapshot(): Int {
        return dao.getWalletState()?.spendableCoins ?: 0
    }

    suspend fun backupToDrive(): SyncResult = syncManager.backupToDrive()

    suspend fun restoreFromDrive(): SyncResult = syncManager.restoreFromDrive()

    private suspend fun getOrEnsureTodayWalletLocked(
        today: String = DateUtils.todayDateKey()
    ): WalletStateEntity {
        val current = dao.getWalletState() ?: WalletStateEntity(todayDateKey = today)
        return if (current.todayDateKey != today) {
            val rolled = current.copy(
                boxBEarnedToday = 0,
                activeTimerSecondsToday = 0,
                todayDateKey = today
            )
            dao.upsertWalletState(rolled)
            rolled
        } else {
            current
        }
    }

    private suspend fun evaluatePromotionsLocked(wallet: WalletStateEntity, now: Long) {
        val thresholds = dao.getRankThresholds().sortedBy { it.rankOrdinal }
        var updated = wallet
        var latestPromotion: PromotionEvent? = null

        for (t in thresholds) {
            if (t.rankOrdinal > updated.currentRankOrdinal && updated.semesterJarCoins >= t.thresholdCoins) {
                val newRank = PoliticalRank.fromOrdinal(t.rankOrdinal)
                val addedShield = if (newRank == PoliticalRank.DEFENCE_MINISTER) 1 else 0
                val addedVeto = if (newRank == PoliticalRank.PRESIDENT) 1 else 0

                updated = updated.copy(
                    currentRankOrdinal = newRank.levelOrdinal,
                    streakShields = updated.streakShields + addedShield,
                    presidentialVetoes = updated.presidentialVetoes + addedVeto
                )
                val perkLabel = newRank.ministryPerkTitle ?: "Cabinet Promotion"
                dao.insertOathHistory(
                    OathHistoryEntity(
                        rankOrdinal = newRank.levelOrdinal,
                        rankTitle = newRank.title,
                        achievedAtMs = now,
                        semesterCoinsAtPromotion = updated.semesterJarCoins,
                        perkUnlocked = perkLabel
                    )
                )
                latestPromotion = PromotionEvent(
                    newRank = newRank,
                    semesterCoins = updated.semesterJarCoins,
                    perkUnlocked = perkLabel,
                    timestampMs = now
                )
            }
        }

        if (updated != wallet) {
            dao.upsertWalletState(updated)
        }
        if (latestPromotion != null) {
            _pendingPromotion.value = latestPromotion
        }
    }

    companion object {
        const val INSTAGRAM_PACKAGE = "com.instagram.android"
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    }
}
