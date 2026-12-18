package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import com.example.SankalpApplication
import com.example.data.repository.FocusRepository
import com.example.domain.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppBlockerAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null

    private var lockOverlayView: View? = null
    private var countdownPillView: TextView? = null
    private var countdownJob: Job? = null

    private var currentForegroundPkg: String = ""
    private var lastShieldReturnMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        currentForegroundPkg = pkg

        scope.launch {
            evaluateForegroundPackage(pkg, event)
        }
    }

    override fun onInterrupt() {
        removeLockOverlay()
        removeCountdownPill()
    }

    private suspend fun evaluateForegroundPackage(pkg: String, event: AccessibilityEvent) {
        val app = application as SankalpApplication
        val repo = app.repository
        val prefs = app.settingsDataStore.getSnapshot()
        val spendableCoins = repo.getSpendableCoinsSnapshot()
        val timerRunning = TimerStateHolder.state.value.isRunning

        // 1. Anti-Bypass Shield: Block Settings/PackageInstaller targeting this app when coins <= 0 OR timer is running
        if ((spendableCoins <= 0 || timerRunning) && pkg in SETTINGS_AND_INSTALLER_PACKAGES) {
            if (isTargetingSelfOrAdminInSettings(event)) {
                val now = System.currentTimeMillis()
                if (now - lastShieldReturnMs > 800L) {
                    lastShieldReturnMs = now
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    showLockOverlay(
                        blockedPkg = pkg,
                        spendableCoins = spendableCoins,
                        isAntiBypassAlert = true
                    )
                }
                return
            }
        }

        // 2. Check if package is coin-gated (Instagram or YouTube)
        if (pkg != FocusRepository.INSTAGRAM_PACKAGE && pkg != FocusRepository.YOUTUBE_PACKAGE) {
            removeLockOverlay()
            if (prefs.activeUnlockPackage.isEmpty() || prefs.activeUnlockExpiryMs <= System.currentTimeMillis()) {
                removeCountdownPill()
            }
            return
        }

        // 3. Whitelisted Study App rule: YouTube (or any whitelisted app) is FREE while study timer is actively running
        val isWhitelisted = repo.isPackageWhitelisted(pkg)
        if (timerRunning && isWhitelisted) {
            removeLockOverlay()
            removeCountdownPill()
            return
        }

        // 4. Check Active Timed Pass
        val now = System.currentTimeMillis()
        if (prefs.activeUnlockPackage == pkg && prefs.activeUnlockExpiryMs > now) {
            removeLockOverlay()
            ensureCountdownPillRunning(pkg, prefs.activeUnlockExpiryMs)
            return
        } else if (prefs.activeUnlockPackage == pkg && prefs.activeUnlockExpiryMs > 0L) {
            // Pass just expired
            app.settingsDataStore.clearActiveUnlockPass()
            removeCountdownPill()
            performGlobalAction(GLOBAL_ACTION_HOME)
        }

        // 5. No active pass -> Enforce Zero-Coin Hard Lock or Coin Unlock Prompt
        showLockOverlay(
            blockedPkg = pkg,
            spendableCoins = spendableCoins,
            isAntiBypassAlert = false
        )
    }

    private fun isTargetingSelfOrAdminInSettings(event: AccessibilityEvent): Boolean {
        val textDump = StringBuilder()
        event.text.forEach { textDump.append(it).append(" ") }
        try {
            rootInActiveWindow?.let { root ->
                collectNodeText(root, textDump, 0)
            }
        } catch (_: Exception) {
        }
        val combined = textDump.toString().lowercase()
        val mentionsApp = combined.contains("sankalp") || combined.contains(packageName.lowercase())
        val mentionsDangerAction = combined.contains("force stop") ||
            combined.contains("uninstall") ||
            combined.contains("deactivate") ||
            combined.contains("device admin") ||
            combined.contains("accessibility") ||
            combined.contains("app info") ||
            combined.contains("clear data")
        return mentionsApp && mentionsDangerAction
    }

    private fun collectNodeText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 8) return
        node.text?.let { sb.append(it).append(' ') }
        node.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until node.childCount) {
            collectNodeText(node.getChild(i), sb, depth + 1)
        }
    }

    private fun ensureCountdownPillRunning(pkg: String, expiryMs: Long) {
        if (!Settings.canDrawOverlays(this)) return
        showOrUpdateCountdownPill(pkg, expiryMs)

        if (countdownJob?.isActive == true) return
        countdownJob = scope.launch {
            while (isActive) {
                val app = application as SankalpApplication
                val prefs = app.settingsDataStore.getSnapshot()
                val now = System.currentTimeMillis()
                val remainingMs = prefs.activeUnlockExpiryMs - now
                if (prefs.activeUnlockPackage.isEmpty() || remainingMs <= 0L) {
                    app.settingsDataStore.clearActiveUnlockPass()
                    removeCountdownPill()
                    if (currentForegroundPkg == pkg) {
                        performGlobalAction(GLOBAL_ACTION_HOME)
                        val coins = app.repository.getSpendableCoinsSnapshot()
                        showLockOverlay(pkg, coins, isAntiBypassAlert = false)
                    }
                    break
                }
                showOrUpdateCountdownPill(prefs.activeUnlockPackage, prefs.activeUnlockExpiryMs)
                delay(1000L)
            }
        }
    }

    private fun showOrUpdateCountdownPill(pkg: String, expiryMs: Long) {
        val wm = windowManager ?: return
        val remainingSec = ((expiryMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
        val tag = if (pkg == FocusRepository.INSTAGRAM_PACKAGE) "IG" else "YT"
        val label = "$tag PASS • ${DateUtils.formatMmSs(remainingSec)}"

        val existing = countdownPillView
        if (existing != null) {
            existing.text = label
            return
        }

        val density = resources.displayMetrics.density
        val pill = TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(
                (14 * density).toInt(),
                (6 * density).toInt(),
                (14 * density).toInt(),
                (6 * density).toInt()
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24f * density
                setColor(Color.parseColor("#E6EF4444"))
                setStroke((1 * density).toInt(), Color.parseColor("#FCA5A5"))
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (36 * density).toInt()
        }

        try {
            wm.addView(pill, params)
            countdownPillView = pill
        } catch (_: Exception) {
        }
    }

    private fun removeCountdownPill() {
        countdownJob?.cancel()
        val view = countdownPillView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        countdownPillView = null
    }

    private fun showLockOverlay(
        blockedPkg: String,
        spendableCoins: Int,
        isAntiBypassAlert: Boolean
    ) {
        if (!Settings.canDrawOverlays(this)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            return
        }
        removeLockOverlay()

        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        val isZeroCoins = spendableCoins <= 0

        val appName = when (blockedPkg) {
            FocusRepository.INSTAGRAM_PACKAGE -> "Instagram"
            FocusRepository.YOUTUBE_PACKAGE -> "YouTube"
            else -> "System Shield"
        }
        val rateText = if (blockedPkg == FocusRepository.INSTAGRAM_PACKAGE) {
            "1 Coin = 5 Minutes"
        } else {
            "1 Coin = 10 Minutes"
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F5090D16"))
            setPadding((28 * density).toInt(), (48 * density).toInt(), (28 * density).toInt(), (48 * density).toInt())
        }

        val badge = TextView(this).apply {
            text = if (isAntiBypassAlert) "ANTI-BYPASS SHIELD ACTIVE" else "SANKALP FOCUS COIN GATE"
            setTextColor(Color.parseColor(if (isAntiBypassAlert || isZeroCoins) "#EF4444" else "#F5C542"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val headline = TextView(this).apply {
            text = when {
                isAntiBypassAlert -> "Settings Protection Locked"
                isZeroCoins -> "0 Coins Available — Study 10 mins to unlock"
                else -> "$appName is Coin-Gated"
            }
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, (16 * density).toInt(), 0, (12 * density).toInt())
        }

        val subtitle = TextView(this).apply {
            text = when {
                isAntiBypassAlert -> "Sankalp Focus settings cannot be altered while Spendable Wallet is empty or a Study Timer is running."
                isZeroCoins -> "Your Spendable Wallet has $spendableCoins coins. Complete a 10-minute focus session to earn 1 Coin."
                else -> "Spendable Wallet: $spendableCoins Coins\nRate: $rateText"
            }
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (28 * density).toInt())
        }

        container.addView(badge)
        container.addView(headline)
        container.addView(subtitle)

        if (!isAntiBypassAlert && !isZeroCoins &&
            (blockedPkg == FocusRepository.INSTAGRAM_PACKAGE || blockedPkg == FocusRepository.YOUTUBE_PACKAGE)
        ) {
            val unlockBtn = Button(this).apply {
                text = "Spend 1 Coin • Unlock $appName ($rateText)"
                setTextColor(Color.parseColor("#090D16"))
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    cornerRadius = 16f * density
                    setColor(Color.parseColor("#F5C542"))
                }
                setPadding((20 * density).toInt(), (14 * density).toInt(), (20 * density).toInt(), (14 * density).toInt())
                setOnClickListener {
                    scope.launch {
                        val app = application as SankalpApplication
                        val expiry = app.repository.purchaseEntertainmentPass(blockedPkg)
                        if (expiry != null) {
                            removeLockOverlay()
                            ensureCountdownPillRunning(blockedPkg, expiry)
                        }
                    }
                }
            }
            container.addView(unlockBtn, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * density).toInt() })
        }

        val startStudyBtn = Button(this).apply {
            text = "Start Study"
            setTextColor(Color.parseColor("#090D16"))
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                cornerRadius = 16f * density
                setColor(Color.parseColor("#10B981"))
            }
            setPadding((20 * density).toInt(), (14 * density).toInt(), (20 * density).toInt(), (14 * density).toInt())
            setOnClickListener {
                removeLockOverlay()
                val launchIntent = Intent(this@AppBlockerAccessibilityService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                startActivity(launchIntent)
            }
        }
        container.addView(startStudyBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = (12 * density).toInt() })

        val homeBtn = Button(this).apply {
            text = "Return Home"
            setTextColor(Color.parseColor("#F8FAFC"))
            background = GradientDrawable().apply {
                cornerRadius = 16f * density
                setColor(Color.parseColor("#131B2E"))
                setStroke((1 * density).toInt(), Color.parseColor("#2A3958"))
            }
            setPadding((20 * density).toInt(), (14 * density).toInt(), (20 * density).toInt(), (14 * density).toInt())
            setOnClickListener {
                removeLockOverlay()
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }
        container.addView(homeBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
            PixelFormat.TRANSLUCENT
        )

        try {
            wm.addView(container, params)
            lockOverlayView = container
        } catch (_: Exception) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    private fun removeLockOverlay() {
        val view = lockOverlayView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        lockOverlayView = null
    }

    override fun onDestroy() {
        removeLockOverlay()
        removeCountdownPill()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private val SETTINGS_AND_INSTALLER_PACKAGES = setOf(
            "com.android.settings",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller"
        )
    }
}
