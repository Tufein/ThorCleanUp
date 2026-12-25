package com.thorcleanup.app.rules

import com.thorcleanup.app.schedule.ScheduleCalc
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class ScheduleCalcTest {
    // 2024-01-01 is een maandag.
    private val monday = LocalDateTime.of(2024, 1, 1, 10, 30)

    @Test fun todayIsZero() {
        assertEquals(0L, ScheduleCalc.delayUntilWeekday(monday, 1).toMillis())
    }

    @Test fun tomorrowIsOneDay() {
        assertEquals(86_400_000L, ScheduleCalc.delayUntilWeekday(monday, 2).toMillis())
    }

    @Test fun sundayIsSixDays() {
        assertEquals(6L * 86_400_000L, ScheduleCalc.delayUntilWeekday(monday, 7).toMillis())
    }

    @Test fun wrapAroundToNextWeek() {
        val sunday = LocalDateTime.of(2024, 1, 7, 23, 0)
        assertEquals(86_400_000L, ScheduleCalc.delayUntilWeekday(sunday, 1).toMillis())
        assertEquals(6L * 86_400_000L, ScheduleCalc.delayUntilWeekday(sunday, 6).toMillis())
    }
}
