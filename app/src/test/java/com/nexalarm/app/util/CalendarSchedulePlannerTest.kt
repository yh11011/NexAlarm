package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class CalendarSchedulePlannerTest {

    private val utc = ZoneId.of("UTC")
    private val dec2026 = YearMonth.of(2026, 12)
    private val nowDec15Noon = Instant.parse("2026-12-15T12:00:00Z")

    @Test
    fun autoModeShowsWeeklyAlarmsWhenNoDatedScheduleExists() {
        val weekdayAlarm = AlarmEntity(
            id = 1,
            hour = 7,
            minute = 30,
            title = "平日起床",
            isEnabled = true,
            isRecurring = true,
            repeatDays = listOf(1, 2, 3, 4, 5),
        )
        assertFalse(CalendarSchedulePlanner.hasAnyDatedSchedule(listOf(weekdayAlarm), emptyList()))

        val entries = CalendarSchedulePlanner.buildMonthEntries(
            yearMonth = dec2026,
            alarms = listOf(weekdayAlarm),
            folders = emptyList(),
            filterMode = CalendarSchedulePlanner.FilterMode.AUTO,
            now = nowDec15Noon,
            zone = utc,
        )

        // 2026-12-14 is Monday, 2026-12-19 is Saturday
        assertEquals(1, entries[LocalDate.of(2026, 12, 14)]?.size)
        assertEquals(CalendarSchedulePlanner.EntrySource.WEEKLY_RECURRING, entries[LocalDate.of(2026, 12, 14)]?.first()?.source)
        assertTrue(entries[LocalDate.of(2026, 12, 19)].isNullOrEmpty())
    }

    @Test
    fun autoModeSwitchesToDatedOnlyOnceDatedAlarmOrShiftGroupExists() {
        val weekdayAlarm = AlarmEntity(
            id = 1,
            hour = 7,
            minute = 30,
            title = "平日固定",
            isEnabled = true,
            isRecurring = true,
            repeatDays = listOf(1, 2, 3, 4, 5),
        )
        val datedEvent = AlarmEntity(
            id = 2,
            hour = 9,
            minute = 0,
            title = "牙醫",
            isEnabled = true,
            scheduledDates = listOf("2026-12-10", "2026-12-20"),
            keepAfterRinging = true,
        )
        val shiftGroup = FolderEntity(
            id = 10,
            name = "早班",
            color = "#FF9800",
            isEnabled = false,
            autoScheduleEnabled = true,
            autoScheduleMode = FolderScheduleEngine.MODE_DATES,
            autoActiveDates = listOf("2026-12-20", "2026-12-21"),
        )
        val shiftAlarm = AlarmEntity(
            id = 3,
            hour = 6,
            minute = 15,
            title = "出門",
            isEnabled = true,
            isRecurring = true,
            repeatDays = listOf(1, 2, 3, 4, 5, 6, 7),
            folderId = 10L,
        )

        val alarms = listOf(weekdayAlarm, datedEvent, shiftAlarm)
        val folders = listOf(shiftGroup)

        assertTrue(CalendarSchedulePlanner.hasAnyDatedSchedule(alarms, folders))
        assertTrue(CalendarSchedulePlanner.isShowingDatedOnly(alarms, folders, CalendarSchedulePlanner.FilterMode.AUTO))

        val autoEntries = CalendarSchedulePlanner.buildMonthEntries(
            yearMonth = dec2026,
            alarms = alarms,
            folders = folders,
            filterMode = CalendarSchedulePlanner.FilterMode.AUTO,
            now = nowDec15Noon,
            zone = utc,
        )

        // Monday Dec 14 has NO dated schedule -> suppressed by smart declutter
        assertTrue(autoEntries[LocalDate.of(2026, 12, 14)].isNullOrEmpty())

        // Past dated alarm on Dec 10 is preserved as history with isPast=true
        val dec10 = autoEntries[LocalDate.of(2026, 12, 10)].orEmpty()
        assertEquals(1, dec10.size)
        assertTrue(dec10.first().isPast)

        // Dec 20 has both shift group alarm (06:15) and standalone dated event (09:00), sorted chronologically
        val dec20 = autoEntries[LocalDate.of(2026, 12, 20)].orEmpty()
        assertEquals(2, dec20.size)
        assertEquals(6, dec20[0].alarm.hour)
        assertEquals(CalendarSchedulePlanner.EntrySource.DATED_GROUP, dec20[0].source)
        assertEquals("#FF9800", dec20[0].accentColorHex)
        assertEquals(9, dec20[1].alarm.hour)
        assertEquals(CalendarSchedulePlanner.EntrySource.DATED_ALARM, dec20[1].source)
        assertFalse(dec20[1].isPast)

        // Switching filterMode to ALL brings back the weekly recurring alarm on Monday Dec 14
        val allEntries = CalendarSchedulePlanner.buildMonthEntries(
            yearMonth = dec2026,
            alarms = alarms,
            folders = folders,
            filterMode = CalendarSchedulePlanner.FilterMode.ALL,
            now = nowDec15Noon,
            zone = utc,
        )
        assertEquals(1, allEntries[LocalDate.of(2026, 12, 14)]?.size)
    }
}
