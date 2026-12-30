package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleGroupDuplicatorTest {
    @Test
    fun `copy preserves member enabled states in a disabled group and activates enabled members when turned on`() {
        val source = FolderEntity(id = 7, name = "Work", isEnabled = true)
        val alarms = listOf(
            AlarmEntity(id = 11, hour = 8, minute = 0, isEnabled = true, folderId = 7, clientId = "first"),
            AlarmEntity(id = 12, hour = 9, minute = 30, isEnabled = false, folderId = 7, clientId = "second"),
        )

        val result = ScheduleGroupDuplicator.copy(source, alarms, "Work copy", 8, now = 1234)

        assertEquals(8L, result.folder.id)
        assertEquals("Work copy", result.folder.name)
        assertFalse(result.folder.isEnabled)
        assertEquals(2, result.alarms.size)
        assertTrue(result.alarms[0].isEnabled)
        assertFalse(result.alarms[1].isEnabled)
        result.alarms.forEachIndexed { index, alarm ->
            assertEquals(0L, alarm.id)
            assertEquals(8L, alarm.folderId)
            assertEquals(alarms[index].isEnabled, alarm.isEnabled)
            assertEquals(1234, alarm.createdAt)
            assertEquals(1234, alarm.updatedAt)
            assertNotEquals(alarms[index].clientId, alarm.clientId)
        }

        // While the copied group master switch is OFF, none of its members are effectively active
        assertTrue(ScheduleGroupPlanner.activeAlarms(result.alarms, listOf(result.folder)).isEmpty())

        // Once the copied group master switch is turned ON, originally enabled members immediately become active
        val enabledCopyGroup = result.folder.copy(isEnabled = true)
        assertEquals(
            listOf(result.alarms[0]),
            ScheduleGroupPlanner.activeAlarms(result.alarms, listOf(enabledCopyGroup)),
        )
    }
}
