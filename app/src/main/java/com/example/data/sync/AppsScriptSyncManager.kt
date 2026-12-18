package com.example.data.sync

import com.example.data.local.SankalpDao
import com.example.data.local.SettingsDataStore
import com.example.data.local.WalletStateEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class SyncResult {
    data class Success(val message: String, val timestampMs: Long) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

class AppsScriptSyncManager(
    private val dao: SankalpDao,
    private val settingsDataStore: SettingsDataStore
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(BackupPayload::class.java)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun backupToDrive(): SyncResult = withContext(Dispatchers.IO) {
        val prefs = settingsDataStore.getSnapshot()
        val url = prefs.appsScriptUrl.trim()
        if (url.isEmpty() || !url.startsWith("http")) {
            val msg = "Invalid Apps Script URL"
            settingsDataStore.updateSyncResult(System.currentTimeMillis(), msg)
            return@withContext SyncResult.Error(msg)
        }

        try {
            val wallet = dao.getWalletState() ?: WalletStateEntity()
            val thresholds = dao.getRankThresholds()
            val sessions = dao.getAllSessions()
            val transactions = dao.getAllTransactions()
            val summaries = dao.getAllDailySummaries()
            val habits = dao.getAllDailyHabits()
            val oaths = dao.getAllOathHistory()
            val whitelist = dao.getAllWhitelistedApps()

            val payload = BackupPayload(
                exportedAtMs = System.currentTimeMillis(),
                walletState = WalletStateDto.fromEntity(wallet),
                rankThresholds = thresholds.map { RankThresholdDto.fromEntity(it) },
                studySessions = sessions.map { StudySessionDto.fromEntity(it) },
                coinTransactions = transactions.map { CoinTransactionDto.fromEntity(it) },
                dailySummaries = summaries.map { DailySummaryDto.fromEntity(it) },
                dailyHabits = habits.map { DailyHabitDto.fromEntity(it) },
                oathHistory = oaths.map { OathHistoryDto.fromEntity(it) },
                whitelistedApps = whitelist.map { WhitelistedAppDto.fromEntity(it) }
            )

            val jsonBody = payloadAdapter.toJson(payload)
            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody(jsonMediaType))
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = "Backup failed (HTTP ${response.code})"
                    settingsDataStore.updateSyncResult(System.currentTimeMillis(), errMsg)
                    return@withContext SyncResult.Error(errMsg)
                }

                val now = System.currentTimeMillis()
                val statusMsg = "Backed up (${sessions.size} sessions, ${wallet.semesterJarCoins} jar coins)"
                settingsDataStore.updateSyncResult(now, statusMsg)
                SyncResult.Success(statusMsg, now)
            }
        } catch (e: Exception) {
            val errMsg = "Sync error: ${e.localizedMessage ?: "Network failure"}"
            settingsDataStore.updateSyncResult(System.currentTimeMillis(), errMsg)
            SyncResult.Error(errMsg)
        }
    }

    suspend fun restoreFromDrive(): SyncResult = withContext(Dispatchers.IO) {
        val prefs = settingsDataStore.getSnapshot()
        val url = prefs.appsScriptUrl.trim()
        if (url.isEmpty() || !url.startsWith("http")) {
            return@withContext SyncResult.Error("Invalid Apps Script URL")
        }

        try {
            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string()?.trim().orEmpty()
                if (!response.isSuccessful || rawBody.isEmpty()) {
                    val errMsg = "Restore failed (HTTP ${response.code})"
                    settingsDataStore.updateSyncResult(System.currentTimeMillis(), errMsg)
                    return@withContext SyncResult.Error(errMsg)
                }

                // Some Apps Script endpoints wrap the backup JSON inside {"data": ...} or {"content": ...}
                val candidateJson = extractBackupJson(rawBody)
                val payload = payloadAdapter.fromJson(candidateJson)
                    ?: return@withContext SyncResult.Error("No valid habit_app backup found on Drive")

                dao.restoreFullSnapshot(
                    walletState = payload.walletState.toEntity(),
                    thresholds = payload.rankThresholds.map { it.toEntity() },
                    sessions = payload.studySessions.map { it.toEntity() },
                    transactions = payload.coinTransactions.map { it.toEntity() },
                    summaries = payload.dailySummaries.map { it.toEntity() },
                    habits = payload.dailyHabits.map { it.toEntity() },
                    oaths = payload.oathHistory.map { it.toEntity() },
                    whitelistedApps = payload.whitelistedApps.map { it.toEntity() }
                )

                val now = System.currentTimeMillis()
                val msg = "Restored ${payload.studySessions.size} sessions & ${payload.walletState.semesterJarCoins} jar coins"
                settingsDataStore.updateSyncResult(now, msg)
                SyncResult.Success(msg, now)
            }
        } catch (e: Exception) {
            val errMsg = "Restore error: ${e.localizedMessage ?: "Invalid backup data"}"
            settingsDataStore.updateSyncResult(System.currentTimeMillis(), errMsg)
            SyncResult.Error(errMsg)
        }
    }

    private fun extractBackupJson(raw: String): String {
        return try {
            val obj = JSONObject(raw)
            when {
                obj.has("walletState") -> raw
                obj.has("data") -> {
                    val data = obj.get("data")
                    if (data is String) data else data.toString()
                }
                obj.has("content") -> {
                    val content = obj.get("content")
                    if (content is String) content else content.toString()
                }
                else -> raw
            }
        } catch (_: Exception) {
            raw
        }
    }
}
