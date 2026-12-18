package com.omkar.sankalpfocus.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omkar.sankalpfocus.R
import com.omkar.sankalpfocus.data.repository.PromotionEvent
import com.omkar.sankalpfocus.ui.theme.AntiqueGold
import com.omkar.sankalpfocus.ui.theme.CrimsonAlert
import com.omkar.sankalpfocus.ui.theme.ElectricEmerald
import com.omkar.sankalpfocus.ui.theme.ElevatedNavy
import com.omkar.sankalpfocus.ui.theme.ObsidianBackground
import com.omkar.sankalpfocus.ui.theme.RoyalGold
import com.omkar.sankalpfocus.ui.theme.TextPrimary
import com.omkar.sankalpfocus.ui.theme.TextSecondary
import kotlin.random.Random

@Composable
fun ShapathGrahanModal(
    promotion: PromotionEvent,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    val fallProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fall_progress"
    )
    val particles = remember {
        List(42) {
            Triple(Random.nextFloat(), Random.nextFloat(), Random.nextInt(3))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF5090D16), Color(0xF51A1405), Color(0xF5090D16))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                particles.forEach { (xNorm, yOffset, colorIdx) ->
                    val y = ((yOffset + fallProgress) % 1f) * size.height
                    val x = xNorm * size.width
                    val c = when (colorIdx) {
                        0 -> RoyalGold
                        1 -> ElectricEmerald
                        else -> AntiqueGold
                    }
                    drawCircle(
                        color = c.copy(alpha = 0.85f),
                        radius = 5.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(ElevatedNavy.copy(alpha = 0.94f))
                    .border(2.dp, RoyalGold, RoundedCornerShape(28.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cabinet_crest_1797516758717),
                    contentDescription = "Shapath Grahan Crest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(2.dp, RoyalGold, RoundedCornerShape(22.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "SHAPATH GRAHAN",
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalGold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Oath Ceremony",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "You have been sworn in as\n${promotion.newRank.title}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = RoyalGold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = ElectricEmerald)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Unlocked: ${promotion.perkUnlocked}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricEmerald
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = promotion.newRank.ministryPerkDescription ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("ACCEPT MANDATE", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun HonestyCheckInDialog(
    onAcceptBadHabitPenalty: () -> Unit,
    onDeclareCleanDay: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedNavy,
        icon = {
            Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(32.dp))
        },
        title = {
            Text("9:30 PM Honesty Check-In", color = TextPrimary)
        },
        text = {
            Text(
                text = "Did any custom bad habits or impulse compromises occur today? Accepting honesty deducts -2 Spendable Coins to keep your integrity intact.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onDeclareCleanDay,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricEmerald, contentColor = ObsidianBackground)
            ) {
                Text("Clean Day (0 Penalty)")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onAcceptBadHabitPenalty) {
                Text("Yes, Deduct -2 Coins", color = CrimsonAlert)
            }
        }
    )
}

@Composable
fun NoConfidenceDialog(
    warningLevel: Int,
    rankTitle: String,
    onDismiss: () -> Unit
) {
    val isDemoted = warningLevel >= 2
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedNavy,
        icon = {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(32.dp))
        },
        title = {
            Text(
                text = if (isDemoted) "No-Confidence Motion Passed" else "No-Confidence Motion Warning",
                color = CrimsonAlert
            )
        },
        text = {
            Text(
                text = if (isDemoted) {
                    "3 consecutive zero-study days triggered a demotion. Current Post: $rankTitle. Earn 10 minutes of study today to rebuild momentum."
                } else {
                    "You have 2 consecutive zero-study days or -10 Wallet debt. Study at least 10 minutes today or face demotion tomorrow!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TextPrimary)
            ) {
                Text("Understood")
            }
        }
    )
}

@Composable
fun PermissionsOnboardingDialog(
    onGoToSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedNavy,
        icon = {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(32.dp))
        },
        title = {
            Text("Activate Focus Shield", color = TextPrimary)
        },
        text = {
            Text(
                text = "Sankalp Focus uses Floating Overlay, Usage Stats, Accessibility, Device Admin, and Notifications to enforce coin-gated app locks and track your floating study timer.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onGoToSettings,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBackground)
            ) {
                Text("Open Permissions Wizard")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Later", color = TextSecondary)
            }
        }
    )
}
