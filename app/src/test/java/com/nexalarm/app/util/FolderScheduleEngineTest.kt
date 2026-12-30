package com.nexalarm.app.util

import com.nexalarm.app.data.model.FolderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FolderScheduleEngineTest {

    private val taipei = TimeZone.getTimeZone("Asia/Taipei")

    private fun timeOf(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(taipei).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // 2026-12-07 Monday .. 2026-12-11 Friday, 2026-12-12 Saturday, 2026-12-13 Sunday, 2026-12-14 Monday

    @Test
    fun weekdayAutoScheduleEnablesMonToFriAndDisablesWeekend() {
        val folder = FolderEntity(
            id = 1L,
            name = "工作日鬧鐘",
            isEnabled = false,
            autoScheduleEnabled = true,
            autoActiveDays = FolderScheduleEngine.WEEKDAYS,
            autoLastEvaluatedAt = 0L,
        )

        val mondayMorning = FolderScheduleEngine.evaluateFolder(folder, timeOf(2026, 12, 7, 7, 0), taipei)
        assertTrue(mondayMorning.shouldUpdate)
        assertTrue(mondayMorning.targetEnabled)

        val fridayNight = FolderScheduleEngine.evaluateFolder(folder, timeOf(2026, 12, 11, 23, 30), taipei)
        assertTrue(fridayNight.shouldUpdate)
        assertTrue(fridayNight.targetEnabled)

        val enabledFolder = folder.copy(isEnabled = true, autoLastEvaluatedAt = timeOf(2026, 12, 11, 9, 0))
        val saturdayMidnight = FolderScheduleEngine.evaluateFolder(enabledFolder, timeOf(2026, 12, 12, 0, 0), taipei)
        assertTrue(saturdayMidnight.shouldUpdate)
        assertFalse(saturdayMidnight.targetEnabled)

        val sundayNoon = FolderScheduleEngine.evaluateFolder(enabledFolder, timeOf(2026, 12, 13, 12, 0), taipei)
        assertTrue(sundayNoon.shouldUpdate)
        assertFalse(sundayNoon.targetEnabled)
    }

    @Test
    fun manualTogglePreservedForRemainderOfDayThenRestoresNextMidnight() {
        val wedMorningToggle = timeOf(2026, 12, 9, 8, 30)
        val manuallyDisabledOnWed = FolderEntity(
            id = 2L,
            name = "上課",
            isEnabled = false,
            autoScheduleEnabled = true,
            autoActiveDays = FolderScheduleEngine.WEEKDAYS,
            autoLastEvaluatedAt = wedMorningToggle,
        )

        val wedAfternoon = FolderScheduleEngine.evaluateFolder(
            manuallyDisabledOnWed,
            timeOf(2026, 12, 9, 15, 0),
            taipei,
        )
        assertFalse(wedAfternoon.shouldUpdate)
        assertFalse(wedAfternoon.targetEnabled)

        val thuMidnight = FolderScheduleEngine.evaluateFolder(
            manuallyDisabledOnWed,
            timeOf(2026, 12, 10, 0, 0),
            taipei,
        )
        assertTrue(thuMidnight.shouldUpdate)
        assertTrue(thuMidnight.targetEnabled)
    }

    @Test
    fun nextTransitionAfterSchedulesSaturdayMidnightFromFridayAndMondayMidnightFromSaturday() {
        val weekdayFolderOn = FolderEntity(
            id = 3L,
            name = "通勤",
            isEnabled = true,
            autoScheduleEnabled = true,
            autoActiveDays = FolderScheduleEngine.WEEKDAYS,
            autoLastEvaluatedAt = timeOf(2026, 12, 11, 0, 0),
        )
        val nextFromFriday = FolderScheduleEngine.nextTransitionAfter(
            listOf(weekdayFolderOn),
            timeOf(2026, 12, 11, 10, 0),
            taipei,
        )
        assertNotNull(nextFromFriday)
        assertEquals(timeOf(2026, 12, 12, 0, 0), nextFromFriday)

        val weekdayFolderOff = weekdayFolderOn.copy(
            isEnabled = false,
            autoLastEvaluatedAt = timeOf(2026, 12, 12, 0, 0),
        )
        val nextFromSaturday = FolderScheduleEngine.nextTransitionAfter(
            listOf(weekdayFolderOff),
            timeOf(2026, 12, 12, 9, 0),
            taipei,
        )
        assertNotNull(nextFromSaturday)
        assertEquals(timeOf(2026, 12, 14, 0, 0), nextFromSaturday)
    }

    @Test
    fun nextTransitionAfterSchedulesNextMidnightWhenManuallyOverridden() {
        val overriddenWed = FolderEntity(
            id = 4L,
            name = "平日",
            isEnabled = false,
            autoScheduleEnabled = true,
            autoActiveDays = FolderScheduleEngine.WEEKDAYS,
            autoLastEvaluatedAt = timeOf(2026, 12, 9, 8, 30),
        )
        val next = FolderScheduleEngine.nextTransitionAfter(
            listOf(overriddenWed),
            timeOf(2026, 12, 9, 8, 30),
            taipei,
        )
        assertEquals(timeOf(2026, 12, 10, 0, 0), next)
    }

    @Test
    fun earlyFireWithinGraceWindowTriggersMidnightTransition() {
        val expectedMidnight = timeOf(2026, 12, 12, 0, 0)
        val earlyFire = expectedMidnight - 120L
        val effectiveNow = FolderScheduleEngine.effectiveNowForScheduledTrigger(earlyFire, expectedMidnight)
        assertEquals(expectedMidnight, effectiveNow)

        val folder = FolderEntity(
            id = 5L,
            name = "平日",
            isEnabled = true,
            autoScheduleEnabled = true,
            autoActiveDays = FolderScheduleEngine.WEEKDAYS,
            autoLastEvaluatedAt = timeOf(2026, 12, 11, 0, 0),
        )
        val eval = FolderScheduleEngine.evaluateFolder(folder, effectiveNow, taipei)
        assertTrue(eval.shouldUpdate)
        assertFalse(eval.targetEnabled)
    }

    @Test
    fun disabledOrSystemFoldersAreIgnoredAndProduceNullTransition() {
        val manual = FolderEntity(id = 1L, name = "手動", isEnabled = true, autoScheduleEnabled = false)
        val system = FolderEntity(id = 2L, name = "系統", isSystem = true, autoScheduleEnabled = true, autoActiveDays = FolderScheduleEngine.WEEKDAYS)
        val emptyDays = FolderEntity(id = 3L, name = "空白", isEnabled = true, autoScheduleEnabled = true, autoActiveDays = emptyList())
        val allDaysEnabled = FolderEntity(id = 4L, name = "每天", isEnabled = true, autoScheduleEnabled = true, autoActiveDays = FolderScheduleEngine.ALL_DAYS)

        assertNull(
            FolderScheduleEngine.nextTransitionAfter(
                listOf(manual, system, emptyDays, allDaysEnabled),
                timeOf(2026, 12, 7, 10, 0),
                taipei,
            )
        )
    }

    @Test
    fun dateModeAutoScheduleEnablesOnSpecificShiftDatesAndTransitionsAcrossMonths() {
        val shiftFolder = FolderEntity(
            id = 10L,
            name = "早班",
            isEnabled = false,
            autoScheduleEnabled = true,
            autoScheduleMode = FolderScheduleEngine.MODE_DATES,
            autoActiveDates = listOf("2026-12-25", "2026-12-26", "2027-02-10"),
            autoLastEvaluatedAt = 0L,
        )

        // Dec 24: not a shift day -> disabled
        val dec24Eval = FolderScheduleEngine.evaluateFolder(shiftFolder, timeOf(2026, 12, 24, 9, 0), taipei)
        assertTrue(dec24Eval.shouldUpdate)
        assertFalse(dec24Eval.targetEnabled)

        // Next transition from Dec 24 -> Dec 25 00:00 (enable)
        val nextOnDec25 = FolderScheduleEngine.nextTransitionAfter(
            listOf(shiftFolder.copy(isEnabled = false, autoLastEvaluatedAt = timeOf(2026, 12, 24, 0, 0))),
            timeOf(2026, 12, 24, 9, 0),
            taipei,
        )
        assertEquals(timeOf(2026, 12, 25, 0, 0), nextOnDec25)

        // Dec 25: active shift day -> enabled
        val dec25Eval = FolderScheduleEngine.evaluateFolder(shiftFolder, timeOf(2026, 12, 25, 6, 0), taipei)
        assertTrue(dec25Eval.shouldUpdate)
        assertTrue(dec25Eval.targetEnabled)

        // Dec 25 & Dec 26 are consecutive active days -> next transition is Dec 27 00:00 (disable)
        val nextOffDec27 = FolderScheduleEngine.nextTransitionAfter(
            listOf(shiftFolder.copy(isEnabled = true, autoLastEvaluatedAt = timeOf(2026, 12, 25, 0, 0))),
            timeOf(2026, 12, 25, 9, 0),
            taipei,
        )
        assertEquals(timeOf(2026, 12, 27, 0, 0), nextOffDec27)

        // After Dec 27 (off) -> next transition jumps across months to 2027-02-10 00:00!
        val nextCrossMonth = FolderScheduleEngine.nextTransitionAfter(
            listOf(shiftFolder.copy(isEnabled = false, autoLastEvaluatedAt = timeOf(2026, 12, 27, 0, 0))),
            timeOf(2026, 12, 27, 9, 0),
            taipei,
        )
        assertEquals(timeOf(2027, 2, 10, 0, 0), nextCrossMonth)

        // Manual override on Dec 24 (turned ON manually) restores at Dec 25 00:00? Dec 25 is desired ON so stays ON until Dec 27 00:00
        // Manual override on Dec 25 (turned OFF manually) restores at Dec 26 00:00 (desired ON)
        val manuallyOffOnDec25 = shiftFolder.copy(isEnabled = false, autoLastEvaluatedAt = timeOf(2026, 12, 25, 8, 0))
        val restoreOnDec26 = FolderScheduleEngine.nextTransitionAfter(
            listOf(manuallyOffOnDec25),
            timeOf(2026, 12, 25, 8, 0),
            taipei,
        )
        assertEquals(timeOf(2026, 12, 26, 0, 0), restoreOnDec26)
    }

    @Test
    fun manualToggleAdvancesAutoEvalPreventsSameDayRollbackAndRecomputesNextTransition() {
        // Case 1: 週日加班（平日群組週日原關閉，手動開啟後當日不被反殺，且下次自動切換落到下週六 00:00）
        val sundayMorning = timeOf(2026, 12, 13, 8, 0)
        val weekdayFolderOffOnSunday = FolderEntity(
            id = 20L,
            name = "平日上班",
            isEnabled = false,
            autoScheduleEnabled = true,
            autoActiveDays = FolderScheduleEngine.WEEKDAYS,
            autoLastEvaluatedAt = timeOf(2026, 12, 12, 0, 0),
        )
        val sundayOvertime = FolderScheduleEngine.applyManualToggle(weekdayFolderOffOnSunday, sundayMorning)
        assertTrue(sundayOvertime.isEnabled)
        assertEquals(sundayMorning, sundayOvertime.updatedAt)
        assertEquals(sundayMorning, sundayOvertime.autoLastEvaluatedAt)

        // 同日稍後（週日 14:00）不得被自動排程反殺回關閉
        val sundayAfternoonEval = FolderScheduleEngine.evaluateFolder(
            sundayOvertime,
            timeOf(2026, 12, 13, 14, 0),
            taipei,
        )
        assertFalse(sundayAfternoonEval.shouldUpdate)
        assertTrue(sundayAfternoonEval.targetEnabled)

        // 週一 00:00 原本就該開（無狀態切換），因此下次切換重算為下週六 2026-12-19 00:00
        val nextAfterSundayOvertime = FolderScheduleEngine.nextTransitionAfter(
            listOf(sundayOvertime),
            sundayMorning,
            taipei,
        )
        assertEquals(timeOf(2026, 12, 19, 0, 0), nextAfterSundayOvertime)

        // Case 2: 週一請假（平日群組週一原開啟，手動關閉後當日不被反殺，且立刻重算為週二 00:00 復原開啟）
        val mondayMorning = timeOf(2026, 12, 7, 7, 30)
        val weekdayFolderOnMonday = FolderEntity(
            id = 21L,
            name = "平日上班",
            isEnabled = true,
            autoScheduleEnabled = true,
            autoActiveDays = FolderScheduleEngine.WEEKDAYS,
            autoLastEvaluatedAt = timeOf(2026, 12, 7, 0, 0),
        )
        val mondayLeave = FolderScheduleEngine.applyManualToggle(weekdayFolderOnMonday, mondayMorning)
        assertFalse(mondayLeave.isEnabled)
        assertEquals(mondayMorning, mondayLeave.autoLastEvaluatedAt)

        val mondayNoonEval = FolderScheduleEngine.evaluateFolder(
            mondayLeave,
            timeOf(2026, 12, 7, 12, 0),
            taipei,
        )
        assertFalse(mondayNoonEval.shouldUpdate)
        assertFalse(mondayNoonEval.targetEnabled)

        val nextRestoreTuesday = FolderScheduleEngine.nextTransitionAfter(
            listOf(mondayLeave),
            mondayMorning,
            taipei,
        )
        assertEquals(timeOf(2026, 12, 8, 0, 0), nextRestoreTuesday)
    }
}
