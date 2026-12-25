package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Wall-clock schedules use each phone's zone. atZone shifts DST gaps forward and chooses the first overlap. */
object AlarmTimeCalculator {

    fun normalizeDates(dates: Collection<String>): List<String> =
        dates.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) null
            else runCatching { LocalDate.parse(trimmed).toString() }.getOrNull()
        }.distinct().sorted()

    fun nextScheduledDate(
        alarm: AlarmEntity,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): LocalDate? {
        val dates = alarm.effectiveScheduledDates()
        if (dates.isEmpty()) return null
        val time = LocalTime.of(alarm.hour, alarm.minute)
        for (iso in dates) {
            val date = LocalDate.parse(iso)
            val candidate = date.atTime(time).atZone(zone).toInstant()
            if (candidate > now) return date
        }
        return null
    }

    fun hasFutureTrigger(
        alarm: AlarmEntity,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        if (!alarm.hasScheduledDates()) return true
        return nextScheduledDate(alarm, now, zone) != null
    }

    fun nextTrigger(alarm: AlarmEntity, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): Long {
        val time = LocalTime.of(alarm.hour, alarm.minute)
        val dates = alarm.effectiveScheduledDates()
        if (dates.isNotEmpty()) {
            var lastEpoch = 0L
            for (iso in dates) {
                val candidate = LocalDate.parse(iso).atTime(time).atZone(zone).toInstant()
                val epoch = candidate.toEpochMilli()
                if (candidate > now) return epoch
                lastEpoch = epoch
            }
            return lastEpoch
        }
        val today = now.atZone(zone).toLocalDate()
        for (offset in 0L..7L) {
            val date = today.plusDays(offset)
            if (alarm.isRecurring && alarm.repeatDays.isNotEmpty() && date.dayOfWeek.value !in alarm.repeatDays) continue
            val candidate = date.atTime(time).atZone(zone).toInstant()
            if (candidate > now) return candidate.toEpochMilli()
        }
        error("No valid next occurrence")
    }
}
