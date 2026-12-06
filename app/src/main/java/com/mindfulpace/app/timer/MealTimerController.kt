package com.mindfulpace.app.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared singleton state holder bridging MealTimerService (ForegroundService)
 * and TimerViewModel via unidirectional StateFlow.
 */
class MealTimerController(private val appContext: Context) {

    private val _state = MutableStateFlow(MealTimerState())
    val state: StateFlow<MealTimerState> = _state.asStateFlow()

    internal fun updateState(transform: (MealTimerState) -> MealTimerState) {
        _state.update(transform)
    }

    fun startMeal(
        startHunger: Int?,
        phase1Minutes: Int,
        pauseMinutes: Int,
        phase3Minutes: Int
    ) {
        val intent = Intent(appContext, MealTimerService::class.java).apply {
            action = MealTimerService.ACTION_START
            putExtra(MealTimerService.EXTRA_START_HUNGER, startHunger ?: -1)
            putExtra(MealTimerService.EXTRA_PHASE1_MINUTES, phase1Minutes)
            putExtra(MealTimerService.EXTRA_PAUSE_MINUTES, pauseMinutes)
            putExtra(MealTimerService.EXTRA_PHASE3_MINUTES, phase3Minutes)
        }
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun togglePauseResume() {
        val current = _state.value
        if (!current.isRunning) return
        val action = if (current.isPaused) {
            MealTimerService.ACTION_RESUME
        } else {
            MealTimerService.ACTION_PAUSE
        }
        sendServiceAction(action)
    }

    fun skipPhase() {
        if (!_state.value.isRunning) return
        sendServiceAction(MealTimerService.ACTION_SKIP_PHASE)
    }

    fun continueToFinalPhase() {
        if (!_state.value.isRunning) return
        sendServiceAction(MealTimerService.ACTION_CONTINUE_FINAL)
    }

    fun endMealSatisfied() {
        if (!_state.value.isRunning) return
        sendServiceAction(MealTimerService.ACTION_END_MEAL_SATISFIED)
    }

    fun toggleMuteChime() {
        _state.update { it.copy(isChimeMuted = !it.isChimeMuted) }
    }

    fun resetTimer() {
        sendServiceAction(MealTimerService.ACTION_RESET)
        _state.update {
            MealTimerState(
                isChimeMuted = it.isChimeMuted,
                phase1Minutes = it.phase1Minutes,
                pauseMinutes = it.pauseMinutes,
                phase3Minutes = it.phase3Minutes
            )
        }
    }

    fun markPostMealSavedOrDismissed() {
        _state.update {
            MealTimerState(
                isChimeMuted = it.isChimeMuted,
                phase1Minutes = it.phase1Minutes,
                pauseMinutes = it.pauseMinutes,
                phase3Minutes = it.phase3Minutes
            )
        }
    }

    private fun sendServiceAction(actionName: String) {
        val intent = Intent(appContext, MealTimerService::class.java).apply {
            action = actionName
        }
        appContext.startService(intent)
    }
}
