package com.example

import com.example.core.DateLogic
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun logicalDate_respects_1am_reset_cutoff() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 0, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // At 12:30 AM with resetHour=1 (1:00 AM), logical day is still Dec 12
        assertEquals("2026-12-12", DateLogic.currentLogicalDate(resetHour = 1, nowMillis = cal.timeInMillis))
        // At 12:30 AM with resetHour=0 (12:00 AM midnight), logical day has rolled to Dec 13
        assertEquals("2026-12-13", DateLogic.currentLogicalDate(resetHour = 0, nowMillis = cal.timeInMillis))
    }

    @Test
    fun weekWindow_returns_7_monday_to_sunday_days() {
        // 2026-12-12 is Saturday -> Monday is 2026-12-07, Sunday is 2026-12-13
        val currentWeek = DateLogic.weekWindowForOffset("2026-12-12", weekOffset = 0)
        assertEquals(7, currentWeek.days.size)
        assertEquals("2026-12-07", currentWeek.weekStart)
        assertEquals("2026-12-13", currentWeek.weekEnd)

        val prevWeek = DateLogic.weekWindowForOffset("2026-12-12", weekOffset = -1)
        assertEquals("2026-11-30", prevWeek.weekStart)
        assertEquals("2026-12-06", prevWeek.weekEnd)
    }
}
