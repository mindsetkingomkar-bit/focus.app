package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.PoliticalRank
import com.example.service.InstalledAppItem
import com.example.service.PermissionHelper
import com.example.ui.SankalpUiState
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.GlassmorphicCard
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    uiState: SankalpUiState,
    onRequestNotificationPermission: () -> Unit,
    onToggleWhitelist: (InstalledAppItem, Boolean) -> Unit,
    onSaveAppsScriptUrl: (String) -> Unit,
    onBackupNow: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onToggleSupremeNeon: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf(uiState.preferences.appsScriptUrl) }
    var appSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(uiState.preferences.appsScriptUrl) {
        urlInput = uiState.preferences.appsScriptUrl
    }

    val whitelistedSet = remember(uiState.whitelistedApps) {
        uiState.whitelistedApps.map { it.packageName }.toSet()
    }

    val filteredApps = remember(uiState.installedApps, appSearchQuery, whitelistedSet) {
        uiState.installedApps
            .filter {
                appSearchQuery.isBlank() ||
                    it.appName.contains(appSearchQuery, ignoreCase = true) ||
                    it.packageName.contains(appSearchQuery, ignoreCase = true)
            }
            .sortedByDescending { it.packageName in whitelistedSet }
            .take(30)
    }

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
                    text = "SYSTEM & CLOUD",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Settings & Shield",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
            }
        }

        // Supreme Leader Theme Toggle (if unlocked)
        if (uiState.currentRank == PoliticalRank.SUPREME_LEADER) {
            item {
                GlassmorphicCard(glowActive = true, glowColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Supreme Leader Neon Gold UI", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Exclusive rank-10 obsidian & neon gold accent", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        Switch(
                            checked = uiState.preferences.supremeLeaderNeonThemeEnabled,
                            onCheckedChange = onToggleSupremeNeon,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBackground, checkedTrackColor = RoyalGold)
                        )
                    }
                }
            }
        }

        // PERMISSIONS WIZARD
        item {
            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Permissions Onboarding Wizard",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Grant all 5 Android permissions for unbreakable study locks & floating bubble.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow(
                    title = "Display Over Other Apps",
                    subtitle = "Floating study pill & zero-coin lock overlay",
                    granted = uiState.permissionStatus.overlayGranted,
                    icon = Icons.Rounded.Visibility,
                    onGrantClick = { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) },
                    testTag = "perm_overlay_button"
                )
                PermissionRow(
                    title = "Usage Access Telemetry",
                    subtitle = "Detects late-night phone penalties (11:30 PM - 6 AM)",
                    granted = uiState.permissionStatus.usageStatsGranted,
                    icon = Icons.Rounded.QueryStats,
                    onGrantClick = { context.startActivity(PermissionHelper.usageStatsSettingsIntent()) },
                    testTag = "perm_usage_button"
                )
                PermissionRow(
                    title = "Accessibility Blocker Service",
                    subtitle = "Coin-gates Instagram & YouTube + Anti-Bypass shield",
                    granted = uiState.permissionStatus.accessibilityGranted,
                    icon = Icons.Rounded.Security,
                    onGrantClick = { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) },
                    testTag = "perm_accessibility_button"
                )
                PermissionRow(
                    title = "Device Admin Protection",
                    subtitle = "Prevents impulsive uninstallation during focus locks",
                    granted = uiState.permissionStatus.deviceAdminGranted,
                    icon = Icons.Rounded.AdminPanelSettings,
                    onGrantClick = { context.startActivity(PermissionHelper.deviceAdminIntent(context)) },
                    testTag = "perm_admin_button"
                )
                PermissionRow(
                    title = "Post Notifications",
                    subtitle = "Live lock-screen timer & 9:30 PM honesty check alerts",
                    granted = uiState.permissionStatus.notificationsGranted,
                    icon = Icons.Rounded.NotificationsActive,
                    onGrantClick = onRequestNotificationPermission,
                    testTag = "perm_notifications_button"
                )
            }
        }

        // GOOGLE APPS SCRIPT CLOUD SYNC
        item {
            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Drive Cloud Sync (Apps Script)",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Last Sync: ${DateUtils.formatDateTime(uiState.preferences.lastSyncTimestampMs)} • ${uiState.preferences.lastSyncStatus}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricEmerald
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Apps Script Webhook URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveAppsScriptUrl(urlInput) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save URL", color = RoyalGold)
                    }
                    Button(
                        onClick = onBackupNow,
                        enabled = !uiState.isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBackground),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("backup_now_button")
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ObsidianBackground)
                        } else {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRestoreFromDrive,
                    enabled = !uiState.isSyncing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restore_drive_button")
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = ElectricEmerald, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore from Drive (habit_app)", color = ElectricEmerald)
                }
            }
        }

        // STUDY APPS WHITELIST PICKER
        item {
            GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Study Apps Whitelist (${whitelistedSet.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Whitelisted apps (PDF, Notes, Browser, YouTube lectures) stay unlocked while the study timer runs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = appSearchQuery,
                    onValueChange = { appSearchQuery = it },
                    label = { Text("Filter installed apps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(filteredApps, key = { it.packageName }) { appItem ->
            val checked = appItem.packageName in whitelistedSet
            GlassmorphicCard(
                contentPadding = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleWhitelist(appItem, !checked) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleWhitelist(appItem, it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = ElectricEmerald,
                            checkmarkColor = ObsidianBackground
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appItem.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = appItem.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    icon: ImageVector,
    onGrantClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (granted) ElectricEmerald else RoyalGold,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = ElectricEmerald,
                modifier = Modifier.size(26.dp)
            )
        } else {
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TextPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Text("Grant", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
