package com.mindfulpace.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mindfulpace.app.data.repository.MindfulPaceRepository
import com.mindfulpace.app.domain.model.ThemeMode
import com.mindfulpace.app.domain.model.UserSettings
import com.mindfulpace.app.notifications.ReminderScheduler
import com.mindfulpace.app.timer.TimerSoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val timerSoundLabel: String = TimerSoundPlayer.BUILT_IN_SOUND_LABEL,
    val isBackupBusy: Boolean = false,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val appContext: Context,
    private val repository: MindfulPaceRepository
) : ViewModel() {

    private val isBackupBusyFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val timerSoundLabelFlow = repository.settingsFlow
        .map { it.timerSoundUri }
        .distinctUntilChanged()
        .map { uri ->
            withContext(Dispatchers.IO) {
                TimerSoundPlayer.resolveSoundTitle(appContext, uri)
            }
        }

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.settingsFlow,
        timerSoundLabelFlow,
        isBackupBusyFlow,
        statusMessageFlow
    ) { settings, soundLabel, busy, message ->
        SettingsUiState(
            settings = settings,
            timerSoundLabel = soundLabel,
            isBackupBusy = busy,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun updateWaterGoal(goalOz: Int) {
        updateAndReschedule(reschedule = false) {
            it.copy(dailyWaterGoalOz = goalOz.coerceIn(16, 200))
        }
    }

    fun updateCheckInStartHour(hour: Int) {
        updateAndReschedule(reschedule = true) { current ->
            val clampedStart = hour.coerceIn(5, 21)
            val adjustedEnd = current.checkInEndHour.coerceAtLeast(clampedStart + 1).coerceAtMost(23)
            current.copy(checkInStartHour = clampedStart, checkInEndHour = adjustedEnd)
        }
    }

    fun updateCheckInEndHour(hour: Int) {
        updateAndReschedule(reschedule = true) { current ->
            val clampedEnd = hour.coerceIn(6, 23)
            val adjustedStart = current.checkInStartHour.coerceAtMost(clampedEnd - 1).coerceAtLeast(5)
            current.copy(checkInStartHour = adjustedStart, checkInEndHour = clampedEnd)
        }
    }

    fun updatePhase1Minutes(minutes: Int) {
        updateAndReschedule(reschedule = false) {
            it.copy(phase1Minutes = minutes.coerceIn(1, 45))
        }
    }

    fun updatePauseMinutes(minutes: Int) {
        updateAndReschedule(reschedule = false) {
            it.copy(pauseMinutes = minutes.coerceIn(1, 30))
        }
    }

    fun updatePhase3Minutes(minutes: Int) {
        updateAndReschedule(reschedule = false) {
            it.copy(phase3Minutes = minutes.coerceIn(1, 45))
        }
    }

    fun setHourlyHungerNotifications(enabled: Boolean) {
        updateAndReschedule(reschedule = true) {
            it.copy(hourlyHungerNotifications = enabled)
        }
    }

    fun setHydrationPaceNotifications(enabled: Boolean) {
        updateAndReschedule(reschedule = true) {
            it.copy(hydrationPaceNotifications = enabled)
        }
    }

    fun setTimerChimeEnabled(enabled: Boolean) {
        updateAndReschedule(reschedule = false) {
            it.copy(timerChimeEnabled = enabled)
        }
    }

    fun testChime() {
        viewModelScope.launch {
            val soundUri = repository.getSettings().timerSoundUri
            TimerSoundPlayer.playTimerSound(
                context = appContext,
                soundUriString = soundUri,
                isCompletion = false
            )
        }
    }

    fun setTimerSoundUri(uriString: String?) {
        val sanitized = uriString?.takeIf { it.isNotBlank() }
        updateAndReschedule(reschedule = false) {
            it.copy(
                timerSoundUri = sanitized,
                timerChimeEnabled = if (sanitized != null) true else it.timerChimeEnabled
            )
        }
    }

    fun resetTimerSoundToBuiltIn() {
        stopPreviewSound()
        updateAndReschedule(reschedule = false) {
            it.copy(timerSoundUri = null)
        }
    }

    fun notifySoundPickerUnavailable() {
        statusMessageFlow.value = "No system notification sound picker is available on this device"
    }

    fun stopPreviewSound() {
        TimerSoundPlayer.stopAll()
    }

    override fun onCleared() {
        TimerSoundPlayer.stopAll()
        super.onCleared()
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        updateAndReschedule(reschedule = false) {
            it.copy(hapticFeedbackEnabled = enabled)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        updateAndReschedule(reschedule = false) {
            it.copy(themeMode = themeMode)
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            isBackupBusyFlow.value = true
            val result = repository.exportBackupToUri(uri)
            isBackupBusyFlow.value = false
            statusMessageFlow.value = result.fold(
                onSuccess = { "Backup exported safely to JSON" },
                onFailure = { "Could not export backup: ${it.localizedMessage ?: "unexpected error"}" }
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            isBackupBusyFlow.value = true
            val result = repository.importBackupFromUri(uri)
            isBackupBusyFlow.value = false
            statusMessageFlow.value = result.fold(
                onSuccess = { summary ->
                    val settings = repository.getSettings()
                    ReminderScheduler.scheduleNext(appContext, settings)
                    "Restored ${summary.mealsCount} meals, ${summary.hungerEntriesCount} check-ins, and ${summary.waterLogsCount} water logs"
                },
                onFailure = { "Could not import backup: ${it.localizedMessage ?: "invalid JSON file"}" }
            )
        }
    }

    fun consumeStatusMessage() {
        statusMessageFlow.value = null
    }

    private fun updateAndReschedule(
        reschedule: Boolean,
        transform: (UserSettings) -> UserSettings
    ) {
        viewModelScope.launch {
            repository.updateSettings(transform)
            if (reschedule) {
                val updated = repository.getSettings()
                ReminderScheduler.scheduleNext(appContext, updated)
            }
        }
    }

    class Factory(
        private val appContext: Context,
        private val repository: MindfulPaceRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(appContext.applicationContext, repository) as T
        }
    }
}
