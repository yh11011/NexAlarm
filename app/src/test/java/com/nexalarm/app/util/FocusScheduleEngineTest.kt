package com.nexalarm.app.util

import com.nexalarm.app.data.model.FocusSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FocusScheduleEngineTest {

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

    // 2026-12-07 is Monday, 2026-12-11 is Friday, 2026-12-12 is Saturday, 2026-12-13 is Sunday

    @Test
    fun sameDayWeekdayScheduleActiveInsideWindowOnly() {
        val schedule = FocusSchedule(
            id = "work",
            label = "早會",
            startHour = 9,
            startMinute = 0,
            endHour = 12,
            endMinute = 0,
            repeatDays = FocusSchedule.WEEKDAYS,
            isEnabled = true,
        )

        // Monday 08:59 -> inactive
        assertFalse(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 7, 8, 59), taipei))
        // Monday 09:00 -> active (inclusive start)
        assertTrue(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 7, 9, 0), taipei))
        // Monday 11:59 -> active
        assertTrue(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 7, 11, 59), taipei))
        // Monday 12:00 -> inactive (exclusive end)
        assertFalse(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 7, 12, 0), taipei))
        // Saturday 10:00 -> inactive
        assertFalse(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 12, 10, 0), taipei))
    }

    @Test
    fun overnightScheduleSpansIntoNextDayAcrossWeekBoundary() {
        // Sunday night 22:00 -> Monday morning 07:00
        val schedule = FocusSchedule(
            id = "night",
            startHour = 22,
            startMinute = 0,
            endHour = 7,
            endMinute = 0,
            repeatDays = setOf(7), // Sunday only
            isEnabled = true,
        )

        assertTrue(schedule.isOvernight)
        // Sunday 21:59 -> inactive
        assertFalse(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 13, 21, 59), taipei))
        // Sunday 22:00 -> active
        assertTrue(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 13, 22, 0), taipei))
        // Monday 03:00 (2026-12-14) -> active
        assertTrue(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 14, 3, 0), taipei))
        // Monday 07:00 -> inactive
        assertFalse(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 14, 7, 0), taipei))
        // Tuesday 03:00 -> inactive
        assertFalse(FocusScheduleEngine.isAnyScheduleActive(listOf(schedule), timeOf(2026, 12, 15, 3, 0), taipei))
    }

    @Test
    fun overlappingSchedulesStayActiveUntilLastEnds() {
        val morning = FocusSchedule(
            id = "a",
            startHour = 9,
            startMinute = 0,
            endHour = 12,
            endMinute = 0,
            repeatDays = FocusSchedule.ALL_DAYS,
        )
        val midday = FocusSchedule(
            id = "b",
            startHour = 11,
            startMinute = 30,
            endHour = 14,
            endMinute = 0,
            repeatDays = FocusSchedule.ALL_DAYS,
        )

        // At 11:45, next transition is 12:00 (end of A), but B is still active so targetActive remains true
        val transitionAtNoon = FocusScheduleEngine.nextTransitionAfter(
            listOf(morning, midday),
            timeOf(2026, 12, 7, 11, 45),
            taipei,
        )
        assertNotNull(transitionAtNoon)
        assertEquals(timeOf(2026, 12, 7, 12, 0), transitionAtNoon!!.triggerAtMillis)
        assertTrue(transitionAtNoon.targetActive)

        // At 12:00, next transition is 14:00 with targetActive = false
        val transitionAtTwo = FocusScheduleEngine.nextTransitionAfter(
            listOf(morning, midday),
            timeOf(2026, 12, 7, 12, 0),
            taipei,
        )
        assertNotNull(transitionAtTwo)
        assertEquals(timeOf(2026, 12, 7, 14, 0), transitionAtTwo!!.triggerAtMillis)
        assertFalse(transitionAtTwo.targetActive)
    }

    @Test
    fun manualOverridePreservedUntilNextBoundaryThenAutoResumes() {
        val schedule = FocusSchedule(
            id = "work",
            startHour = 9,
            startMinute = 0,
            endHour = 12,
            endMinute = 0,
            repeatDays = FocusSchedule.WEEKDAYS,
        )

        // User manually turned Focus Mode OFF at 10:30 (inside 09:00-12:00)
        val manualToggleAt = timeOf(2026, 12, 7, 10, 30)

        // At 11:00, no boundary was crossed after 10:30 -> stays OFF
        val stateAt11 = FocusScheduleEngine.resolveEffectiveState(
            currentManualState = false,
            lastEvaluatedAtMillis = manualToggleAt,
            schedules = listOf(schedule),
            nowMillis = timeOf(2026, 12, 7, 11, 0),
            timeZone = taipei,
        )
        assertFalse(stateAt11)

        // Next morning Tuesday 09:05 -> crossed Tuesday 09:00 start boundary -> turns ON automatically
        val stateTueMorning = FocusScheduleEngine.resolveEffectiveState(
            currentManualState = false,
            lastEvaluatedAtMillis = manualToggleAt,
            schedules = listOf(schedule),
            nowMillis = timeOf(2026, 12, 8, 9, 5),
            timeZone = taipei,
        )
        assertTrue(stateTueMorning)
    }

    @Test
    fun disabledAndZeroLengthSchedulesProduceNoTransitions() {
        val disabled = FocusSchedule(
            id = "off",
            startHour = 9,
            startMinute = 0,
            endHour = 12,
            endMinute = 0,
            isEnabled = false,
        )
        val sameTime = FocusSchedule(
            id = "zero",
            startHour = 10,
            startMinute = 0,
            endHour = 10,
            endMinute = 0,
            isEnabled = true,
        )

        assertFalse(sameTime.isValid)
        assertNull(
            FocusScheduleEngine.nextTransitionAfter(
                listOf(disabled, sameTime),
                timeOf(2026, 12, 7, 8, 0),
                taipei,
            )
        )
    }

    @Test
    fun jsonRoundTripPreservesAllScheduleFields() {
        val original = listOf(
            FocusSchedule(
                id = "s1",
                label = "開會",
                startHour = 9,
                startMinute = 30,
                endHour = 11,
                endMinute = 45,
                repeatDays = setOf(1, 3, 5),
                isEnabled = true,
            ),
            FocusSchedule(
                id = "s2",
                label = "",
                startHour = 22,
                startMinute = 0,
                endHour = 7,
                endMinute = 0,
                repeatDays = FocusSchedule.ALL_DAYS,
                isEnabled = false,
            ),
        )

        val serialized = FocusSchedule.listToJsonString(original)
        val restored = FocusSchedule.listFromJsonString(serialized)
        assertEquals(original, restored)
    }

    @Test
    fun earlyFireWithinGraceWindowAppliesEndBoundaryAndAdvancesToNextDay() {
        val schedule = FocusSchedule(
            id = "class",
            label = "上課",
            startHour = 8,
            startMinute = 0,
            endHour = 16,
            endMinute = 0,
            repeatDays = FocusSchedule.WEEKDAYS,
            isEnabled = true,
        )

        val expectedEnd = timeOf(2026, 12, 7, 16, 0) // Monday 16:00:00.000
        val actualEarlyFire = expectedEnd - 20L // Monday 15:59:59.980
        val effectiveNow = FocusScheduleEngine.effectiveNowForScheduledTrigger(actualEarlyFire, expectedEnd)

        assertEquals(expectedEnd, effectiveNow)

        val resolved = FocusScheduleEngine.resolveEffectiveState(
            currentManualState = true,
            lastEvaluatedAtMillis = timeOf(2026, 12, 7, 8, 0),
            schedules = listOf(schedule),
            nowMillis = effectiveNow,
            timeZone = taipei,
        )
        assertFalse(resolved)

        val next = FocusScheduleEngine.nextTransitionAfter(listOf(schedule), effectiveNow, taipei)
        assertNotNull(next)
        assertEquals(timeOf(2026, 12, 8, 8, 0), next!!.triggerAtMillis)
        assertTrue(next.targetActive)
    }

    @Test
    fun earlyFireOutsideGraceWindowDoesNotPrematurelyTrigger() {
        val expectedEnd = timeOf(2026, 12, 7, 16, 0)
        val tenSecondsEarly = expectedEnd - 10_000L

        assertEquals(
            tenSecondsEarly,
            FocusScheduleEngine.effectiveNowForScheduledTrigger(tenSecondsEarly, expectedEnd),
        )
    }

    @Test
    fun missedMorningBoundaryRecoveredAtMiddayStillTurnsOffAtFourPm() {
        val schedule = FocusSchedule(
            id = "class",
            label = "上課",
            startHour = 8,
            startMinute = 0,
            endHour = 16,
            endMinute = 0,
            repeatDays = FocusSchedule.WEEKDAYS,
            isEnabled = true,
        )

        val midday = timeOf(2026, 12, 7, 10, 0)
        val recoveredAtMidday = FocusScheduleEngine.resolveEffectiveState(
            currentManualState = false,
            lastEvaluatedAtMillis = 0L,
            schedules = listOf(schedule),
            nowMillis = midday,
            timeZone = taipei,
        )
        assertTrue(recoveredAtMidday)

        val fourPm = timeOf(2026, 12, 7, 16, 0)
        val atFourPm = FocusScheduleEngine.resolveEffectiveState(
            currentManualState = recoveredAtMidday,
            lastEvaluatedAtMillis = midday,
            schedules = listOf(schedule),
            nowMillis = fourPm,
            timeZone = taipei,
        )
        assertFalse(atFourPm)
    }
}
