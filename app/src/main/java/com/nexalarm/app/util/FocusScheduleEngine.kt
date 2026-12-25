package com.nexalarm.app.util

import com.nexalarm.app.data.model.FocusSchedule
import java.util.Calendar
import java.util.TimeZone

/**
 * 專注模式自動排程純邏輯引擎（與 Android 框架解耦，方便完整單元測試）
 */
object FocusScheduleEngine {

    const val EARLY_FIRE_GRACE_MS = 5_000L

    data class ScheduledTransition(
        val triggerAtMillis: Long,
        val targetActive: Boolean,
    )

    fun effectiveNowForScheduledTrigger(
        nowMillis: Long,
        expectedTriggerMs: Long,
        graceMillis: Long = EARLY_FIRE_GRACE_MS,
    ): Long {
        return if (expectedTriggerMs > 0L && expectedTriggerMs > nowMillis && (expectedTriggerMs - nowMillis) <= graceMillis) {
            expectedTriggerMs
        } else {
            nowMillis
        }
    }

    /**
     * 檢查指定時間點是否落在任一啟用中的排程時段內。
     */
    fun isAnyScheduleActive(
        schedules: List<FocusSchedule>,
        timeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        val activeSchedules = schedules.filter { it.isEnabled && it.isValid }
        if (activeSchedules.isEmpty()) return false

        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timeMillis }
        val dayOfWeek = calendarDayToRepeatDay(cal.get(Calendar.DAY_OF_WEEK))
        val prevDay = previousRepeatDay(dayOfWeek)
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        return activeSchedules.any { schedule ->
            isScheduleActiveAt(schedule, dayOfWeek, prevDay, minuteOfDay)
        }
    }

    /**
     * 找出在 nowMillis（含）之前最近一次排程邊界（開始或結束）的時間戳記。
     * 若沒有任何啟用且有效的排程則回傳 null。
     */
    fun mostRecentBoundaryAtOrBefore(
        schedules: List<FocusSchedule>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long? {
        val activeSchedules = schedules.filter { it.isEnabled && it.isValid }
        if (activeSchedules.isEmpty()) return null

        var latest: Long? = null
        val baseCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (dayOffset in 0 downTo -7) {
            val dayStartCal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dayOfWeek = calendarDayToRepeatDay(dayStartCal.get(Calendar.DAY_OF_WEEK))
            val prevDay = previousRepeatDay(dayOfWeek)

            for (schedule in activeSchedules) {
                val days = schedule.effectiveDays()
                if (dayOfWeek in days) {
                    val startMs = timeOnDay(dayStartCal, schedule.startHour, schedule.startMinute)
                    if (startMs <= nowMillis && (latest == null || startMs > latest)) {
                        latest = startMs
                    }
                }
                val endDayMatches = if (schedule.isOvernight) prevDay in days else dayOfWeek in days
                if (endDayMatches) {
                    val endMs = timeOnDay(dayStartCal, schedule.endHour, schedule.endMinute)
                    if (endMs <= nowMillis && (latest == null || endMs > latest)) {
                        latest = endMs
                    }
                }
            }
        }
        return latest
    }

    /**
     * 計算在 nowMillis 之後下一個排程切換時間與目標狀態。
     * 若無任何啟用且有效的排程則回傳 null。
     */
    fun nextTransitionAfter(
        schedules: List<FocusSchedule>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ScheduledTransition? {
        val activeSchedules = schedules.filter { it.isEnabled && it.isValid }
        if (activeSchedules.isEmpty()) return null

        var earliest: Long? = null
        val baseCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (dayOffset in 0..7) {
            val dayStartCal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dayOfWeek = calendarDayToRepeatDay(dayStartCal.get(Calendar.DAY_OF_WEEK))
            val prevDay = previousRepeatDay(dayOfWeek)

            for (schedule in activeSchedules) {
                val days = schedule.effectiveDays()
                if (dayOfWeek in days) {
                    val startMs = timeOnDay(dayStartCal, schedule.startHour, schedule.startMinute)
                    if (startMs > nowMillis && (earliest == null || startMs < earliest)) {
                        earliest = startMs
                    }
                }
                val endDayMatches = if (schedule.isOvernight) prevDay in days else dayOfWeek in days
                if (endDayMatches) {
                    val endMs = timeOnDay(dayStartCal, schedule.endHour, schedule.endMinute)
                    if (endMs > nowMillis && (earliest == null || endMs < earliest)) {
                        earliest = endMs
                    }
                }
            }
        }

        val nextMillis = earliest ?: return null
        val targetActive = isAnyScheduleActive(activeSchedules, nextMillis, timeZone)
        return ScheduledTransition(triggerAtMillis = nextMillis, targetActive = targetActive)
    }

    /**
     * 計算同步後的專注模式開關狀態：
     * 若自上次評估／手動切換以來跨越了排程邊界，則依排程自動更新；否則保留使用者目前狀態。
     */
    fun resolveEffectiveState(
        currentManualState: Boolean,
        lastEvaluatedAtMillis: Long,
        schedules: List<FocusSchedule>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        val recentBoundary = mostRecentBoundaryAtOrBefore(schedules, nowMillis, timeZone)
        return if (recentBoundary != null && recentBoundary > lastEvaluatedAtMillis) {
            isAnyScheduleActive(schedules, nowMillis, timeZone)
        } else {
            currentManualState
        }
    }

    private fun isScheduleActiveAt(
        schedule: FocusSchedule,
        dayOfWeek: Int,
        prevDay: Int,
        minuteOfDay: Int,
    ): Boolean {
        val days = schedule.effectiveDays()
        val start = schedule.startMinuteOfDay
        val end = schedule.endMinuteOfDay
        return if (!schedule.isOvernight) {
            dayOfWeek in days && minuteOfDay in start until end
        } else {
            (dayOfWeek in days && minuteOfDay >= start) ||
                (prevDay in days && minuteOfDay < end)
        }
    }

    private fun timeOnDay(dayStartCal: Calendar, hour: Int, minute: Int): Long {
        return (dayStartCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    internal fun calendarDayToRepeatDay(calendarDay: Int): Int = when (calendarDay) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    internal fun previousRepeatDay(repeatDay: Int): Int = if (repeatDay == 1) 7 else repeatDay - 1
}
