package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class WeekWindow(
    val weekStart: String,
    val weekEnd: String,
    val days: List<String>
)

object DateLogic {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val shortMonthDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    private val fullDayHeaderFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.US)

    private val dayOfWeekShortFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.US)

    /**
     * Computes logical YYYY-MM-DD date taking the user's resetHour (0 = midnight, 1 = 1 AM, etc.)
     * into account. Before resetHour, logs still belong to the previous calendar day.
     */
    fun currentLogicalDate(resetHour: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val safeHour = resetHour.coerceIn(0, 4)
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.add(Calendar.HOUR_OF_DAY, -safeHour)
        return isoFormat.format(cal.time)
    }

    /**
     * Formats countdown string until the next daily reset (e.g., "3h 12m").
     */
    fun countdownToNextReset(resetHour: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val safeHour = resetHour.coerceIn(0, 4)
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.set(Calendar.HOUR_OF_DAY, safeHour)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val diffMins = ((cal.timeInMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
        val hours = diffMins / 60L
        val mins = diffMins % 60L
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }

    fun formatResetHourLabel(resetHour: Int): String {
        return when (resetHour.coerceIn(0, 4)) {
            0 -> "12:00 AM"
            1 -> "1:00 AM"
            2 -> "2:00 AM"
            3 -> "3:00 AM"
            else -> "4:00 AM"
        }
    }

    fun formatTodayHeader(logicalDate: String): String {
        val date = parseDate(logicalDate) ?: return logicalDate
        return fullDayHeaderFormat.format(date)
    }

    fun formatWeekRange(weekStart: String, weekEnd: String): String {
        val start = parseDate(weekStart) ?: return "$weekStart – $weekEnd"
        val end = parseDate(weekEnd) ?: return "$weekStart – $weekEnd"
        return "${shortMonthDayFormat.format(start)} – ${shortMonthDayFormat.format(end)}"
    }

    fun dayShortLabel(dateStr: String): String {
        val date = parseDate(dateStr) ?: return dateStr.takeLast(2)
        return dayOfWeekShortFormat.format(date)
    }

    /**
     * Returns Monday..Sunday 7-day window for weekOffset relative to logicalToday.
     * weekOffset = 0 -> current week; -1 -> last week; -2 -> two weeks ago.
     */
    fun weekWindowForOffset(logicalToday: String, weekOffset: Int): WeekWindow {
        val baseDate = parseDate(logicalToday) ?: Date()
        val cal = Calendar.getInstance()
        cal.time = baseDate
        cal.firstDayOfWeek = Calendar.MONDAY

        // Shift to Monday of current week
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = when (dayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday + (weekOffset * 7))

        val days = mutableListOf<String>()
        for (i in 0 until 7) {
            days.add(isoFormat.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return WeekWindow(
            weekStart = days.first(),
            weekEnd = days.last(),
            days = days
        )
    }

    fun dateDaysAgo(logicalToday: String, daysAgo: Int): String {
        val baseDate = parseDate(logicalToday) ?: Date()
        val cal = Calendar.getInstance()
        cal.time = baseDate
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return isoFormat.format(cal.time)
    }

    private fun parseDate(dateStr: String): Date? {
        return try {
            isoFormat.parse(dateStr)
        } catch (_: Exception) {
            null
        }
    }
}
