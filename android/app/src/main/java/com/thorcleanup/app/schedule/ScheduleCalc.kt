package com.thorcleanup.app.schedule

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Pure berekening voor de wekelijkse planning (unit-testbaar, geen Android). */
object ScheduleCalc {
    /**
     * Vertraging vanaf [now] tot de eerstvolgende [weekday] (1=ma .. 7=zo).
     * Vandaag telt: is vandaag de gekozen dag, dan is de vertraging 0.
     */
    fun delayUntilWeekday(now: LocalDateTime, weekday: Int): Duration {
        require(weekday in 1..7) { "weekday must be 1..7" }
        val target = DayOfWeek.of(weekday)
        val ahead = (target.value - now.dayOfWeek.value + 7) % 7
        return if (ahead == 0) Duration.ZERO else Duration.ofDays(ahead.toLong())
    }

    fun delayMsUntilWeekday(nowMs: Long, weekday: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMs), zone)
        return delayUntilWeekday(ldt, weekday).toMillis()
    }
}
