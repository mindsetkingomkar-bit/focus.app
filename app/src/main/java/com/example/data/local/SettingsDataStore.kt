package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sankalp_settings")

data class UserPreferences(
    val appsScriptUrl: String = DEFAULT_APPS_SCRIPT_URL,
    val lastSyncTimestampMs: Long = 0L,
    val lastSyncStatus: String = "Never synced",
    val customTimerMinutes: Int = 25,
    val isStopwatchMode: Boolean = true,
    val floatingBubbleEnabled: Boolean = true,
    val supremeLeaderNeonThemeEnabled: Boolean = false,
    val onboardingDismissed: Boolean = false,
    val activeUnlockPackage: String = "",
    val activeUnlockExpiryMs: Long = 0L,
    val lastMidnightPenaltyDateKey: String = "",
    val lastLateNightPenaltyDateKey: String = "",
    val lastHonestyCheckDateKey: String = "",
    val pendingHonestyCheck: Boolean = false,
    val noConfidenceWarningLevel: Int = 0 // 0 = none, 1 = warned, 2 = demoted notice
) {
    companion object {
        const val DEFAULT_APPS_SCRIPT_URL =
            "https://script.google.com/macros/s/AKfycbxV07m6qlePt4M18QxlKcN9SHdC1LEmKGpcOkHfgDMQtgDU7ypwQGuavyCvrHkXZ45JPg/exec"
    }
}

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        val LAST_SYNC_TS = longPreferencesKey("last_sync_timestamp_ms")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val CUSTOM_TIMER_MINUTES = intPreferencesKey("custom_timer_minutes")
        val IS_STOPWATCH_MODE = booleanPreferencesKey("is_stopwatch_mode")
        val FLOATING_BUBBLE_ENABLED = booleanPreferencesKey("floating_bubble_enabled")
        val SUPREME_LEADER_NEON_ENABLED = booleanPreferencesKey("supreme_leader_neon_enabled")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
        val ACTIVE_UNLOCK_PACKAGE = stringPreferencesKey("active_unlock_package")
        val ACTIVE_UNLOCK_EXPIRY_MS = longPreferencesKey("active_unlock_expiry_ms")
        val LAST_MIDNIGHT_PENALTY_DATE = stringPreferencesKey("last_midnight_penalty_date")
        val LAST_LATE_NIGHT_PENALTY_DATE = stringPreferencesKey("last_late_night_penalty_date")
        val LAST_HONESTY_CHECK_DATE = stringPreferencesKey("last_honesty_check_date")
        val PENDING_HONESTY_CHECK = booleanPreferencesKey("pending_honesty_check")
        val NO_CONFIDENCE_WARNING_LEVEL = intPreferencesKey("no_confidence_warning_level")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            appsScriptUrl = prefs[Keys.APPS_SCRIPT_URL]
                ?: UserPreferences.DEFAULT_APPS_SCRIPT_URL,
            lastSyncTimestampMs = prefs[Keys.LAST_SYNC_TS] ?: 0L,
            lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "Ready to sync",
            customTimerMinutes = prefs[Keys.CUSTOM_TIMER_MINUTES] ?: 25,
            isStopwatchMode = prefs[Keys.IS_STOPWATCH_MODE] ?: true,
            floatingBubbleEnabled = prefs[Keys.FLOATING_BUBBLE_ENABLED] ?: true,
            supremeLeaderNeonThemeEnabled = prefs[Keys.SUPREME_LEADER_NEON_ENABLED] ?: false,
            onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
            activeUnlockPackage = prefs[Keys.ACTIVE_UNLOCK_PACKAGE] ?: "",
            activeUnlockExpiryMs = prefs[Keys.ACTIVE_UNLOCK_EXPIRY_MS] ?: 0L,
            lastMidnightPenaltyDateKey = prefs[Keys.LAST_MIDNIGHT_PENALTY_DATE] ?: "",
            lastLateNightPenaltyDateKey = prefs[Keys.LAST_LATE_NIGHT_PENALTY_DATE] ?: "",
            lastHonestyCheckDateKey = prefs[Keys.LAST_HONESTY_CHECK_DATE] ?: "",
            pendingHonestyCheck = prefs[Keys.PENDING_HONESTY_CHECK] ?: false,
            noConfidenceWarningLevel = prefs[Keys.NO_CONFIDENCE_WARNING_LEVEL] ?: 0
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setAppsScriptUrl(url: String) {
        context.dataStore.edit { it[Keys.APPS_SCRIPT_URL] = url.trim() }
    }

    suspend fun updateSyncResult(timestampMs: Long, status: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_TS] = timestampMs
            it[Keys.LAST_SYNC_STATUS] = status
        }
    }

    suspend fun setTimerMode(isStopwatch: Boolean, customMinutes: Int) {
        context.dataStore.edit {
            it[Keys.IS_STOPWATCH_MODE] = isStopwatch
            it[Keys.CUSTOM_TIMER_MINUTES] = customMinutes.coerceIn(1, 240)
        }
    }

    suspend fun setFloatingBubbleEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLOATING_BUBBLE_ENABLED] = enabled }
    }

    suspend fun setSupremeLeaderNeonEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SUPREME_LEADER_NEON_ENABLED] = enabled }
    }

    suspend fun setOnboardingDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DISMISSED] = dismissed }
    }

    suspend fun setActiveUnlockPass(packageName: String, expiryMs: Long) {
        context.dataStore.edit {
            it[Keys.ACTIVE_UNLOCK_PACKAGE] = packageName
            it[Keys.ACTIVE_UNLOCK_EXPIRY_MS] = expiryMs
        }
    }

    suspend fun clearActiveUnlockPass() {
        context.dataStore.edit {
            it[Keys.ACTIVE_UNLOCK_PACKAGE] = ""
            it[Keys.ACTIVE_UNLOCK_EXPIRY_MS] = 0L
        }
    }

    suspend fun setLastMidnightPenaltyDateKey(dateKey: String) {
        context.dataStore.edit { it[Keys.LAST_MIDNIGHT_PENALTY_DATE] = dateKey }
    }

    suspend fun setLastLateNightPenaltyDateKey(dateKey: String) {
        context.dataStore.edit { it[Keys.LAST_LATE_NIGHT_PENALTY_DATE] = dateKey }
    }

    suspend fun setHonestyCheckState(dateKey: String, pending: Boolean) {
        context.dataStore.edit {
            it[Keys.LAST_HONESTY_CHECK_DATE] = dateKey
            it[Keys.PENDING_HONESTY_CHECK] = pending
        }
    }

    suspend fun setPendingHonestyCheck(pending: Boolean) {
        context.dataStore.edit { it[Keys.PENDING_HONESTY_CHECK] = pending }
    }

    suspend fun setNoConfidenceWarningLevel(level: Int) {
        context.dataStore.edit { it[Keys.NO_CONFIDENCE_WARNING_LEVEL] = level }
    }
}
