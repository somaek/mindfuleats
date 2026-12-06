package com.mindfulpace.app.domain.model

/**
 * Wondr Health inspired 0–5 hunger scale.
 * Ideal start zone: 2 (Ready to Eat).
 * Ideal stop zone: 3 (Neutral / Satisfied).
 */
data class HungerScaleLevel(
    val rating: Int,
    val title: String,
    val subtitle: String,
    val isIdealZone: Boolean,
    val zoneHint: String? = null
)

object HungerScale {
    val levels: List<HungerScaleLevel> = listOf(
        HungerScaleLevel(
            rating = 0,
            title = "Empty / Starving",
            subtitle = "Depleted, lightheaded, or urgently hungry",
            isIdealZone = false
        ),
        HungerScaleLevel(
            rating = 1,
            title = "Very Hungry",
            subtitle = "Strong physical hunger cues",
            isIdealZone = false
        ),
        HungerScaleLevel(
            rating = 2,
            title = "Ready to Eat",
            subtitle = "Gentle stomach emptiness — calm appetite",
            isIdealZone = true,
            zoneHint = "Ideal start"
        ),
        HungerScaleLevel(
            rating = 3,
            title = "Neutral / Satisfied",
            subtitle = "Comfortable, nourished, neither hungry nor full",
            isIdealZone = true,
            zoneHint = "Ideal stop"
        ),
        HungerScaleLevel(
            rating = 4,
            title = "Full",
            subtitle = "Noticeably full, slightly past comfortable",
            isIdealZone = false
        ),
        HungerScaleLevel(
            rating = 5,
            title = "Stuffed",
            subtitle = "Uncomfortably overfull or heavy",
            isIdealZone = false
        )
    )

    fun of(rating: Int): HungerScaleLevel =
        levels.firstOrNull { it.rating == rating } ?: levels[3]
}

object MealTags {
    val defaults: List<String> = listOf(
        "Slow & Present",
        "Stopped at Satisfied",
        "Sipped Water",
        "Rushed",
        "Distracted"
    )
}
