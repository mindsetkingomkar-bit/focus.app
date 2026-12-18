package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.PoliticalRank
import com.example.ui.MainViewModel
import com.example.ui.screens.CabinetScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.HonestyCheckInDialog
import com.example.ui.screens.NoConfidenceDialog
import com.example.ui.screens.PermissionsOnboardingDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShapathGrahanModal
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SankalpFocusTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

sealed class NavTab(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Focus : NavTab("focus", R.string.nav_focus, Icons.Rounded.Timer, Icons.Outlined.Timer)
    data object Dashboard : NavTab("dashboard", R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard)
    data object Cabinet : NavTab("cabinet", R.string.nav_cabinet, Icons.Rounded.AccountBalance, Icons.Outlined.AccountBalance)
    data object Settings : NavTab("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)

    companion object {
        val all = listOf(Focus, Dashboard, Cabinet, Settings)
    }
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SankalpFocusRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun SankalpFocusRoot(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showManualHonesty by viewModel.showHonestyManualDialog.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                viewModel.refreshInstalledApps()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.transientMessage) {
        val msg = uiState.transientMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    val supremeAccent = uiState.currentRank == PoliticalRank.SUPREME_LEADER &&
        uiState.preferences.supremeLeaderNeonThemeEnabled

    SankalpFocusTheme(supremeLeaderAccent = supremeAccent) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: NavTab.Focus.route

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground),
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = ObsidianSurface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    NavTab.all.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val label = stringResource(id = tab.labelResId)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(text = label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ObsidianBackground,
                                selectedTextColor = RoyalGold,
                                indicatorColor = RoyalGold,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("tab_${tab.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = NavTab.Focus.route,
                    enterTransition = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) },
                    exitTransition = { fadeOut(spring(stiffness = Spring.StiffnessMediumLow)) }
                ) {
                    composable(NavTab.Focus.route) {
                        FocusScreen(
                            uiState = uiState,
                            onStartTimer = viewModel::startStudyTimer,
                            onPauseTimer = viewModel::pauseStudyTimer,
                            onResumeTimer = viewModel::resumeStudyTimer,
                            onStopTimer = viewModel::stopStudyTimer,
                            onSetTimerMode = viewModel::setTimerMode,
                            onIncrementBoxA = viewModel::incrementBoxATarget,
                            onDecrementBoxA = viewModel::decrementBoxATarget,
                            onCompleteHabit = viewModel::completeHabit,
                            onAddHabit = viewModel::addHabit,
                            onDeleteHabit = viewModel::deleteHabit,
                            onActivatePmBooster = viewModel::activatePmDoubleCoinHour,
                            onUnlockAndLaunchApp = viewModel::unlockAndLaunchApp,
                            onOpenHonestyCheck = viewModel::openManualHonestyCheck,
                            onOpenPermissions = {
                                navController.navigate(NavTab.Settings.route)
                            }
                        )
                    }
                    composable(NavTab.Dashboard.route) {
                        DashboardScreen(uiState = uiState)
                    }
                    composable(NavTab.Cabinet.route) {
                        CabinetScreen(uiState = uiState)
                    }
                    composable(NavTab.Settings.route) {
                        SettingsScreen(
                            uiState = uiState,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onToggleWhitelist = viewModel::toggleWhitelistApp,
                            onSaveAppsScriptUrl = viewModel::saveAppsScriptUrl,
                            onBackupNow = viewModel::backupNow,
                            onRestoreFromDrive = viewModel::restoreFromDrive,
                            onToggleSupremeNeon = viewModel::setSupremeLeaderNeonEnabled
                        )
                    }
                }
            }
        }

        // First-launch Permissions Onboarding Dialog
        if (!uiState.preferences.onboardingDismissed && !uiState.permissionStatus.allGranted) {
            PermissionsOnboardingDialog(
                onGoToSettings = {
                    viewModel.dismissOnboarding()
                    navController.navigate(NavTab.Settings.route)
                },
                onDismiss = viewModel::dismissOnboarding
            )
        }

        // Shapath Grahan (Oath Ceremony) Full-Screen Celebration Modal
        uiState.pendingPromotion?.let { promotion ->
            ShapathGrahanModal(
                promotion = promotion,
                onDismiss = viewModel::dismissPromotionModal
            )
        }

        // 9:30 PM Honesty Check-In Dialog (automatic or manual trigger)
        if (uiState.preferences.pendingHonestyCheck || showManualHonesty) {
            HonestyCheckInDialog(
                onAcceptBadHabitPenalty = { viewModel.submitHonestyCheck(hadBadHabit = true) },
                onDeclareCleanDay = { viewModel.submitHonestyCheck(hadBadHabit = false) },
                onDismiss = viewModel::dismissManualHonestyCheck
            )
        }

        // No-Confidence Motion Warning / Demotion Dialog
        if (uiState.preferences.noConfidenceWarningLevel > 0) {
            NoConfidenceDialog(
                warningLevel = uiState.preferences.noConfidenceWarningLevel,
                rankTitle = uiState.currentRank.title,
                onDismiss = viewModel::dismissNoConfidenceWarning
            )
        }
    }
}
