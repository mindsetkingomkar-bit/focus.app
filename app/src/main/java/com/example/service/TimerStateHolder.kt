package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LiveTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isStopwatchMode: Boolean = true,
    val elapsedSeconds: Int = 0,
    val countdownTotalSeconds: Int = 25 * 60,
    val countdownRemainingSeconds: Int = 25 * 60,
    val continuousSecondsWithoutPause: Int = 0,
    val currentBlockSeconds: Int = 0, // 0..599 toward next 10-min coin
    val coinsEarnedThisSession: Int = 0,
    val lastCoinBurstTimestampMs: Long = 0L
) {
    val blockProgressFraction: Float
        get() = (currentBlockSeconds.coerceIn(0, 600)) / 600f

    val displaySeconds: Int
        get() = if (isStopwatchMode) elapsedSeconds else countdownRemainingSeconds
}

object TimerStateHolder {
    private val _state = MutableStateFlow(LiveTimerState())
    val state: StateFlow<LiveTimerState> = _state.asStateFlow()

    fun update(transform: (LiveTimerState) -> LiveTimerState) {
        _state.update(transform)
    }

    fun reset(isStopwatchMode: Boolean, customMinutes: Int) {
        val total = (customMinutes.coerceIn(1, 240)) * 60
        _state.value = LiveTimerState(
            isRunning = false,
            isPaused = false,
            isStopwatchMode = isStopwatchMode,
            elapsedSeconds = 0,
            countdownTotalSeconds = total,
            countdownRemainingSeconds = total,
            continuousSecondsWithoutPause = 0,
            currentBlockSeconds = 0,
            coinsEarnedThisSession = 0
        )
    }
}
