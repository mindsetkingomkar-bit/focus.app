package com.omkar.sankalpfocus.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val displayTimeFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        return synchronized(keyFormat) { keyFormat.format(Date(nowMs)) }
    }

    fun yesterdayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return synchronized(keyFormat) { keyFormat.format(cal.time) }
    }

    fun formatDate(timestampMs: Long): String {
        if (timestampMs <= 0L) return "—"
        return synchronized(displayDateFormat) { displayDateFormat.format(Date(timestampMs)) }
    }

    fun formatDateTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Never"
        return synchronized(displayTimeFormat) { displayTimeFormat.format(Date(timestampMs)) }
    }

    fun epochDay(nowMs: Long = System.currentTimeMillis()): Long {
        return nowMs / (24L * 60L * 60L * 1000L)
    }

    fun lastNDaysKeys(days: Int, nowMs: Long = System.currentTimeMillis()): List<String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val result = ArrayList<String>(days)
        for (i in (days - 1) downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -i)
            result.add(synchronized(keyFormat) { keyFormat.format(c.time) })
        }
        return result
    }

    fun formatMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
