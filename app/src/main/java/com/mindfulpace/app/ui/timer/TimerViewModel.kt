package com.mindfulpace.app.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mindfulpace.app.data.repository.MindfulPaceRepository
import com.mindfulpace.app.domain.model.UserSettings
import com.mindfulpace.app.timer.MealTimerController
import com.mindfulpace.app.timer.MealTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

data class TimerUiState(
    val timerState: MealTimerState = MealTimerState(),
    val settings: UserSettings = UserSettings(),
    val selectedEndHunger: Int? = null,
    val selectedTags: Set<String> = emptySet(),
    val statusMessage: String? = null
)

class TimerViewModel(
    private val repository: MindfulPaceRepository,
    private val timerController: MealTimerController
) : ViewModel() {

    private val selectedEndHungerFlow = MutableStateFlow<Int?>(null)
    private val selectedTagsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TimerUiState> = combine(
        timerController.state,
        repository.settingsFlow,
        selectedEndHungerFlow,
        selectedTagsFlow,
        statusMessageFlow
    ) { timerState, settings, endHunger, tags, statusMessage ->
        TimerUiState(
            timerState = timerState,
            settings = settings,
            selectedEndHunger = endHunger,
            selectedTags = tags,
            statusMessage = statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TimerUiState()
    )

    fun startMeal(startHunger: Int?) {
        val currentSettings = uiState.value.settings
        selectedEndHungerFlow.value = null
        selectedTagsFlow.value = emptySet()
        timerController.startMeal(
            startHunger = startHunger,
            phase1Minutes = currentSettings.phase1Minutes,
            pauseMinutes = currentSettings.pauseMinutes,
            phase3Minutes = currentSettings.phase3Minutes
        )
    }

    fun togglePauseResume() {
        timerController.togglePauseResume()
    }

    fun skipPhase() {
        timerController.skipPhase()
    }

    fun continueToFinalPhase() {
        timerController.continueToFinalPhase()
    }

    fun endMealSatisfied() {
        timerController.endMealSatisfied()
    }

    fun toggleMuteChime() {
        timerController.toggleMuteChime()
    }

    fun resetTimer() {
        selectedEndHungerFlow.value = null
        selectedTagsFlow.value = emptySet()
        timerController.resetTimer()
    }

    fun selectEndHunger(rating: Int) {
        selectedEndHungerFlow.value = if (selectedEndHungerFlow.value == rating) null else rating
    }

    fun toggleTag(tag: String) {
        selectedTagsFlow.update { current ->
            if (tag in current) current - tag else current + tag
        }
    }

    fun saveMeal() {
        val state = timerController.state.value
        val endedAt = System.currentTimeMillis()
        val startedAt = state.mealStartedAtEpochMs ?: endedAt
        val durationSeconds = (state.totalActiveElapsedMillis / 1000L)
            .toInt()
            .coerceAtLeast(((endedAt - startedAt) / 1000L).toInt().coerceAtLeast(1))
        val mealDate = Instant.ofEpochMilli(startedAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val endHunger = selectedEndHungerFlow.value
        val tags = selectedTagsFlow.value.toList()

        viewModelScope.launch {
            repository.saveMeal(
                date = mealDate,
                startedAtEpochMs = startedAt,
                endedAtEpochMs = endedAt,
                durationSeconds = durationSeconds,
                startHunger = state.startHunger,
                endHunger = endHunger,
                pauseCompleted = state.pauseCompleted,
                finishedPhase3 = state.finishedPhase3,
                tags = tags
            )
            selectedEndHungerFlow.value = null
            selectedTagsFlow.value = emptySet()
            timerController.markPostMealSavedOrDismissed()
            statusMessageFlow.value = "Meal saved to today's journal"
        }
    }

    fun dismissPostMealSheetWithoutSaving() {
        selectedEndHungerFlow.value = null
        selectedTagsFlow.value = emptySet()
        timerController.markPostMealSavedOrDismissed()
    }

    fun consumeStatusMessage() {
        statusMessageFlow.value = null
    }

    class Factory(
        private val repository: MindfulPaceRepository,
        private val timerController: MealTimerController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimerViewModel(repository, timerController) as T
        }
    }
}
