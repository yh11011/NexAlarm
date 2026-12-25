package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

/**
 * Pro 月曆視圖純邏輯規劃器（仿 Google 日曆展開模型 + 智慧降噪規則）：
 *
 * 1. 若使用者尚未建立任何指定日期鬧鐘或指定日期排班群組（hasAnyDatedSchedule == false），
 *    在 AUTO 模式下會依既有的星期重複鬧鐘／群組星期排程展開，讓月曆開箱就有完整參考價值。
 * 2. 一旦使用者開始使用指定日期鬧鐘或群組指定日期排班（hasAnyDatedSchedule == true），
 *    AUTO 模式會自動切換為「僅顯示指定日期排程」，保持月曆清爽不雜亂；
 *    使用者仍可透過篩選切換至 ALL 檢視全部排程。
 */
object CalendarSchedulePlanner {

    enum class FilterMode {
        AUTO,
        DATED_ONLY,
        ALL,
    }

    enum class EntrySource {
        DATED_ALARM,
        DATED_GROUP,
        WEEKLY_RECURRING,
        ONE_TIME_NEXT,
    }

    data class CalendarAlarmEntry(
        val date: LocalDate,
        val alarm: AlarmEntity,
        val folder: FolderEntity?,
        val source: EntrySource,
        val isPast: Boolean,
        val accentColorHex: String?,
    )

    fun hasAnyDatedSchedule(
        alarms: List<AlarmEntity>,
        folders: List<FolderEntity>,
    ): Boolean {
        val hasDatedAlarm = alarms.any { !it.isDeleted && it.hasScheduledDates() }
        if (hasDatedAlarm) return true
        return folders.any { folder ->
            !folder.isSystem &&
                !folder.isDeleted &&
                folder.autoScheduleEnabled &&
                folder.isDateScheduleMode &&
                FolderScheduleEngine.normalizeDates(folder.autoActiveDates).isNotEmpty()
        }
    }

    fun isShowingDatedOnly(
        alarms: List<AlarmEntity>,
        folders: List<FolderEntity>,
        filterMode: FilterMode,
    ): Boolean = when (filterMode) {
        FilterMode.DATED_ONLY -> true
        FilterMode.ALL -> false
        FilterMode.AUTO -> hasAnyDatedSchedule(alarms, folders)
    }

    fun buildMonthEntries(
        yearMonth: YearMonth,
        alarms: List<AlarmEntity>,
        folders: List<FolderEntity>,
        filterMode: FilterMode = FilterMode.AUTO,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Map<LocalDate, List<CalendarAlarmEntry>> {
        val datedOnly = isShowingDatedOnly(alarms, folders, filterMode)
        val today = now.atZone(zone).toLocalDate()
        val nowTime = now.atZone(zone).toLocalTime()
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()

        val activeFolders = folders.filter { !it.isSystem && !it.isDeleted }
        val folderById = activeFolders.associateBy { it.id }
        val folderDatesCache = activeFolders.associate { folder ->
            folder.id to FolderScheduleEngine.normalizeDates(folder.autoActiveDates).map(LocalDate::parse).toSet()
        }
        val folderDaysCache = activeFolders.associate { folder ->
            folder.id to FolderScheduleEngine.normalizeDays(folder.autoActiveDays).toSet()
        }

        val bucket = linkedMapOf<LocalDate, MutableList<CalendarAlarmEntry>>()
        fun addEntry(date: LocalDate, alarm: AlarmEntity, folder: FolderEntity?, source: EntrySource) {
            if (date.isBefore(monthStart) || date.isAfter(monthEnd)) return
            val alarmTime = LocalTime.of(alarm.hour, alarm.minute)
            val isPast = date.isBefore(today) || (date == today && !alarmTime.isAfter(nowTime))
            val list = bucket.getOrPut(date) { mutableListOf() }
            // Avoid duplicating the same alarm on the same day if multiple paths reference it
            if (list.any { it.alarm.id == alarm.id && it.alarm.clientId == alarm.clientId }) return
            list.add(
                CalendarAlarmEntry(
                    date = date,
                    alarm = alarm,
                    folder = folder,
                    source = source,
                    isPast = isPast,
                    accentColorHex = folder?.color,
                )
            )
        }

        for (alarm in alarms) {
            if (alarm.isDeleted) continue
            val folder = alarm.folderId?.let { folderById[it] }

            // 1. 單一／多日指定日期鬧鐘（含已停用的過去歷史紀錄，保留作為生活紀錄）
            val scheduledDates = alarm.effectiveScheduledDates()
            if (scheduledDates.isNotEmpty()) {
                for (iso in scheduledDates) {
                    val date = LocalDate.parse(iso)
                    val isFuture = date.isAfter(today) ||
                        (date == today && LocalTime.of(alarm.hour, alarm.minute).isAfter(nowTime))
                    // 未來日期若已關閉則不顯示於月曆預告（除非全過期保留歷史，或今日已響過）
                    if (!alarm.isEnabled && isFuture) continue
                    addEntry(date, alarm, folder, EntrySource.DATED_ALARM)
                }
                continue
            }

            // 2. 群組指定日期排班底下的鬧鐘
            if (folder != null && folder.autoScheduleEnabled && folder.isDateScheduleMode) {
                if (!alarm.isEnabled) continue
                val groupDates = folderDatesCache[folder.id].orEmpty()
                for (date in groupDates) {
                    if (alarm.isRecurring && alarm.repeatDays.isNotEmpty() && date.dayOfWeek.value !in alarm.repeatDays) {
                        continue
                    }
                    addEntry(date, alarm, folder, EntrySource.DATED_GROUP)
                }
                continue
            }

            // 以下僅在非 datedOnly 模式（尚未開始使用指定日期，或使用者手動切到「全部」）時顯示
            if (datedOnly) continue
            if (!alarm.isEnabled) continue

            // 3. 群組星期排程或一般常開群組
            if (folder != null) {
                val useAutoWeekdays = folder.autoScheduleEnabled && !folder.isDateScheduleMode
                if (!useAutoWeekdays && !folder.isEnabled) continue
                val groupDays = if (useAutoWeekdays) folderDaysCache[folder.id].orEmpty() else emptySet()
                var d = monthStart
                while (!d.isAfter(monthEnd)) {
                    val dayOfWeek = d.dayOfWeek.value
                    val folderAllows = if (useAutoWeekdays) dayOfWeek in groupDays else true
                    val alarmAllows = !alarm.isRecurring || alarm.repeatDays.isEmpty() || dayOfWeek in alarm.repeatDays
                    if (folderAllows && alarmAllows) {
                        addEntry(d, alarm, folder, EntrySource.WEEKLY_RECURRING)
                    }
                    d = d.plusDays(1)
                }
                continue
            }

            // 4. 獨立星期重複鬧鐘
            if (alarm.isRecurring && alarm.repeatDays.isNotEmpty()) {
                var d = monthStart
                while (!d.isAfter(monthEnd)) {
                    if (d.dayOfWeek.value in alarm.repeatDays) {
                        addEntry(d, alarm, null, EntrySource.WEEKLY_RECURRING)
                    }
                    d = d.plusDays(1)
                }
                continue
            }

            // 5. 無指定日期的一般單次鬧鐘：顯示於下一次觸發日
            val nextTriggerMs = AlarmTimeCalculator.nextTrigger(alarm, now, zone)
            val nextDate = Instant.ofEpochMilli(nextTriggerMs).atZone(zone).toLocalDate()
            addEntry(nextDate, alarm, null, EntrySource.ONE_TIME_NEXT)
        }

        return bucket.mapValues { (_, list) ->
            list.sortedWith(compareBy<CalendarAlarmEntry> { it.alarm.hour }.thenBy { it.alarm.minute }.thenBy { it.alarm.id })
        }
    }
}
