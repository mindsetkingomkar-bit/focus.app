package com.example.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.example.receiver.FocusDeviceAdminReceiver
import java.util.Calendar

data class PermissionStatus(
    val overlayGranted: Boolean,
    val usageStatsGranted: Boolean,
    val accessibilityGranted: Boolean,
    val deviceAdminGranted: Boolean,
    val notificationsGranted: Boolean
) {
    val allGranted: Boolean
        get() = overlayGranted && usageStatsGranted && accessibilityGranted && deviceAdminGranted && notificationsGranted
}

data class InstalledAppItem(
    val packageName: String,
    val appName: String
)

object PermissionHelper {

    fun getStatus(context: Context): PermissionStatus {
        return PermissionStatus(
            overlayGranted = Settings.canDrawOverlays(context),
            usageStatsGranted = hasUsageStatsPermission(context),
            accessibilityGranted = isAccessibilityServiceEnabled(context),
            deviceAdminGranted = isDeviceAdminActive(context),
            notificationsGranted = hasNotificationPermission(context)
        )
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val expected = ComponentName(context, AppBlockerAccessibilityService::class.java)
        return enabledServices.any {
            val info = it.resolveInfo?.serviceInfo ?: return@any false
            ComponentName(info.packageName, info.name) == expected
        }
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(context, FocusDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(admin)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun overlaySettingsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun usageStatsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun accessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun deviceAdminIntent(context: Context): Intent {
        val admin = ComponentName(context, FocusDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Protects Sankalp Focus from uninstallation while study locks are active."
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun queryLaunchableApps(context: Context): List<InstalledAppItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString() ?: pkg
                InstalledAppItem(packageName = pkg, appName = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    /**
     * Calculates active screen usage (in minutes) between 11:30 PM and 6:00 AM
     * using UsageStatsManager for the late-night penalty check.
     */
    fun getLateNightUsageMinutes(context: Context): Int {
        if (!hasUsageStatsPermission(context)) return 0
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)

        val windowStart = Calendar.getInstance().apply {
            timeInMillis = now
            if (hour < 6) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val windowEnd = Calendar.getInstance().apply {
            timeInMillis = windowStart
            add(Calendar.HOUR_OF_DAY, 6)
            add(Calendar.MINUTE, 30) // 6:00 AM
        }.timeInMillis

        // Only evaluate once we're inside or past the late night window
        val effectiveEnd = minOf(now, windowEnd)
        if (effectiveEnd <= windowStart) return 0
        if (hour in 6..22 || (hour == 23 && minute < 30)) {
            // Check previous night if between 6 AM and 11:30 PM? Only if worker runs right after 6 AM
        }

        return try {
            val events = usm.queryEvents(windowStart, effectiveEnd)
            val event = UsageEvents.Event()
            var totalForegroundMs = 0L
            var currentStart = 0L
            var isForeground = false

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                @Suppress("DEPRECATION")
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (!isForeground) {
                            currentStart = event.timeStamp
                            isForeground = true
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        if (isForeground && event.timeStamp > currentStart) {
                            totalForegroundMs += (event.timeStamp - currentStart)
                            isForeground = false
                        }
                    }
                }
            }
            if (isForeground && effectiveEnd > currentStart) {
                totalForegroundMs += (effectiveEnd - currentStart)
            }
            (totalForegroundMs / 60_000L).toInt()
        } catch (_: Exception) {
            0
        }
    }
}
