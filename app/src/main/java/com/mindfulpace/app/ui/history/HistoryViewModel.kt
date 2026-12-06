package com.mindfulpace.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mindfulpace.app.data.repository.MindfulPaceRepository
import com.mindfulpace.app.domain.model.DailySummary
import com.mindfulpace.app.domain.model.SevenDaySnapshot
import com.mindfulpace.app.domain.model.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HistoryUiState(
    val snapshot: SevenDaySnapshot = SevenDaySnapshot(
        averageStartHunger = null,
        averageEndHunger = null,
        pausesCompleted = 0,
        totalMeals = 0,
        averageDailyWaterOz = 0,
        daysTracked = 0
    ),
    val days: List<DailySummary> = emptyList(),
    val settings: UserSettings = UserSettings()
)

class HistoryViewModel(
    private val repository: MindfulPaceRepository
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeHistorySummaries(),
        repository.settingsFlow
    ) { summaries, settings ->
        HistoryUiState(
            snapshot = repository.computeSevenDaySnapshot(summaries),
            days = summaries,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HistoryUiState()
    )

    class Factory(private val repository: MindfulPaceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository) as T
        }
    }
}
