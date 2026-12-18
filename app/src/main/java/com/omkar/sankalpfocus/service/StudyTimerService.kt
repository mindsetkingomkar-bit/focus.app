package com.omkar.sankalpfocus.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.omkar.sankalpfocus.MainActivity
import com.omkar.sankalpfocus.SankalpApplication
import com.omkar.sankalpfocus.domain.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class StudyTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var bubbleView: FloatingTimerBubbleView? = null
    private var windowManager: WindowManager? = null
    private var bubbleLayoutParams: WindowManager.LayoutParams? = null
    private var todayCoinsEarnedCached: Int = 0
    private var bubbleGoldGlowUntilMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val isStopwatch = intent.getBooleanExtra(EXTRA_STOPWATCH, true)
                val customMinutes = intent.getIntExtra(EXTRA_CUSTOM_MINUTES, 25)
                startOrResumeTimer(isStopwatch, customMinutes)
            }
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESUME -> resumeTimer()
            ACTION_TOGGLE_PAUSE -> {
                if (TimerStateHolder.state.value.isPaused) resumeTimer() else pauseTimer()
            }
            ACTION_STOP -> stopTimerAndFinish()
            ACTION_SHOW_BUBBLE -> showFloatingBubbleIfAllowed()
            ACTION_HIDE_BUBBLE -> removeFloatingBubble()
        }
        return START_STICKY
    }

    private fun startOrResumeTimer(isStopwatch: Boolean, customMinutes: Int) {
        val current = TimerStateHolder.state.value
        if (!current.isRunning) {
            val total = customMinutes.coerceIn(1, 240) * 60
            TimerStateHolder.update {
                it.copy(
                    isRunning = true,
                    isPaused = false,
                    isStopwatchMode = isStopwatch,
                    elapsedSeconds = 0,
                    countdownTotalSeconds = total,
                    countdownRemainingSeconds = total,
                    continuousSecondsWithoutPause = 0,
                    currentBlockSeconds = 0,
                    coinsEarnedThisSession = 0
                )
            }
        } else {
            TimerStateHolder.update { it.copy(isPaused = false) }
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        showFloatingBubbleIfAllowed()
        startTicker()
    }

    private fun pauseTimer() {
        TimerStateHolder.update {
            it.copy(
                isPaused = true,
                continuousSecondsWithoutPause = 0
            )
        }
        updateNotification()
        bubbleView?.invalidate()
    }

    private fun resumeTimer() {
        TimerStateHolder.update { it.copy(isPaused = false) }
        updateNotification()
        bubbleView?.invalidate()
    }

    private fun stopTimerAndFinish() {
        tickerJob?.cancel()
        val state = TimerStateHolder.state.value
        val remainingBlockSeconds = state.currentBlockSeconds
        val modeLabel = if (state.isStopwatchMode) "Stopwatch" else "Countdown"
        if (remainingBlockSeconds >= 10) {
            serviceScope.launch(Dispatchers.IO) {
                app().repository.logPartialStudySeconds(remainingBlockSeconds, modeLabel)
            }
        }
        TimerStateHolder.reset(
            isStopwatchMode = state.isStopwatchMode,
            customMinutes = (state.countdownTotalSeconds / 60).coerceAtLeast(1)
        )
        removeFloatingBubble()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val state = TimerStateHolder.state.value
                if (!state.isRunning) break
                if (state.isPaused) continue

                val newElapsed = state.elapsedSeconds + 1
                val newBlock = state.currentBlockSeconds + 1
                val newContinuous = state.continuousSecondsWithoutPause + 1
                val newRemaining = if (!state.isStopwatchMode) {
                    (state.countdownRemainingSeconds - 1).coerceAtLeast(0)
                } else {
                    state.countdownRemainingSeconds
                }

                if (newBlock >= 600) {
                    val zeroPauseReached = newContinuous > 0 && (newContinuous % 1800 == 0)
                    val modeLabel = if (state.isStopwatchMode) "Stopwatch" else "Countdown"
                    TimerStateHolder.update {
                        it.copy(
                            elapsedSeconds = newElapsed,
                            countdownRemainingSeconds = newRemaining,
                            currentBlockSeconds = 0,
                            continuousSecondsWithoutPause = newContinuous,
                            lastCoinBurstTimestampMs = System.currentTimeMillis()
                        )
                    }
                    launch(Dispatchers.IO) {
                        val earned = app().repository.recordTenMinuteBlock(
                            isZeroPauseComboReached = zeroPauseReached,
                            modeLabel = modeLabel
                        )
                        todayCoinsEarnedCached += earned
                        TimerStateHolder.update {
                            it.copy(coinsEarnedThisSession = it.coinsEarnedThisSession + earned)
                        }
                    }
                    triggerCoinFeedback()
                } else {
                    TimerStateHolder.update {
                        it.copy(
                            elapsedSeconds = newElapsed,
                            countdownRemainingSeconds = newRemaining,
                            currentBlockSeconds = newBlock,
                            continuousSecondsWithoutPause = newContinuous
                        )
                    }
                }

                updateNotification()
                bubbleView?.invalidate()

                if (!state.isStopwatchMode && newRemaining <= 0) {
                    stopTimerAndFinish()
                    break
                }
            }
        }
    }

    private fun triggerCoinFeedback() {
        bubbleGoldGlowUntilMs = System.currentTimeMillis() + 3000L
        bubbleView?.invalidate()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(260L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(260L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(260L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun showFloatingBubbleIfAllowed() {
        if (!Settings.canDrawOverlays(this)) return
        if (!TimerStateHolder.state.value.isRunning) return
        if (bubbleView != null) return

        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        val params = WindowManager.LayoutParams(
            (132 * density).toInt(),
            (46 * density).toInt(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (24 * density).toInt()
            y = (140 * density).toInt()
        }

        val view = FloatingTimerBubbleView(this)
        view.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var moved = false

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (abs(dx) > 8 || abs(dy) > 8) moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        try {
                            wm.updateViewLayout(view, params)
                        } catch (_: Exception) {
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) {
                            val openIntent = Intent(this@StudyTimerService, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                            startActivity(openIntent)
                        }
                        return true
                    }
                }
                return false
            }
        })

        try {
            wm.addView(view, params)
            bubbleView = view
            bubbleLayoutParams = params
        } catch (_: Exception) {
        }
    }

    private fun removeFloatingBubble() {
        val view = bubbleView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        bubbleView = null
        bubbleLayoutParams = null
    }

    private fun buildNotification(): Notification {
        val state = TimerStateHolder.state.value
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StudyTimerService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, StudyTimerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val formattedTime = DateUtils.formatMmSs(state.displaySeconds)
        val statusPrefix = if (state.isPaused) "Paused" else "Studying"
        val toggleLabel = if (state.isPaused) "Resume" else "Pause"

        return NotificationCompat.Builder(this, SankalpApplication.CHANNEL_TIMER_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$statusPrefix • $formattedTime")
            .setContentText("Session Coins: +${state.coinsEarnedThisSession} • Today: $todayCoinsEarnedCached")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openIntent)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, "End", stopIntent)
            .build()
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun app(): SankalpApplication = application as SankalpApplication

    override fun onDestroy() {
        removeFloatingBubble()
        tickerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    inner class FloatingTimerBubbleView(context: Context) : View(context) {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val ringTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#2A3958")
        }
        private val ringProgressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        private val ringRect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val state = TimerStateHolder.state.value
            val density = resources.displayMetrics.density
            val w = width.toFloat()
            val h = height.toFloat()
            val radius = h / 2f
            val isGoldGlow = System.currentTimeMillis() < bubbleGoldGlowUntilMs

            bgPaint.color = if (isGoldGlow) {
                Color.parseColor("#EE2B230E")
            } else {
                Color.parseColor("#E6090D16")
            }

            borderPaint.strokeWidth = if (isGoldGlow) 2.5f * density else 1.5f * density
            borderPaint.color = when {
                isGoldGlow -> Color.parseColor("#F5C542")
                state.isPaused -> Color.parseColor("#F59E0B")
                else -> Color.parseColor("#10B981")
            }

            val inset = 2f * density
            canvas.drawRoundRect(inset, inset, w - inset, h - inset, radius, radius, bgPaint)
            canvas.drawRoundRect(inset, inset, w - inset, h - inset, radius, radius, borderPaint)

            val ringSize = h - 16f * density
            val ringLeft = 12f * density
            val ringTop = (h - ringSize) / 2f
            ringRect.set(ringLeft, ringTop, ringLeft + ringSize, ringTop + ringSize)
            ringTrackPaint.strokeWidth = 3f * density
            ringProgressPaint.strokeWidth = 3f * density
            ringProgressPaint.color = if (isGoldGlow) Color.parseColor("#F5C542") else Color.parseColor("#10B981")

            canvas.drawOval(ringRect, ringTrackPaint)
            val sweepAngle = 360f * state.blockProgressFraction
            canvas.drawArc(ringRect, -90f, sweepAngle, false, ringProgressPaint)

            textPaint.textSize = 15f * density
            textPaint.color = if (isGoldGlow) Color.parseColor("#F5C542") else Color.parseColor("#F8FAFC")
            val timeStr = DateUtils.formatMmSs(state.displaySeconds)
            val textX = ringLeft + ringSize + 10f * density
            val textY = h / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(timeStr, textX, textY, textPaint)
        }
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.omkar.sankalpfocus.action.TIMER_START"
        const val ACTION_PAUSE = "com.omkar.sankalpfocus.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.omkar.sankalpfocus.action.TIMER_RESUME"
        const val ACTION_TOGGLE_PAUSE = "com.omkar.sankalpfocus.action.TIMER_TOGGLE_PAUSE"
        const val ACTION_STOP = "com.omkar.sankalpfocus.action.TIMER_STOP"
        const val ACTION_SHOW_BUBBLE = "com.omkar.sankalpfocus.action.SHOW_BUBBLE"
        const val ACTION_HIDE_BUBBLE = "com.omkar.sankalpfocus.action.HIDE_BUBBLE"

        const val EXTRA_STOPWATCH = "extra_stopwatch"
        const val EXTRA_CUSTOM_MINUTES = "extra_custom_minutes"

        fun startService(context: Context, isStopwatch: Boolean, customMinutes: Int) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STOPWATCH, isStopwatch)
                putExtra(EXTRA_CUSTOM_MINUTES, customMinutes)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}
