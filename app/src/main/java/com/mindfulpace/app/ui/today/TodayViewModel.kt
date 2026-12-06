package com.mindfulpace.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mindfulpace.app.data.repository.MindfulPaceRepository
import com.mindfulpace.app.domain.model.DailySummary
import com.mindfulpace.app.domain.model.HydrationPaceCalculator
import com.mindfulpace.app.domain.model.HydrationPaceStatus
import com.mindfulpace.app.domain.model.UserSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val isToday: Boolean = true,
    val currentHour: Int = LocalTime.now().hour,
    val settings: UserSettings = UserSettings(),
    val summary: DailySummary = DailySummary(
        date = LocalDate.now(),
        waterGoalOz = 64,
        totalWaterOz = 0,
        hungerByHour = emptyMap(),
        waterLogs = emptyList(),
        meals = emptyList()
    ),
    val hydrationPace: HydrationPaceStatus = HydrationPaceStatus(
        expectedOz = 0,
        actualOz = 0,
        deficitOz = 0,
        isBehindPace = false,
        isWithinPacingWindow = false
    ),
    val activeHungerSheetHour: Int? = null,
    val notificationBannerDismissed: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val repository: MindfulPaceRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val activeHungerSheetHourFlow = MutableStateFlow<Int?>(null)

    private val currentClockFlow = flow {
        while (true) {
            emit(LocalTime.now())
            delay(30_000L)
        }
    }

    private val daySummaryFlow = selectedDateFlow.flatMapLatest { date ->
        repository.observeDaySummary(date)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        selectedDateFlow,
        daySummaryFlow,
        repository.settingsFlow,
        currentClockFlow,
        activeHungerSheetHourFlow,
        repository.notificationBannerDismissedFlow
    ) { values ->
        val selectedDate = values[0] as LocalDate
        val summary = values[1] as DailySummary
        val settings = values[2] as UserSettings
        val nowTime = values[3] as LocalTime
        val sheetHour = values[4] as Int?
        val bannerDismissed = values[5] as Boolean

        val today = LocalDate.now()
        val isToday = selectedDate == today
        val hydrationPace = if (isToday) {
            HydrationPaceCalculator.evaluate(
                actualOz = summary.totalWaterOz,
                dailyGoalOz = summary.waterGoalOz,
                now = nowTime
            )
        } else {
            HydrationPaceStatus(
                expectedOz = summary.waterGoalOz,
                actualOz = summary.totalWaterOz,
                deficitOz = 0,
                isBehindPace = false,
                isWithinPacingWindow = false
            )
        }

        TodayUiState(
            selectedDate = selectedDate,
            isToday = isToday,
            currentHour = nowTime.hour,
            settings = settings,
            summary = summary,
            hydrationPace = hydrationPace,
            activeHungerSheetHour = sheetHour,
            notificationBannerDismissed = bannerDismissed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TodayUiState()
    )

    fun goToPreviousDay() {
        selectedDateFlow.value = selectedDateFlow.value.minusDays(1)
    }

    fun goToNextDay() {
        val next = selectedDateFlow.value.plusDays(1)
        if (!next.isAfter(LocalDate.now())) {
            selectedDateFlow.value = next
        }
    }

    fun goToToday() {
        selectedDateFlow.value = LocalDate.now()
    }

    fun openHungerSheet(hour: Int) {
        activeHungerSheetHourFlow.value = hour.coerceIn(0, 23)
    }

    fun openTodayForHungerCheckIn(hour: Int) {
        selectedDateFlow.value = LocalDate.now()
        activeHungerSheetHourFlow.value = hour.coerceIn(0, 23)
    }

    fun dismissHungerSheet() {
        activeHungerSheetHourFlow.value = null
    }

    fun logHunger(hour: Int, rating: Int) {
        val targetDate = selectedDateFlow.value
        activeHungerSheetHourFlow.value = null
        viewModelScope.launch {
            repository.logHunger(targetDate, hour, rating)
        }
    }

    fun clearHunger(hour: Int) {
        val targetDate = selectedDateFlow.value
        activeHungerSheetHourFlow.value = null
        viewModelScope.launch {
            repository.clearHunger(targetDate, hour)
        }
    }

    fun addWater(amountOz: Int) {
        val targetDate = selectedDateFlow.value
        viewModelScope.launch {
            repository.addWater(targetDate, amountOz)
        }
    }

    fun undoLastWater() {
        val targetDate = selectedDateFlow.value
        viewModelScope.launch {
            repository.undoLastWater(targetDate)
        }
    }

    fun deleteMeal(mealId: Long) {
        viewModelScope.launch {
            repository.deleteMeal(mealId)
        }
    }

    fun dismissNotificationBanner() {
        viewModelScope.launch {
            repository.setNotificationBannerDismissed(true)
        }
    }

    class Factory(private val repository: MindfulPaceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TodayViewModel(repository) as T
        }
    }
}
