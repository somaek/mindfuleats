package com.mindfulpace.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindfulpace.app.domain.model.ThemeMode
import com.mindfulpace.app.domain.model.formatHourLong
import com.mindfulpace.app.ui.components.ZenCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onWaterGoalChange: (Int) -> Unit,
    onCheckInStartHourChange: (Int) -> Unit,
    onCheckInEndHourChange: (Int) -> Unit,
    onPhase1MinutesChange: (Int) -> Unit,
    onPauseMinutesChange: (Int) -> Unit,
    onPhase3MinutesChange: (Int) -> Unit,
    onHourlyHungerNotificationsChange: (Boolean) -> Unit,
    onHydrationPaceNotificationsChange: (Boolean) -> Unit,
    onTimerChimeChange: (Boolean) -> Unit,
    onPickTimerSoundClick: () -> Unit,
    onResetTimerSoundClick: () -> Unit,
    onTestChimeClick: () -> Unit,
    onStopSoundPreview: () -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings

    DisposableEffect(Unit) {
        onDispose { onStopSoundPreview() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hydration & Check-In Window
            item(key = "daily_rhythms") {
                ZenCard {
                    Text(
                        text = "Daily Rhythms",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    StepperSettingRow(
                        title = "Daily water goal",
                        valueLabel = "${settings.dailyWaterGoalOz} oz",
                        onDecrease = { onWaterGoalChange(settings.dailyWaterGoalOz - 8) },
                        onIncrease = { onWaterGoalChange(settings.dailyWaterGoalOz + 8) },
                        canDecrease = settings.dailyWaterGoalOz > 16,
                        canIncrease = settings.dailyWaterGoalOz < 200
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    StepperSettingRow(
                        title = "Check-in window start",
                        valueLabel = formatHourLong(settings.checkInStartHour),
                        onDecrease = { onCheckInStartHourChange(settings.checkInStartHour - 1) },
                        onIncrease = { onCheckInStartHourChange(settings.checkInStartHour + 1) },
                        canDecrease = settings.checkInStartHour > 5,
                        canIncrease = settings.checkInStartHour < settings.checkInEndHour - 1
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    StepperSettingRow(
                        title = "Check-in window end",
                        valueLabel = formatHourLong(settings.checkInEndHour),
                        onDecrease = { onCheckInEndHourChange(settings.checkInEndHour - 1) },
                        onIncrease = { onCheckInEndHourChange(settings.checkInEndHour + 1) },
                        canDecrease = settings.checkInEndHour > settings.checkInStartHour + 1,
                        canIncrease = settings.checkInEndHour < 23
                    )
                }
            }

            // 10-5-10 Timer Durations
            item(key = "timer_durations") {
                ZenCard {
                    Text(
                        text = "10-5-10 Timer Durations",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    StepperSettingRow(
                        title = "Phase 1 · Eat Slowly",
                        valueLabel = "${settings.phase1Minutes} min",
                        onDecrease = { onPhase1MinutesChange(settings.phase1Minutes - 1) },
                        onIncrease = { onPhase1MinutesChange(settings.phase1Minutes + 1) },
                        canDecrease = settings.phase1Minutes > 1,
                        canIncrease = settings.phase1Minutes < 45
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    StepperSettingRow(
                        title = "Phase 2 · Mindful Pause",
                        valueLabel = "${settings.pauseMinutes} min",
                        onDecrease = { onPauseMinutesChange(settings.pauseMinutes - 1) },
                        onIncrease = { onPauseMinutesChange(settings.pauseMinutes + 1) },
                        canDecrease = settings.pauseMinutes > 1,
                        canIncrease = settings.pauseMinutes < 30
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    StepperSettingRow(
                        title = "Phase 3 · Mindful Finish",
                        valueLabel = "${settings.phase3Minutes} min",
                        onDecrease = { onPhase3MinutesChange(settings.phase3Minutes - 1) },
                        onIncrease = { onPhase3MinutesChange(settings.phase3Minutes + 1) },
                        canDecrease = settings.phase3Minutes > 1,
                        canIncrease = settings.phase3Minutes < 45
                    )
                }
            }

            // Gentle Reminders & Feedback
            item(key = "reminders_and_sound") {
                ZenCard {
                    Text(
                        text = "Reminders & Sensory Cues",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    ToggleSettingRow(
                        title = "Hourly hunger notifications",
                        subtitle = "Quietly skipped if you already logged the hour",
                        checked = settings.hourlyHungerNotifications,
                        onCheckedChange = onHourlyHungerNotificationsChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    ToggleSettingRow(
                        title = "Hydration pace notifications",
                        subtitle = "Gentle nudge if more than 8 oz behind 8a–8p pace",
                        checked = settings.hydrationPaceNotifications,
                        onCheckedChange = onHydrationPaceNotificationsChange
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    ToggleSettingRow(
                        title = "Timer chime sound",
                        subtitle = "Gentle alert between 10-5-10 meal phases",
                        checked = settings.timerChimeEnabled,
                        onCheckedChange = onTimerChimeChange
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onPickTimerSoundClick),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notification sound",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = uiState.timerSoundLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Choose notification sound",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onTestChimeClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preview Sound")
                    }

                    if (settings.timerSoundUri != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = onResetTimerSoundClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Reset to Built-in Singing Bowl",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    ToggleSettingRow(
                        title = "Haptic feedback",
                        subtitle = "Gentle pulse on phase transitions",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onHapticFeedbackChange
                    )
                }
            }

            // Appearance Theme Selector
            item(key = "theme_selector") {
                ZenCard {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onThemeModeChange(mode) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (mode == ThemeMode.SYSTEM) "System" else mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Local Data Backup (SAF JSON Export / Import)
            item(key = "data_backup") {
                ZenCard {
                    Text(
                        text = "Offline Data Backup",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Everything stays 100% on your device. Export or restore your entire journal as a local JSON file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onExportBackupClick,
                            enabled = !uiState.isBackupBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Upload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }

                        OutlinedButton(
                            onClick = onImportBackupClick,
                            enabled = !uiState.isBackupBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }

            item(key = "settings_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StepperSettingRow(
    title: String,
    valueLabel: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    canDecrease: Boolean,
    canIncrease: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onDecrease,
                enabled = canDecrease,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $title")
            }
            FilledTonalIconButton(
                onClick = onIncrease,
                enabled = canIncrease,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $title")
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
