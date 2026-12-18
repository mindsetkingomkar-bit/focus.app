package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyHabitEntity
import com.example.data.repository.FocusRepository
import com.example.domain.DateUtils
import com.example.domain.PoliticalRank
import com.example.ui.SankalpUiState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GlassmorphicCard
import com.example.ui.theme.GoldCoinPill
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FocusScreen(
    uiState: SankalpUiState,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSetTimerMode: (isStopwatch: Boolean, customMinutes: Int) -> Unit,
    onIncrementBoxA: () -> Unit,
    onDecrementBoxA: () -> Unit,
    onCompleteHabit: (DailyHabitEntity) -> Unit,
    onAddHabit: (String) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onActivatePmBooster: () -> Unit,
    onUnlockAndLaunchApp: (String) -> Unit,
    onOpenHonestyCheck: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var newHabitTitle by remember { mutableStateOf("") }

    // Haptic feedback whenever a 10-minute coin is earned!
    LaunchedEffect(uiState.timerState.lastCoinBurstTimestampMs) {
        if (uiState.timerState.lastCoinBurstTimestampMs > 0L) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val todayKey = DateUtils.todayDateKey()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header strip with Rank Badge & Wallets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.currentRank.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Focus Command",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldCoinPill(
                        coins = uiState.wallet.spendableCoins,
                        label = "Wallet"
                    )
                }
            }
        }

        // Permissions nudge if any required permission is missing
        if (!uiState.permissionStatus.allGranted) {
            item {
                GlassmorphicCard(
                    glowActive = true,
                    glowColor = RoyalGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPermissions() }
                        .testTag("permissions_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Permissions Warning",
                            tint = RoyalGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Complete Focus Shield Setup",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tap to grant Overlay, Accessibility, Usage & Admin permissions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // "Very Close" Blind Promotion Banner (NO threshold number or progress bar!)
        if (uiState.isVeryCloseToPromotion) {
            item {
                GlassmorphicCard(
                    glowActive = true,
                    glowColor = RoyalGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Promotion Alert",
                            tint = RoyalGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Oath Ceremony Alert: Very Close to Next Promotion!",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGold
                        )
                    }
                }
            }
        }

        // TWO-BOX TRANSFER MODULE
        item {
            TwoBoxTransferCard(
                boxATarget = uiState.wallet.boxADailyTarget,
                boxBEarned = uiState.wallet.boxBEarnedToday,
                currentBlockSeconds = uiState.timerState.currentBlockSeconds,
                lastBurstMs = uiState.timerState.lastCoinBurstTimestampMs,
                isTimerRunning = uiState.timerState.isRunning && !uiState.timerState.isPaused,
                onIncrementBoxA = onIncrementBoxA,
                onDecrementBoxA = onDecrementBoxA
            )
        }

        // STUDY TIMER / STOPWATCH CARD
        item {
            StudyTimerCard(
                uiState = uiState,
                onStartTimer = onStartTimer,
                onPauseTimer = onPauseTimer,
                onResumeTimer = onResumeTimer,
                onStopTimer = onStopTimer,
                onSetTimerMode = onSetTimerMode
            )
        }

        // PM 2X COIN HOUR BOOSTER (Unlocked at PM rank)
        if (uiState.currentRank.levelOrdinal >= PoliticalRank.PM.levelOrdinal) {
            item {
                val now = System.currentTimeMillis()
                val isBoosterActive = uiState.wallet.doubleCoinBoosterActiveUntilMs > now
                val daysSinceUsed = if (uiState.wallet.doubleCoinBoosterLastUsedEpochDay < 0) 999L
                else DateUtils.epochDay(now) - uiState.wallet.doubleCoinBoosterLastUsedEpochDay
                val canUse = !isBoosterActive && daysSinceUsed >= 7L

                GlassmorphicCard(
                    glowActive = isBoosterActive,
                    glowColor = RoyalGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "PM 2x Booster",
                                tint = RoyalGold,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "PM 2x Coin Hour",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = when {
                                        isBoosterActive -> "Active now! Earning 2 coins per 10 mins."
                                        canUse -> "Weekly booster ready to activate."
                                        else -> "Cooldown: ${7 - daysSinceUsed} days left."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Button(
                            onClick = onActivatePmBooster,
                            enabled = canUse,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = ObsidianBackground
                            ),
                            modifier = Modifier.testTag("pm_booster_button")
                        ) {
                            Text(if (isBoosterActive) "ACTIVE" else "ACTIVATE")
                        }
                    }
                }
            }
        }

        // COIN-GATED APPS LAUNCHER STRIP
        item {
            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Coin-Gated Distractions",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Instagram: 1 Coin = 5m • YouTube: 1 Coin = 10m (Free if whitelisted during study)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EntertainmentGateButton(
                        name = "Instagram",
                        rate = "1 Coin / 5m",
                        spendableCoins = uiState.wallet.spendableCoins,
                        onClick = { onUnlockAndLaunchApp(FocusRepository.INSTAGRAM_PACKAGE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unlock_instagram_button")
                    )
                    EntertainmentGateButton(
                        name = "YouTube",
                        rate = "1 Coin / 10m",
                        spendableCoins = uiState.wallet.spendableCoins,
                        onClick = { onUnlockAndLaunchApp(FocusRepository.YOUTUBE_PACKAGE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unlock_youtube_button")
                    )
                }
            }
        }

        // QUICK DAILY HABITS HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Quick Daily Habits",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    val extra = if (uiState.currentRank.levelOrdinal >= PoliticalRank.HOME_MINISTER.levelOrdinal) {
                        " • +1 Home Minister Bonus Active"
                    } else ""
                    Text(
                        text = "+1 Coin each upon verification$extra",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Row {
                    TextButton(onClick = onOpenHonestyCheck) {
                        Text("Honesty Check", color = RoyalGold)
                    }
                    IconButton(
                        onClick = { showAddHabitDialog = true },
                        modifier = Modifier.testTag("add_habit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Daily Habit",
                            tint = RoyalGold
                        )
                    }
                }
            }
        }

        items(uiState.habits, key = { it.id }) { habit ->
            val completedToday = habit.lastCompletedDateKey == todayKey
            GlassmorphicCard(
                glowActive = completedToday,
                glowColor = ElectricEmerald,
                contentPadding = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !completedToday) { onCompleteHabit(habit) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (completedToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (completedToday) "Completed" else "Pending",
                        tint = if (completedToday) ElectricEmerald else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (completedToday) ElectricEmerald else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (completedToday) "Completed today" else "Tap to claim +${habit.bonusCoins} Coin",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { onDeleteHabit(habit.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove habit",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddHabitDialog) {
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            containerColor = ElevatedNavy,
            title = { Text("New Daily Habit", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newHabitTitle,
                    onValueChange = { newHabitTitle = it },
                    label = { Text("Habit title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newHabitTitle.isNotBlank()) {
                            onAddHabit(newHabitTitle)
                            newHabitTitle = ""
                            showAddHabitDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBackground)
                ) {
                    Text("Add Habit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TwoBoxTransferCard(
    boxATarget: Int,
    boxBEarned: Int,
    currentBlockSeconds: Int,
    lastBurstMs: Long,
    isTimerRunning: Boolean,
    onIncrementBoxA: () -> Unit,
    onDecrementBoxA: () -> Unit
) {
    val remainingInBoxA = (boxATarget - boxBEarned).coerceAtLeast(0)
    val burstScale by animateFloatAsState(
        targetValue = if (System.currentTimeMillis() - lastBurstMs < 1600L) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "coin_burst_scale"
    )
    val progress = (currentBlockSeconds.coerceIn(0, 600)) / 600f
    val blockMins = currentBlockSeconds / 60
    val blockSecs = currentBlockSeconds % 60

    GlassmorphicCard(
        glowActive = isTimerRunning,
        glowColor = ElectricEmerald,
        modifier = Modifier
            .fillMaxWidth()
            .scale(burstScale)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Two-Box Coin Transfer",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "10m = +1 Coin",
                style = MaterialTheme.typography.labelSmall,
                color = RoyalGold
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // BOX A: Daily Mission
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianBackground.copy(alpha = 0.72f))
                    .border(1.dp, BorderSlate, RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Box A: Mission",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Text(
                            text = "$remainingInBoxA/$boxATarget",
                            style = TabularNumberStyle.copy(color = RoyalGold, fontSize = 13.sp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        repeat(remainingInBoxA) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Mission Coin",
                                tint = RoyalGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (remainingInBoxA == 0) {
                            Text(
                                text = "Mission Complete! (+1 Bonus)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricEmerald
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onDecrementBoxA,
                            modifier = Modifier.testTag("box_a_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Decrease Box A target",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onIncrementBoxA,
                            modifier = Modifier.testTag("box_a_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Increase Box A target",
                                tint = RoyalGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // BOX B: Earned Today
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianBackground.copy(alpha = 0.72f))
                    .border(
                        width = 1.dp,
                        color = if (boxBEarned > 0) ElectricEmerald.copy(alpha = 0.7f) else BorderSlate,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Box B: Earned",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Text(
                            text = "+$boxBEarned",
                            style = TabularNumberStyle.copy(color = ElectricEmerald, fontSize = 14.sp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(boxBEarned.coerceAtMost(15)) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Earned Coin",
                                tint = ElectricEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (boxBEarned == 0) {
                            Text(
                                text = "Complete 10m block to transfer first coin",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Current 10m Block",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = "${blockMins}m ${blockSecs}s / 10m 00s to next coin",
                style = TabularNumberStyle.copy(fontSize = 12.sp, color = RoyalGold)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = RoyalGold,
            trackColor = ElevatedNavy
        )
    }
}

@Composable
private fun StudyTimerCard(
    uiState: SankalpUiState,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSetTimerMode: (Boolean, Int) -> Unit
) {
    val timer = uiState.timerState
    val isStopwatch = uiState.preferences.isStopwatchMode
    val customMinutes = uiState.preferences.customTimerMinutes

    GlassmorphicCard(
        glowActive = timer.isRunning && !timer.isPaused,
        glowColor = ElectricEmerald,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Mode Toggle Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianBackground)
                    .border(1.dp, BorderSlate, CircleShape)
                    .padding(4.dp)
            ) {
                ModeToggleChip(
                    label = "Stopwatch",
                    selected = isStopwatch,
                    enabled = !timer.isRunning,
                    onClick = { onSetTimerMode(true, customMinutes) },
                    modifier = Modifier.testTag("mode_stopwatch")
                )
                ModeToggleChip(
                    label = "Timer (${customMinutes}m)",
                    selected = !isStopwatch,
                    enabled = !timer.isRunning,
                    onClick = { onSetTimerMode(false, customMinutes) },
                    modifier = Modifier.testTag("mode_timer")
                )
            }

            if (!isStopwatch && !timer.isRunning) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onSetTimerMode(false, (customMinutes - 5).coerceAtLeast(10)) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease minutes", tint = TextSecondary)
                    }
                    IconButton(onClick = { onSetTimerMode(false, (customMinutes + 5).coerceAtMost(180)) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase minutes", tint = RoyalGold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Circular Focus Dial
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            val sweepProgress by animateFloatAsState(
                targetValue = timer.blockProgressFraction,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "dial_sweep"
            )
            Canvas(modifier = Modifier.size(176.dp)) {
                val strokeWidth = 10.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = ElevatedNavy,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(ElectricEmerald, RoyalGold, AntiqueGold, ElectricEmerald)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * sweepProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = DateUtils.formatMmSs(timer.displaySeconds),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                    color = if (timer.isRunning && !timer.isPaused) ElectricEmerald else TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                val comboProgress = timer.continuousSecondsWithoutPause / 60
                Text(
                    text = if (timer.isRunning) {
                        if (timer.isPaused) "PAUSED • Zero-Pause reset"
                        else "Zero-Pause Combo: ${comboProgress}m / 30m"
                    } else {
                        "Floating Bubble & Lock Active on Start"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (timer.isPaused) CrimsonAlert else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!timer.isRunning) {
                Button(
                    onClick = onStartTimer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricEmerald,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_study_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("START FOCUS SESSION", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { if (timer.isPaused) onResumeTimer() else onPauseTimer() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timer.isPaused) ElectricEmerald else RoyalGold,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("pause_resume_button")
                ) {
                    Icon(
                        imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (timer.isPaused) "RESUME" else "PAUSE", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onStopTimer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("stop_study_button")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, tint = CrimsonAlert)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("END SESSION", color = CrimsonAlert, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModeToggleChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) RoyalGold else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ObsidianBackground else TextSecondary
        )
    }
}

@Composable
private fun EntertainmentGateButton(
    name: String,
    rate: String,
    spendableCoins: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locked = spendableCoins <= 0
    val accent = if (locked) CrimsonAlert else RoyalGold
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            contentDescription = name,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                text = if (locked) "Locked (0 Coins)" else rate,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}
