package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SankalpApplication
import com.example.data.local.CoinTransactionEntity
import com.example.data.local.DailyHabitEntity
import com.example.data.local.DailySummaryEntity
import com.example.data.local.OathHistoryEntity
import com.example.data.local.UserPreferences
import com.example.data.local.WalletStateEntity
import com.example.data.local.WhitelistedAppEntity
import com.example.data.repository.FocusRepository
import com.example.data.repository.PromotionEvent
import com.example.data.sync.SyncResult
import com.example.domain.DateUtils
import com.example.domain.PoliticalRank
import com.example.service.InstalledAppItem
import com.example.service.LiveTimerState
import com.example.service.PermissionHelper
import com.example.service.PermissionStatus
import com.example.service.StudyTimerService
import com.example.service.TimerStateHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HeatmapTier { NONE, SURVIVAL, POWER }

data class HeatmapDay(
    val dateKey: String,
    val dayNumberLabel: String,
    val coinsEarned: Int,
    val studyMinutes: Int,
    val tier: HeatmapTier
)

data class SankalpUiState(
    val wallet: WalletStateEntity = WalletStateEntity(),
    val currentRank: PoliticalRank = PoliticalRank.CADET,
    val isVeryCloseToPromotion: Boolean = false,
    val todaySummary: DailySummaryEntity = DailySummaryEntity(dateKey = DateUtils.todayDateKey()),
    val heatmapDays: List<HeatmapDay> = emptyList(),
    val habits: List<DailyHabitEntity> = emptyList(),
    val oathHistory: List<OathHistoryEntity> = emptyList(),
    val recentTransactions: List<CoinTransactionEntity> = emptyList(),
    val whitelistedApps: List<WhitelistedAppEntity> = emptyList(),
    val installedApps: List<InstalledAppItem> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val timerState: LiveTimerState = LiveTimerState(),
    val permissionStatus: PermissionStatus = PermissionStatus(false, false, false, false, false),
    val pendingPromotion: PromotionEvent? = null,
    val totalInstagramCoins: Int = 0,
    val totalYoutubeCoins: Int = 0,
    val totalStudyMinutesAllTime: Int = 0,
    val isSyncing: Boolean = false,
    val transientMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: SankalpApplication = application as SankalpApplication
    private val repo: FocusRepository = app.repository
    private val settings = app.settingsDataStore

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    private val _permissionStatus = MutableStateFlow(PermissionHelper.getStatus(application))
    private val _isSyncing = MutableStateFlow(false)
    private val _transientMessage = MutableStateFlow<String?>(null)
    val showHonestyManualDialog = MutableStateFlow(false)

    val uiState: StateFlow<SankalpUiState> = combine(
        combine(
            repo.walletStateFlow,
            repo.rankThresholdsFlow,
            repo.dailySummariesFlow,
            repo.habitsFlow,
            repo.oathHistoryFlow
        ) { wallet, thresholds, summaries, habits, oaths ->
            CoreSnapshot(wallet ?: WalletStateEntity(), thresholds, summaries, habits, oaths)
        },
        combine(
            repo.transactionsFlow,
            repo.whitelistedAppsFlow,
            repo.preferencesFlow,
            TimerStateHolder.state,
            repo.pendingPromotion
        ) { txns, whitelist, prefs, timer, promo ->
            LiveSnapshot(txns, whitelist, prefs, timer, promo)
        },
        combine(
            _installedApps,
            _permissionStatus,
            _isSyncing,
            _transientMessage
        ) { apps, perms, syncing, msg ->
            EnvSnapshot(apps, perms, syncing, msg)
        }
    ) { core, live, env ->
        val wallet = core.wallet
        val rank = PoliticalRank.fromOrdinal(wallet.currentRankOrdinal)
        val nextThreshold = core.thresholds
            .firstOrNull { it.rankOrdinal == rank.levelOrdinal + 1 }
            ?.thresholdCoins
        // Blind progression: ONLY flag "very close" when within 1 to 3 coins; never expose threshold
        val veryClose = nextThreshold != null && (nextThreshold - wallet.semesterJarCoins) in 1..3

        val todayKey = DateUtils.todayDateKey()
        val summaryMap = core.summaries.associateBy { it.dateKey }
        val todaySummary = summaryMap[todayKey] ?: DailySummaryEntity(dateKey = todayKey)

        val heatmap = DateUtils.lastNDaysKeys(35).map { key ->
            val daySummary = summaryMap[key]
            val coins = daySummary?.coinsEarned ?: 0
            val mins = daySummary?.studyMinutes ?: 0
            val tier = when {
                coins >= 5 || mins >= 50 -> HeatmapTier.POWER
                coins >= 1 || mins >= 10 -> HeatmapTier.SURVIVAL
                else -> HeatmapTier.NONE
            }
            HeatmapDay(
                dateKey = key,
                dayNumberLabel = key.takeLast(2).trimStart('0').ifEmpty { "0" },
                coinsEarned = coins,
                studyMinutes = mins,
                tier = tier
            )
        }

        val totalIg = core.summaries.sumOf { it.instagramCoinsSpent }
        val totalYt = core.summaries.sumOf { it.youtubeCoinsSpent }
        val totalStudyMins = core.summaries.sumOf { it.studyMinutes }

        SankalpUiState(
            wallet = wallet,
            currentRank = rank,
            isVeryCloseToPromotion = veryClose,
            todaySummary = todaySummary,
            heatmapDays = heatmap,
            habits = core.habits,
            oathHistory = core.oaths,
            recentTransactions = live.txns,
            whitelistedApps = live.whitelist,
            installedApps = env.apps,
            preferences = live.prefs,
            timerState = live.timer,
            permissionStatus = env.perms,
            pendingPromotion = live.promo,
            totalInstagramCoins = totalIg,
            totalYoutubeCoins = totalYt,
            totalStudyMinutesAllTime = totalStudyMins,
            isSyncing = env.syncing,
            transientMessage = env.msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SankalpUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.ensureInitialized()
            _installedApps.value = PermissionHelper.queryLaunchableApps(app)
        }
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionHelper.getStatus(app)
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = PermissionHelper.queryLaunchableApps(app)
        }
    }

    fun clearMessage() {
        _transientMessage.value = null
    }

    // Timer Actions
    fun setTimerMode(isStopwatch: Boolean, customMinutes: Int) {
        viewModelScope.launch {
            settings.setTimerMode(isStopwatch, customMinutes)
            if (!TimerStateHolder.state.value.isRunning) {
                TimerStateHolder.reset(isStopwatch, customMinutes)
            }
        }
    }

    fun startStudyTimer() {
        val prefs = uiState.value.preferences
        StudyTimerService.startService(app, prefs.isStopwatchMode, prefs.customTimerMinutes)
    }

    fun pauseStudyTimer() {
        StudyTimerService.sendAction(app, StudyTimerService.ACTION_PAUSE)
    }

    fun resumeStudyTimer() {
        StudyTimerService.sendAction(app, StudyTimerService.ACTION_RESUME)
    }

    fun stopStudyTimer() {
        StudyTimerService.sendAction(app, StudyTimerService.ACTION_STOP)
    }

    // Two-Box Target
    fun incrementBoxATarget() {
        viewModelScope.launch { repo.incrementBoxATarget() }
    }

    fun decrementBoxATarget() {
        viewModelScope.launch { repo.decrementBoxATarget() }
    }

    // Habits
    fun completeHabit(habit: DailyHabitEntity) {
        viewModelScope.launch {
            val ok = repo.completeHabit(habit)
            if (ok) {
                _transientMessage.value = "Habit verified! Coin added to Semester Jar & Wallet."
            }
        }
    }

    fun addHabit(title: String) {
        viewModelScope.launch { repo.addHabit(title) }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { repo.deleteHabit(id) }
    }

    // PM Booster
    fun activatePmDoubleCoinHour() {
        viewModelScope.launch {
            val activated = repo.activatePmDoubleCoinHour()
            _transientMessage.value = if (activated) {
                "PM 2x Coin Hour activated for 60 minutes!"
            } else {
                "Weekly 2x Coin Hour is on cooldown or requires PM rank."
            }
        }
    }

    // Entertainment Unlock + Launch
    fun unlockAndLaunchApp(packageName: String) {
        viewModelScope.launch {
            val timerRunning = TimerStateHolder.state.value.isRunning
            val isWhitelisted = repo.isPackageWhitelisted(packageName)
            if (timerRunning && isWhitelisted) {
                launchPackage(packageName)
                return@launch
            }
            val prefs = uiState.value.preferences
            val now = System.currentTimeMillis()
            if (prefs.activeUnlockPackage == packageName && prefs.activeUnlockExpiryMs > now) {
                launchPackage(packageName)
                return@launch
            }
            val expiry = repo.purchaseEntertainmentPass(packageName)
            if (expiry != null) {
                launchPackage(packageName)
            } else {
                _transientMessage.value = "0 Spendable Coins! Study 10 minutes to earn 1 Coin."
            }
        }
    }

    private fun launchPackage(packageName: String) {
        val intent = app.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(intent)
        } else {
            _transientMessage.value = "App not installed on this device."
        }
    }

    // Modals & Alerts
    fun dismissPromotionModal() {
        repo.dismissPromotionModal()
    }

    fun submitHonestyCheck(hadBadHabit: Boolean) {
        viewModelScope.launch {
            val today = DateUtils.todayDateKey()
            if (hadBadHabit) {
                repo.applyPenalty(2, "9:30 PM Honesty Check-in Penalty")
                _transientMessage.value = "Honesty recorded (-2 Spendable Coins). Tomorrow is a clean slate."
            } else {
                _transientMessage.value = "Oath kept! Zero bad habits logged tonight."
            }
            settings.setHonestyCheckState(today, pending = false)
            showHonestyManualDialog.value = false
        }
    }

    fun openManualHonestyCheck() {
        showHonestyManualDialog.value = true
    }

    fun dismissManualHonestyCheck() {
        showHonestyManualDialog.value = false
    }

    fun dismissNoConfidenceWarning() {
        viewModelScope.launch {
            settings.setNoConfidenceWarningLevel(0)
        }
    }

    // Settings, Whitelist & Sync
    fun toggleWhitelistApp(item: InstalledAppItem, enabled: Boolean) {
        viewModelScope.launch {
            repo.toggleWhitelistApp(item.packageName, item.appName, enabled)
        }
    }

    fun saveAppsScriptUrl(url: String) {
        viewModelScope.launch {
            settings.setAppsScriptUrl(url)
            _transientMessage.value = "Apps Script Webhook URL saved."
        }
    }

    fun setSupremeLeaderNeonEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settings.setSupremeLeaderNeonEnabled(enabled)
        }
    }

    fun dismissOnboarding() {
        viewModelScope.launch {
            settings.setOnboardingDismissed(true)
        }
    }

    fun backupNow() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            when (val res = repo.backupToDrive()) {
                is SyncResult.Success -> _transientMessage.value = res.message
                is SyncResult.Error -> _transientMessage.value = res.message
            }
            _isSyncing.value = false
        }
    }

    fun restoreFromDrive() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            when (val res = repo.restoreFromDrive()) {
                is SyncResult.Success -> _transientMessage.value = res.message
                is SyncResult.Error -> _transientMessage.value = res.message
            }
            _isSyncing.value = false
        }
    }

    private data class CoreSnapshot(
        val wallet: WalletStateEntity,
        val thresholds: List<com.example.data.local.RankThresholdEntity>,
        val summaries: List<DailySummaryEntity>,
        val habits: List<DailyHabitEntity>,
        val oaths: List<OathHistoryEntity>
    )

    private data class LiveSnapshot(
        val txns: List<CoinTransactionEntity>,
        val whitelist: List<WhitelistedAppEntity>,
        val prefs: UserPreferences,
        val timer: LiveTimerState,
        val promo: PromotionEvent?
    )

    private data class EnvSnapshot(
        val apps: List<InstalledAppItem>,
        val perms: PermissionStatus,
        val syncing: Boolean,
        val msg: String?
    )
}
