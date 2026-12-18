package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.OathHistoryEntity
import com.example.domain.DateUtils
import com.example.domain.PoliticalRank
import com.example.ui.SankalpUiState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GlassmorphicCard
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CabinetScreen(
    uiState: SankalpUiState,
    modifier: Modifier = Modifier
) {
    val currentRank = uiState.currentRank
    val ministryPowers = PoliticalRank.entries.filter { it.levelOrdinal >= PoliticalRank.DEFENCE_MINISTER.levelOrdinal }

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
                    text = "REPUBLIC OF DISCIPLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Cabinet & Rank",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
            }
        }

        // Blind Progression: ONLY show "Very Close" alert when 1-3 coins away. NEVER show target coin numbers or progress bar!
        if (uiState.isVeryCloseToPromotion) {
            item {
                GlassmorphicCard(
                    glowActive = true,
                    glowColor = RoyalGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Oath Alert",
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

        // Metallic Digital Political ID Card
        item {
            PoliticalIdCard(
                rank = currentRank,
                semesterCoins = uiState.wallet.semesterJarCoins,
                streakShields = uiState.wallet.streakShields,
                presidentialVetoes = uiState.wallet.presidentialVetoes
            )
        }

        // Supreme Leader Permanent Hall of Fame Certificate
        if (currentRank == PoliticalRank.SUPREME_LEADER) {
            item {
                GlassmorphicCard(
                    glowActive = true,
                    glowColor = RoyalGold,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MilitaryTech,
                            contentDescription = "Hall of Fame",
                            tint = RoyalGold,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "PERMANENT HALL OF FAME CERTIFICATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Supreme Leader of Academic Discipline",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Highest constitutional rank achieved with ${uiState.wallet.semesterJarCoins} Semester Jar coins.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Ministry Powers Section (No coin numbers shown!)
        item {
            Text(
                text = "Cabinet Ministry Powers",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        items(ministryPowers, key = { it.levelOrdinal }) { rank ->
            val unlocked = currentRank.levelOrdinal >= rank.levelOrdinal
            GlassmorphicCard(
                glowActive = unlocked,
                glowColor = if (unlocked) RoyalGold else BorderSlate,
                contentPadding = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (unlocked) RoyalGold.copy(alpha = 0.16f) else ElevatedNavy
                            )
                            .border(
                                1.dp,
                                if (unlocked) RoyalGold else BorderSlate,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.Verified else Icons.Rounded.Lock,
                            contentDescription = if (unlocked) "Unlocked" else "Locked",
                            tint = if (unlocked) RoyalGold else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rank.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (unlocked) RoyalGold else TextSecondary
                            )
                            Text(
                                text = if (unlocked) "ACTIVE" else "CLASSIFIED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) ElectricEmerald else TextMuted
                            )
                        }
                        Text(
                            text = rank.ministryPerkTitle ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (unlocked) TextPrimary else TextSecondary
                        )
                        Text(
                            text = rank.ministryPerkDescription ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Oath History Timeline
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.HistoryEdu,
                    contentDescription = "Oath History",
                    tint = RoyalGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Shapath Grahan (Oath History)",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        }

        if (uiState.oathHistory.isEmpty()) {
            item {
                GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No Oath Ceremonies yet. Keep earning study coins in silence—your first hidden promotion awaits!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(uiState.oathHistory, key = { it.id }) { oath ->
                OathHistoryCard(oath = oath)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PoliticalIdCard(
    rank: PoliticalRank,
    semesterCoins: Int,
    streakShields: Int,
    presidentialVetoes: Int
) {
    val metallicBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1A233A),
            Color(0xFF0E1424),
            Color(0xFF231D10),
            Color(0xFF131B2E)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(metallicBrush)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(RoyalGold, AntiqueGold, BorderSlate, RoyalGold)),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(18.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OFFICIAL CABINET CREDENTIAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = AntiqueGold,
                        letterSpacing = 1.3.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = rank.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = RoyalGold
                    )
                    Text(
                        text = "Tier ${rank.levelOrdinal + 1} of 10 • Secret Thresholds Active",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Image(
                    painter = painterResource(id = R.drawable.img_cabinet_crest_1797516758717),
                    contentDescription = "Cabinet Crest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, RoyalGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBackground.copy(alpha = 0.65f))
                    .border(1.dp, BorderSlate, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SEMESTER JAR", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text(
                        text = "$semesterCoins Coins",
                        style = TabularNumberStyle.copy(fontSize = 18.sp, color = RoyalGold)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Shield, contentDescription = "Shields", tint = ElectricEmerald, modifier = Modifier.size(18.dp))
                        Text(
                            text = "$streakShields",
                            style = TabularNumberStyle.copy(fontSize = 13.sp, color = TextPrimary)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Gavel, contentDescription = "Vetoes", tint = RoyalGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "$presidentialVetoes",
                            style = TabularNumberStyle.copy(fontSize = 13.sp, color = TextPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OathHistoryCard(oath: OathHistoryEntity) {
    GlassmorphicCard(
        contentPadding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sworn in as ${oath.rankTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalGold
                )
                Text(
                    text = "Perk: ${oath.perkUnlocked}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = DateUtils.formatDate(oath.achievedAtMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = "${oath.semesterCoinsAtPromotion} Jar Coins",
                    style = TabularNumberStyle.copy(fontSize = 12.sp, color = ElectricEmerald)
                )
            }
        }
    }
}
