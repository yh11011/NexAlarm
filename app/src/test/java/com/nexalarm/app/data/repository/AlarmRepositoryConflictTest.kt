package com.nexalarm.app.data.repository

import com.nexalarm.app.data.model.AlarmEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRepositoryConflictTest {

    @Test
    fun sameTimeOnDifferentDatesDoesNotConflict() {
        val dec25 = AlarmEntity(id = 1, hour = 8, minute = 0, scheduledDates = listOf("2026-12-25"))
        val dec26 = AlarmEntity(id = 2, hour = 8, minute = 0, scheduledDates = listOf("2026-12-26"))
        assertFalse(AlarmRepository.isTimeConflict(dec25, dec26))
    }

    @Test
    fun sameTimeWithOverlappingDatesConflicts() {
        val a = AlarmEntity(id = 1, hour = 8, minute = 0, scheduledDates = listOf("2026-12-25", "2026-12-27"))
        val b = AlarmEntity(id = 2, hour = 8, minute = 0, scheduledDates = listOf("2026-12-27", "2026-12-29"))
        assertTrue(AlarmRepository.isTimeConflict(a, b))
    }

    @Test
    fun datedAlarmDoesNotConflictWithUndatedAlarm() {
        val undated = AlarmEntity(id = 1, hour = 8, minute = 0, isRecurring = true, repeatDays = listOf(1, 2, 3, 4, 5))
        val dated = AlarmEntity(id = 2, hour = 8, minute = 0, scheduledDates = listOf("2026-12-25"))
        assertFalse(AlarmRepository.isTimeConflict(dated, undated))
    }

    @Test
    fun undatedAlarmsInSameFolderStillConflict() {
        val a = AlarmEntity(id = 1, hour = 7, minute = 0, folderId = 3L)
        val b = AlarmEntity(id = 2, hour = 7, minute = 0, folderId = 3L)
        assertTrue(AlarmRepository.isTimeConflict(a, b))
    }
}
