package com.mindfulpace.app.timer

enum class MealTimerPhase(
    val title: String,
    val subtitle: String
) {
    IDLE(
        title = "10-5-10 Meal",
        subtitle = "Settle in for a calm, unhurried meal"
    ),
    EAT_SLOWLY(
        title = "Eat Slowly",
        subtitle = "First 10 minutes — savor each bite"
    ),
    PAUSE(
        title = "The 5-Minute Pause",
        subtitle = "Rest your utensils and check in with your fullness"
    ),
    MINDFUL_FINISH(
        title = "Mindful Finish",
        subtitle = "Continue gently if you're still hungry"
    ),
    POST_MEAL_LOG(
        title = "Meal Complete",
        subtitle = "Notice how your body feels now"
    )
}

data class MealTimerState(
    val phase: MealTimerPhase = MealTimerPhase.IDLE,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val remainingMillis: Long = 0L,
    val phaseTotalMillis: Long = 0L,
    val startHunger: Int? = null,
    val mealStartedAtEpochMs: Long? = null,
    val totalActiveElapsedMillis: Long = 0L,
    val pauseCompleted: Boolean = false,
    val pauseCountdownFinished: Boolean = false,
    val finishedPhase3: Boolean = false,
    val isChimeMuted: Boolean = false,
    val phase1Minutes: Int = 10,
    val pauseMinutes: Int = 5,
    val phase3Minutes: Int = 10
) {
    val progressFraction: Float
        get() = if (phaseTotalMillis <= 0L) {
            0f
        } else {
            ((phaseTotalMillis - remainingMillis).toFloat() / phaseTotalMillis.toFloat())
                .coerceIn(0f, 1f)
        }

    val formattedRemaining: String
        get() {
            val totalSeconds = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return "%02d:%02d".format(minutes, seconds)
        }

    val isActivelyCounting: Boolean
        get() = isRunning && !isPaused &&
            (phase == MealTimerPhase.EAT_SLOWLY ||
                phase == MealTimerPhase.PAUSE ||
                phase == MealTimerPhase.MINDFUL_FINISH)
}

object MindfulMealCues {
    val eatSlowlyCues: List<String> = listOf(
        "Rest your fork between bites",
        "Notice flavors, aromas, and textures",
        "Take a slow sip of water",
        "Relax your shoulders and unclench your jaw",
        "Chew thoroughly before picking up the next bite"
    )

    val pauseCues: List<String> = listOf(
        "Set down your utensils and take three calm breaths",
        "Check in with your stomach — are you nearing satisfied?",
        "Take a gentle sip of water while your body catches up"
    )

    val finishCues: List<String> = listOf(
        "Eat only until comfortably satisfied",
        "Pause after each bite to notice gentle fullness",
        "It's always okay to leave food on the plate"
    )
}
