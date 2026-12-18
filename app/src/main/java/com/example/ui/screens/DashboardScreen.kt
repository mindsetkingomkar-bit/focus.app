package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.HeatmapDay
import com.example.ui.HeatmapTier
import com.example.ui.SankalpUiState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GlassmorphicCard
import com.example.ui.theme.LightEmerald
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

@Composable
fun DashboardScreen(
    uiState: SankalpUiState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "ANALYTICS & VAULT",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Semester Dashboard",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
            }
        }

        // Top KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "Study Today",
                    value = "${uiState.todaySummary.studyMinutes}m",
                    icon = Icons.Rounded.Schedule,
                    accent = ElectricEmerald,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Earned Today",
                    value = "+${uiState.todaySummary.coinsEarned}",
                    icon = Icons.Rounded.MonetizationOn,
                    accent = RoyalGold,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Spendable",
                    value = "${uiState.wallet.spendableCoins}",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accent = if (uiState.wallet.spendableCoins <= 0) CrimsonAlert else LightEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Animated Semester Jar (Permanent Vault - NO rank progress bar)
        item {
            SemesterJarCard(
                semesterCoins = uiState.wallet.semesterJarCoins,
                rankTitle = uiState.currentRank.title
            )
        }

        // Dual Streak Calendar Heatmap (35 Days)
        item {
            DualStreakHeatmapCard(days = uiState.heatmapDays)
        }

        // Distraction Insights (IG vs YT bar comparison + screen time saved)
        item {
            DistractionInsightsCard(
                instagramCoins = uiState.totalInstagramCoins,
                youtubeCoins = uiState.totalYoutubeCoins,
                totalStudyMinutes = uiState.totalStudyMinutesAllTime
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassmorphicCard(
        contentPadding = 12.dp,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = TabularNumberStyle.copy(fontSize = 22.sp, color = TextPrimary)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun SemesterJarCard(
    semesterCoins: Int,
    rankTitle: String
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jar_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    // Visual fill relative to 750 semester goal (permanent vault visual only, NOT a rank threshold)
    val fillFraction = (semesterCoins / 750f).coerceIn(0.06f, 1f)

    GlassmorphicCard(
        glowActive = semesterCoins > 0,
        glowColor = RoyalGold,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Animated Liquid / Gold Coin-Fill Jar
            Box(
                modifier = Modifier
                    .size(width = 110.dp, height = 148.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val neckWidth = w * 0.54f
                    val neckLeft = (w - neckWidth) / 2f
                    val bodyTop = h * 0.14f

                    // Clip jar body
                    val jarRect = Size(w - 12.dp.toPx(), h - bodyTop - 6.dp.toPx())
                    val jarLeft = 6.dp.toPx()

                    // Liquid fill height
                    val liquidHeight = jarRect.height * fillFraction
                    val liquidTop = bodyTop + (jarRect.height - liquidHeight)

                    val wavePath = Path().apply {
                        moveTo(jarLeft, h - 6.dp.toPx())
                        lineTo(jarLeft, liquidTop)
                        val steps = 20
                        for (i in 0..steps) {
                            val x = jarLeft + (jarRect.width * i / steps)
                            val yOffset = sin(wavePhase + i * 0.45f) * 3.5.dp.toPx()
                            lineTo(x, (liquidTop + yOffset).coerceIn(bodyTop, h - 8.dp.toPx()))
                        }
                        lineTo(jarLeft + jarRect.width, h - 6.dp.toPx())
                        close()
                    }

                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(RoyalGold, AntiqueGold, Color(0xFF9C7818))
                        )
                    )

                    // Jar Glass Outline
                    drawRoundRect(
                        color = AntiqueGold.copy(alpha = 0.8f),
                        topLeft = Offset(jarLeft, bodyTop),
                        size = jarRect,
                        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Jar Lid
                    drawRoundRect(
                        color = BorderSlate,
                        topLeft = Offset(neckLeft, 4.dp.toPx()),
                        size = Size(neckWidth, bodyTop - 4.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }

                Text(
                    text = "$semesterCoins",
                    style = TabularNumberStyle.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ObsidianBackground.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Semester Jar (Vault)",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$semesterCoins Lifetime Coins",
                    style = TabularNumberStyle.copy(fontSize = 22.sp, color = TextPrimary)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Permanent Vault • Coins here NEVER decrease. Current Rank: $rankTitle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun DualStreakHeatmapCard(days: List<HeatmapDay>) {
    val survivalCount = days.count { it.tier == HeatmapTier.SURVIVAL }
    val powerCount = days.count { it.tier == HeatmapTier.POWER }

    GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Streaks",
                    tint = ElectricEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Dual Streak Heatmap (35 Days)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Legend
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(color = LightEmerald, borderColor = null, label = "Survival ($survivalCount)")
            LegendItem(color = DeepEmerald, borderColor = RoyalGold, label = "Power 5+ Coins ($powerCount)")
        }
        Spacer(modifier = Modifier.height(12.dp))

        // 5 rows x 7 columns grid
        val rows = days.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    week.forEach { day ->
                        val bgColor = when (day.tier) {
                            HeatmapTier.POWER -> DeepEmerald
                            HeatmapTier.SURVIVAL -> LightEmerald.copy(alpha = 0.78f)
                            HeatmapTier.NONE -> ElevatedNavy
                        }
                        val borderMod = if (day.tier == HeatmapTier.POWER) {
                            Modifier.border(1.5.dp, RoyalGold, RoundedCornerShape(8.dp))
                        } else {
                            Modifier.border(1.dp, BorderSlate.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bgColor)
                                .then(borderMod),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.dayNumberLabel,
                                style = TabularNumberStyle.copy(
                                    fontSize = 11.sp,
                                    color = if (day.tier == HeatmapTier.NONE) TextSecondary else ObsidianBackground
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, borderColor: Color?, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .then(
                    if (borderColor != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(3.dp))
                    else Modifier
                )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun DistractionInsightsCard(
    instagramCoins: Int,
    youtubeCoins: Int,
    totalStudyMinutes: Int
) {
    val maxCoins = maxOf(instagramCoins, youtubeCoins, 1)
    val igMins = instagramCoins * 5
    val ytMins = youtubeCoins * 10
    val screenTimeSavedMins = (totalStudyMinutes * 1.4f).toInt()

    GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.BarChart,
                contentDescription = "Distraction Analytics",
                tint = RoyalGold,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Distraction Insights",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(14.dp))

        InsightBarRow(
            label = "Instagram Passes (5m/coin)",
            coins = instagramCoins,
            minutesText = "${igMins}m used",
            fraction = instagramCoins.toFloat() / maxCoins.toFloat(),
            barColor = Color(0xFFE1306C)
        )
        Spacer(modifier = Modifier.height(12.dp))
        InsightBarRow(
            label = "YouTube Passes (10m/coin)",
            coins = youtubeCoins,
            minutesText = "${ytMins}m used",
            fraction = youtubeCoins.toFloat() / maxCoins.toFloat(),
            barColor = CrimsonAlert
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ElectricEmerald.copy(alpha = 0.12f))
                .border(1.dp, ElectricEmerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Estimated Screen Time Saved",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = "${screenTimeSavedMins} mins",
                style = TabularNumberStyle.copy(fontSize = 16.sp, color = ElectricEmerald)
            )
        }
    }
}

@Composable
private fun InsightBarRow(
    label: String,
    coins: Int,
    minutesText: String,
    fraction: Float,
    barColor: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                text = "$coins coins ($minutesText)",
                style = TabularNumberStyle.copy(fontSize = 12.sp, color = TextSecondary)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(ElevatedNavy)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}
