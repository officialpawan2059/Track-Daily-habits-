package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HabitType {
    GOOD,
    BAD;

    companion object {
        fun fromRaw(raw: String?): HabitType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOOD
    }
}

enum class AppLanguage {
    EN,
    HINGLISH;

    companion object {
        fun fromRaw(raw: String?): AppLanguage = when {
            raw.equals("HINGLISH", ignoreCase = true) || raw.equals("HI", ignoreCase = true) -> HINGLISH
            else -> EN
        }
    }
}

enum class WeekStatus {
    GREEN,
    RED;

    companion object {
        fun fromRaw(raw: String?): WeekStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GREEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val resetHour: Long = 0L,
    val language: String = AppLanguage.EN.name,
    val starterSeeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun languageEnum(): AppLanguage = AppLanguage.fromRaw(language)
}

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val habitType: String = HabitType.GOOD.name,
    val unit: String = "times",
    val dailyTarget: Long = 1L,
    val category: String = "Lifestyle",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): HabitType = HabitType.fromRaw(habitType)

    fun isDrinkingMlHabit(): Boolean =
        typeEnum() == HabitType.BAD &&
            (unit.equals("ml", ignoreCase = true) ||
                title.contains("drink", ignoreCase = true) ||
                title.contains("alcohol", ignoreCase = true))

    fun isSmokingHabit(): Boolean =
        typeEnum() == HabitType.BAD &&
            (title.contains("smok", ignoreCase = true) ||
                title.contains("cig", ignoreCase = true) ||
                unit.contains("cig", ignoreCase = true))
}

@Keep
@IgnoreExtraProperties
data class HabitLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val logicalDate: String = "",
    val count: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeeklyReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekStart: String = "",
    val weekEnd: String = "",
    val status: String = WeekStatus.GREEN.name,
    val headline: String = "",
    val summaryText: String = "",
    val highlights: List<String> = emptyList(),
    val actionTip: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): WeekStatus = WeekStatus.fromRaw(status)
}

data class AiHabitSuggestion(
    val title: String,
    val habitType: HabitType,
    val unit: String,
    val dailyTarget: Int,
    val category: String,
    val reason: String
)

data class GeneratedWeeklyInsight(
    val headline: String,
    val summaryText: String,
    val highlights: List<String>,
    val actionTip: String
)

data class DailyBarPoint(
    val logicalDate: String,
    val dayLabel: String,
    val goodMetCount: Int,
    val goodTotalCount: Int,
    val badLoggedTotal: Int,
    val badOverLimitCount: Int
)

data class HabitWeeklyComparison(
    val habit: Habit,
    val thisWeekTotal: Int,
    val prevWeekTotal: Int,
    val daysOnTrack: Int,
    val delta: Int,
    val isGreenPerformance: Boolean,
    val dayByDayEntries: List<Pair<String, Int>>
)

data class WeeklyReport(
    val weekStart: String,
    val weekEnd: String,
    val weekRangeLabel: String,
    val isCompletedWeek: Boolean,
    val overallStatus: WeekStatus,
    val scorePercent: Int,
    val goodDaysHit: Int,
    val goodDaysPossible: Int,
    val badTotalThisWeek: Int,
    val badTotalPrevWeek: Int,
    val dailyBars: List<DailyBarPoint>,
    val habitComparisons: List<HabitWeeklyComparison>
)
