package com.mindfulpace.app.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mindfulpace.app.di.AppContainer
import com.mindfulpace.app.notifications.NotificationChannels
import com.mindfulpace.app.ui.history.HistoryScreen
import com.mindfulpace.app.ui.history.HistoryViewModel
import com.mindfulpace.app.ui.settings.SettingsScreen
import com.mindfulpace.app.ui.settings.SettingsViewModel
import com.mindfulpace.app.ui.timer.TimerScreen
import com.mindfulpace.app.ui.timer.TimerViewModel
import com.mindfulpace.app.ui.today.TodayScreen
import com.mindfulpace.app.ui.today.TodayViewModel
import java.time.LocalDate

data class DeepLinkRequest(
    val id: Long = System.nanoTime(),
    val targetTab: String? = null,
    val openHungerHour: Int? = null
)

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", "Today", Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
    TIMER("timer", "Timer", Icons.Rounded.Timer, Icons.Outlined.Timer),
    HISTORY("history", "History", Icons.Rounded.History, Icons.Outlined.History)
}

private const val ROUTE_SETTINGS = "settings"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MindfulPaceApp(
    container: AppContainer,
    deepLinkRequest: DeepLinkRequest?,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val todayViewModel: TodayViewModel = viewModel(
        factory = TodayViewModel.Factory(container.repository)
    )
    val timerViewModel: TimerViewModel = viewModel(
        factory = TimerViewModel.Factory(container.repository, container.mealTimerController)
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.Factory(container.repository)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(context, container.repository)
    )

    val todayUiState by todayViewModel.uiState.collectAsStateWithLifecycle()
    val timerUiState by timerViewModel.uiState.collectAsStateWithLifecycle()
    val historyUiState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationChannels.hasPostPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (!granted) {
            todayViewModel.dismissNotificationBanner()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            settingsViewModel.exportBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            settingsViewModel.importBackup(uri)
        }
    }

    val timerSoundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri != null) {
                settingsViewModel.setTimerSoundUri(pickedUri.toString())
            }
        }
    }

    // Handle snackbar messages from Timer & Settings
    LaunchedEffect(timerUiState.statusMessage) {
        val msg = timerUiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        timerViewModel.consumeStatusMessage()
    }

    LaunchedEffect(settingsUiState.statusMessage) {
        val msg = settingsUiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        settingsViewModel.consumeStatusMessage()
    }

    // Handle deep links from Hunger Check-In or Timer ongoing notifications
    LaunchedEffect(deepLinkRequest?.id) {
        val request = deepLinkRequest ?: return@LaunchedEffect
        val destinationRoute = when (request.targetTab) {
            MainTab.TIMER.route -> MainTab.TIMER.route
            MainTab.HISTORY.route -> MainTab.HISTORY.route
            else -> MainTab.TODAY.route
        }
        navController.navigate(destinationRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
        if (request.openHungerHour != null) {
            todayViewModel.openTodayForHungerCheckIn(request.openHungerHour)
        }
        onDeepLinkConsumed()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isSettingsRoute = currentRoute == ROUTE_SETTINGS

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (!isSettingsRoute) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "MindfulPace",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { navController.navigate(ROUTE_SETTINGS) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            if (!isSettingsRoute) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isSettingsRoute) androidx.compose.foundation.layout.PaddingValues(0.dp) else innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = MainTab.TODAY.route
            ) {
                composable(MainTab.TODAY.route) {
                    TodayScreen(
                        uiState = todayUiState,
                        showNotificationPermissionBanner = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onDismissNotificationBanner = todayViewModel::dismissNotificationBanner,
                        onPreviousDay = todayViewModel::goToPreviousDay,
                        onNextDay = todayViewModel::goToNextDay,
                        onGoToToday = todayViewModel::goToToday,
                        onStartMealClick = { navigateToTab(MainTab.TIMER.route) },
                        onOpenHungerSheet = todayViewModel::openHungerSheet,
                        onDismissHungerSheet = todayViewModel::dismissHungerSheet,
                        onSelectHungerRating = todayViewModel::logHunger,
                        onClearHungerRating = todayViewModel::clearHunger,
                        onAddWater = todayViewModel::addWater,
                        onUndoWater = todayViewModel::undoLastWater,
                        onDeleteMeal = todayViewModel::deleteMeal
                    )
                }

                composable(MainTab.TIMER.route) {
                    TimerScreen(
                        uiState = timerUiState,
                        onStartMeal = timerViewModel::startMeal,
                        onTogglePauseResume = timerViewModel::togglePauseResume,
                        onSkipPhase = timerViewModel::skipPhase,
                        onContinueToFinal = timerViewModel::continueToFinalPhase,
                        onEndMealSatisfied = timerViewModel::endMealSatisfied,
                        onReset = timerViewModel::resetTimer,
                        onToggleMuteChime = timerViewModel::toggleMuteChime,
                        onSelectEndHunger = timerViewModel::selectEndHunger,
                        onToggleTag = timerViewModel::toggleTag,
                        onSaveMeal = timerViewModel::saveMeal,
                        onDismissPostMealSheet = timerViewModel::dismissPostMealSheetWithoutSaving
                    )
                }

                composable(MainTab.HISTORY.route) {
                    HistoryScreen(uiState = historyUiState)
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        uiState = settingsUiState,
                        onNavigateBack = { navController.popBackStack() },
                        onWaterGoalChange = settingsViewModel::updateWaterGoal,
                        onCheckInStartHourChange = settingsViewModel::updateCheckInStartHour,
                        onCheckInEndHourChange = settingsViewModel::updateCheckInEndHour,
                        onPhase1MinutesChange = settingsViewModel::updatePhase1Minutes,
                        onPauseMinutesChange = settingsViewModel::updatePauseMinutes,
                        onPhase3MinutesChange = settingsViewModel::updatePhase3Minutes,
                        onHourlyHungerNotificationsChange = settingsViewModel::setHourlyHungerNotifications,
                        onHydrationPaceNotificationsChange = settingsViewModel::setHydrationPaceNotifications,
                        onTimerChimeChange = settingsViewModel::setTimerChimeEnabled,
                        onPickTimerSoundClick = {
                            settingsViewModel.stopPreviewSound()
                            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                            val existingUri = settingsUiState.settings.timerSoundUri
                                ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                ?: defaultUri
                            val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Meal Timer Notification Sound")
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                if (defaultUri != null) {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultUri)
                                }
                                if (existingUri != null) {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                }
                            }
                            runCatching {
                                timerSoundPickerLauncher.launch(pickerIntent)
                            }.onFailure {
                                settingsViewModel.notifySoundPickerUnavailable()
                            }
                        },
                        onResetTimerSoundClick = settingsViewModel::resetTimerSoundToBuiltIn,
                        onTestChimeClick = settingsViewModel::testChime,
                        onStopSoundPreview = settingsViewModel::stopPreviewSound,
                        onHapticFeedbackChange = settingsViewModel::setHapticFeedbackEnabled,
                        onThemeModeChange = settingsViewModel::setThemeMode,
                        onExportBackupClick = {
                            val filename = "mindfulpace-backup-${LocalDate.now()}.json"
                            exportBackupLauncher.launch(filename)
                        },
                        onImportBackupClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                }
            }
        }
    }
}
