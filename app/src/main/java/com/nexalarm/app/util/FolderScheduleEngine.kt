package com.nexalarm.app.util

import com.nexalarm.app.data.model.FolderEntity
import java.time.Instant
import java.time.LocalDate
import java.util.Calendar
import java.util.TimeZone

/**
 * 行程群組（資料夾）自動開啟／關閉純邏輯引擎
 *
 * 支援兩種模式：
 * - [MODE_WEEKDAYS]：沿用 1=週一 .. 7=週日，依每週星期自動開關。
 * - [MODE_DATES]：依指定日期清單（YYYY-MM-DD）自動開關，適合工作班表排程並保留歷史日期紀錄。
 *
 * 共同語意：
 * - 每日 00:00:00.000 依當日是否符合排程自動開啟或關閉群組。
 * - 若使用者於當日手動切換開關，會記錄 autoLastEvaluatedAt = now，保留手動覆蓋直到隔日 00:00。
 */
object FolderScheduleEngine {

    const val EARLY_FIRE_GRACE_MS = 5_000L
    const val MODE_WEEKDAYS = "weekdays"
    const val MODE_DATES = "dates"

    val WEEKDAYS: List<Int> = listOf(1, 2, 3, 4, 5)
    val WEEKEND: List<Int> = listOf(6, 7)
    val ALL_DAYS: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7)

    data class EvaluationResult(
        val folderId: Long,
        val targetEnabled: Boolean,
        val shouldUpdate: Boolean,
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

    fun normalizeMode(mode: String?): String =
        if (mode == MODE_DATES) MODE_DATES else MODE_WEEKDAYS

    fun normalizeDays(days: Collection<Int>): List<Int> =
        days.filter { it in 1..7 }.distinct().sorted()

    fun normalizeDates(dates: Collection<String>): List<String> =
        AlarmTimeCalculator.normalizeDates(dates)

    /**
     * 手動切換群組總開關時推進 updatedAt 與 autoLastEvaluatedAt，
     * 確保當日手動覆蓋不會在同日被自動排程反殺，並於隔日 00:00 正常接手。
     */
    fun applyManualToggle(folder: FolderEntity, nowMillis: Long): FolderEntity =
        folder.copy(
            isEnabled = !folder.isEnabled,
            updatedAt = nowMillis,
            autoLastEvaluatedAt = nowMillis,
        )

    fun isFolderActiveAt(
        activeDays: List<Int>,
        timeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        if (activeDays.isEmpty()) return false
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timeMillis }
        val dayOfWeek = FocusScheduleEngine.calendarDayToRepeatDay(cal.get(Calendar.DAY_OF_WEEK))
        return dayOfWeek in activeDays
    }

    fun isFolderActiveOnDatesAt(
        activeDates: List<String>,
        timeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        if (activeDates.isEmpty()) return false
        val localDate = Instant.ofEpochMilli(timeMillis).atZone(timeZone.toZoneId()).toLocalDate().toString()
        return localDate in activeDates
    }

    fun isFolderActiveAt(
        folder: FolderEntity,
        timeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        return if (normalizeMode(folder.autoScheduleMode) == MODE_DATES) {
            isFolderActiveOnDatesAt(normalizeDates(folder.autoActiveDates), timeMillis, timeZone)
        } else {
            isFolderActiveAt(normalizeDays(folder.autoActiveDays), timeMillis, timeZone)
        }
    }

    fun mostRecentMidnightAtOrBefore(
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun evaluateFolder(
        folder: FolderEntity,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): EvaluationResult {
        if (folder.isSystem || folder.isDeleted || !folder.hasActiveAutoSchedule) {
            return EvaluationResult(folder.id, folder.isEnabled, shouldUpdate = false)
        }
        val todayMidnight = mostRecentMidnightAtOrBefore(nowMillis, timeZone)
        return if (todayMidnight > folder.autoLastEvaluatedAt) {
            val desired = isFolderActiveAt(folder, nowMillis, timeZone)
            EvaluationResult(folder.id, targetEnabled = desired, shouldUpdate = true)
        } else {
            EvaluationResult(folder.id, folder.isEnabled, shouldUpdate = false)
        }
    }

    /**
     * 找出 nowMillis 之後最近一次任何自動排程群組會切換狀態的午夜（00:00:00.000）。
     * - 星期模式掃描未來 1..7 天午夜。
     * - 指定日期模式掃描明天午夜與所有未來指定日期 d（開）及 d+1（關）午夜，支援跨月／遠期班表。
     */
    fun nextTransitionAfter(
        folders: List<FolderEntity>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long? {
        val scheduledFolders = folders.filter {
            !it.isSystem && !it.isDeleted && it.hasActiveAutoSchedule
        }
        if (scheduledFolders.isEmpty()) return null

        val zone = timeZone.toZoneId()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val tomorrow = today.plusDays(1)
        var earliest: Long? = null

        fun consider(candidateMs: Long) {
            if (candidateMs <= nowMillis) return
            if (earliest == null || candidateMs < earliest!!) {
                earliest = candidateMs
            }
        }

        for (folder in scheduledFolders) {
            if (normalizeMode(folder.autoScheduleMode) == MODE_DATES) {
                val dates = normalizeDates(folder.autoActiveDates).map(LocalDate::parse)
                if (dates.isEmpty()) continue
                val dateSet = dates.toHashSet()
                val candidateDays = sortedSetOf<LocalDate>()
                candidateDays.add(tomorrow)
                for (d in dates) {
                    if (!d.isBefore(tomorrow)) candidateDays.add(d)
                    val nextDay = d.plusDays(1)
                    if (!nextDay.isBefore(tomorrow)) candidateDays.add(nextDay)
                }
                for (day in candidateDays) {
                    val desiredAtMidnight = day in dateSet
                    val baseline = if (day == tomorrow) {
                        folder.isEnabled
                    } else {
                        day.minusDays(1) in dateSet
                    }
                    if (desiredAtMidnight != baseline) {
                        consider(day.atStartOfDay(zone).toInstant().toEpochMilli())
                        break
                    }
                }
            } else {
                val activeDays = normalizeDays(folder.autoActiveDays)
                if (activeDays.isEmpty()) continue
                for (dayOffset in 1L..7L) {
                    val day = today.plusDays(dayOffset)
                    val midnightMs = day.atStartOfDay(zone).toInstant().toEpochMilli()
                    if (midnightMs <= nowMillis) continue
                    val desiredAtMidnight = day.dayOfWeek.value in activeDays
                    val baseline = if (dayOffset == 1L) {
                        folder.isEnabled
                    } else {
                        day.minusDays(1).dayOfWeek.value in activeDays
                    }
                    if (desiredAtMidnight != baseline) {
                        consider(midnightMs)
                        break
                    }
                }
            }
        }
        return earliest
    }
}
