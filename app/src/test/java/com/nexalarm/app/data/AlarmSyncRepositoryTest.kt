package com.nexalarm.app.data

import com.nexalarm.app.data.model.AlarmEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmSyncRepositoryTest {

    @Test
    fun `alarmToJson includes ringtoneUri`() {
        val alarm = AlarmEntity(
            id = 1,
            hour = 7,
            minute = 30,
            title = "Morning",
            ringtoneUri = "content://media/internal/audio/media/42"
        )

        val json = AlarmSyncRepository.alarmToJson(alarm)

        assertEquals("content://media/internal/audio/media/42", json.getString("ringtoneUri"))
    }

    @Test
    fun `jsonToAlarm restores ringtoneUri and nullable folderId`() {
        val json = AlarmSyncRepository.alarmToJson(
            AlarmEntity(
                id = 2,
                hour = 22,
                minute = 15,
                title = "Sleep",
                folderId = null,
                ringtoneUri = "__silent__"
            )
        )

        val alarm = AlarmSyncRepository.jsonToAlarm(
            json = json,
            clientId = "client-1",
            updatedAt = 1234L
        )

        assertEquals("__silent__", alarm.ringtoneUri)
        assertEquals(null, alarm.folderId)
    }

    @Test
    fun `jsonToAlarm falls back when ringtoneUri is absent`() {
        val json = AlarmSyncRepository.alarmToJson(
            AlarmEntity(
                id = 3,
                hour = 6,
                minute = 0,
                title = "Run"
            )
        ).apply {
            remove("ringtoneUri")
        }

        val alarm = AlarmSyncRepository.jsonToAlarm(
            json = json,
            clientId = "client-2",
            updatedAt = 5678L
        )

        assertTrue(alarm.ringtoneUri.isEmpty())
    }

    @Test
    fun `alarmToJson and jsonToAlarm round-trip scheduledDates and backward-compatible scheduledDate`() {
        val original = AlarmEntity(
            id = 4,
            hour = 9,
            minute = 0,
            title = "Dentist & Review",
            scheduledDate = "2027-01-05",
            scheduledDates = listOf("2027-01-05", "2027-01-12", "2027-01-19"),
            keepAfterRinging = true,
        )
        val json = AlarmSyncRepository.alarmToJson(original)
        val restored = AlarmSyncRepository.jsonToAlarm(json, clientId = "c-multi", updatedAt = 9999L)

        assertEquals(listOf("2027-01-05", "2027-01-12", "2027-01-19"), restored.scheduledDates)
        assertEquals("2027-01-05", restored.scheduledDate)
        assertTrue(restored.keepAfterRinging)

        // Legacy payload without scheduledDates falls back to scheduledDate
        json.remove("scheduledDates")
        val legacyRestored = AlarmSyncRepository.jsonToAlarm(json, clientId = "c-legacy", updatedAt = 9999L)
        assertEquals(listOf("2027-01-05"), legacyRestored.effectiveScheduledDates())
    }

    @Test
    fun `folderToJson and jsonToFolder round-trip date shift schedule`() {
        val folder = com.nexalarm.app.data.model.FolderEntity(
            id = 7,
            name = "早班",
            color = "#FF9800",
            emoji = "sun",
            autoScheduleEnabled = true,
            autoScheduleMode = com.nexalarm.app.util.FolderScheduleEngine.MODE_DATES,
            autoActiveDates = listOf("2027-01-02", "2027-01-04"),
        )
        val json = AlarmSyncRepository.folderToJson(folder)
        val restored = AlarmSyncRepository.jsonToFolder(json, clientId = "f-1", updatedAt = 12345L)

        assertTrue(restored.autoScheduleEnabled)
        assertEquals(com.nexalarm.app.util.FolderScheduleEngine.MODE_DATES, restored.autoScheduleMode)
        assertEquals(listOf("2027-01-02", "2027-01-04"), restored.autoActiveDates)
    }
}
