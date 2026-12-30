package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleGroupPlannerTest {

    @Test
    fun `disabling a schedule group cancels every member`() {
        val alarms = listOf(
            alarm(id = 1, isEnabled = true),
            alarm(id = 2, isEnabled = false),
            alarm(id = 3, isEnabled = true)
        )

        val commands = ScheduleGroupPlanner.plan(alarms, groupEnabled = false)

        assertEquals(
            listOf(
                ScheduleCommand.Cancel(alarms[0]),
                ScheduleCommand.Cancel(alarms[1]),
                ScheduleCommand.Cancel(alarms[2])
            ),
            commands
        )
    }

    @Test
    fun `enabling a schedule group schedules only personally enabled members`() {
        val active = alarm(id = 1, isEnabled = true)
        val paused = alarm(id = 2, isEnabled = false)

        val commands = ScheduleGroupPlanner.plan(listOf(active, paused), groupEnabled = true)

        assertEquals(
            listOf(
                ScheduleCommand.Schedule(active),
                ScheduleCommand.Cancel(paused),
            ),
            commands,
        )
    }

    @Test
    fun `activeAlarms requires both member isEnabled and folder isEnabled`() {
        val enabledMember = alarm(id = 3, isEnabled = true)
        val pausedMember = alarm(id = 4, isEnabled = false)
        val enabledGroup = FolderEntity(id = 99, name = "Shift", isEnabled = true)
        val disabledGroup = FolderEntity(id = 99, name = "Shift", isEnabled = false)

        assertEquals(
            listOf(enabledMember),
            ScheduleGroupPlanner.activeAlarms(listOf(enabledMember, pausedMember), listOf(enabledGroup)),
        )
        assertEquals(
            emptyList<AlarmEntity>(),
            ScheduleGroupPlanner.activeAlarms(listOf(enabledMember, pausedMember), listOf(disabledGroup)),
        )
    }

    @Test
    fun `next alarm candidates exclude personally disabled members and disabled schedule groups`() {
        val standalone = AlarmEntity(id = 1, hour = 6, minute = 0, title = "Gym", isEnabled = true)
        val disabledGroupAlarm = alarm(id = 2, isEnabled = true)
        val activeGroupAlarm = alarm(id = 3, isEnabled = true).copy(folderId = 100)
        val pausedInActiveGroup = alarm(id = 4, isEnabled = false).copy(folderId = 100)
        val groups = listOf(
            FolderEntity(id = 99, name = "Night shift", isEnabled = false),
            FolderEntity(id = 100, name = "Day shift", isEnabled = true)
        )

        val candidates = ScheduleGroupPlanner.activeAlarms(
            alarms = listOf(standalone, disabledGroupAlarm, activeGroupAlarm, pausedInActiveGroup),
            groups = groups
        )

        assertEquals(listOf(standalone, activeGroupAlarm), candidates)
    }

    @Test
    fun `standaloneAlarms excludes user group alarms and keeps system folder alarms`() {
        val standalone = AlarmEntity(id = 1, hour = 6, minute = 0, isRecurring = false, folderId = null)
        val legacySystemAlarm = AlarmEntity(id = 2, hour = 7, minute = 0, isRecurring = true, folderId = 1)
        val userGroupAlarm = AlarmEntity(id = 3, hour = 8, minute = 0, isRecurring = true, folderId = 99)
        val deletedGroupAlarm = AlarmEntity(id = 4, hour = 9, minute = 0, isRecurring = true, folderId = 100)
        val groups = listOf(
            FolderEntity(id = 1, name = "重複鬧鐘", isSystem = true, isEnabled = true),
            FolderEntity(id = 99, name = "Work", isSystem = false, isEnabled = true),
            FolderEntity(id = 100, name = "Old", isSystem = false, isEnabled = true, isDeleted = true),
        )

        val result = ScheduleGroupPlanner.standaloneAlarms(
            alarms = listOf(standalone, legacySystemAlarm, userGroupAlarm, deletedGroupAlarm),
            groups = groups,
        )

        assertEquals(listOf(standalone, legacySystemAlarm, deletedGroupAlarm), result)
        assertEquals(
            listOf(userGroupAlarm),
            ScheduleGroupPlanner.groupAlarms(
                alarms = listOf(standalone, legacySystemAlarm, userGroupAlarm, deletedGroupAlarm),
                groups = groups,
            ),
        )
    }

    @Test
    fun `partitionAlarmsByEnabled splits active and inactive preserving order`() {
        val a1 = AlarmEntity(id = 1, hour = 6, minute = 0, isEnabled = true)
        val a2 = AlarmEntity(id = 2, hour = 7, minute = 0, isEnabled = false)
        val a3 = AlarmEntity(id = 3, hour = 8, minute = 0, isEnabled = true)
        val a4 = AlarmEntity(id = 4, hour = 9, minute = 0, isEnabled = false)

        val partition = ScheduleGroupPlanner.partitionAlarmsByEnabled(listOf(a1, a2, a3, a4))

        assertEquals(listOf(a1, a3), partition.active)
        assertEquals(listOf(a2, a4), partition.inactive)
    }

    @Test
    fun `partitionFoldersByEnabled ignores system and deleted groups`() {
        val sys = FolderEntity(id = 1, name = "System", isSystem = true, isEnabled = true)
        val active = FolderEntity(id = 2, name = "Work", isSystem = false, isEnabled = true)
        val inactive = FolderEntity(id = 3, name = "Holiday", isSystem = false, isEnabled = false)
        val deleted = FolderEntity(id = 4, name = "Deleted", isSystem = false, isEnabled = true, isDeleted = true)

        val partition = ScheduleGroupPlanner.partitionFoldersByEnabled(listOf(sys, active, inactive, deleted))

        assertEquals(listOf(active), partition.active)
        assertEquals(listOf(inactive), partition.inactive)
    }

    @Test
    fun `findNextAlarmSummary computes trigger once per active alarm and respects dual switch AND`() {
        val now = 1_000_000L
        val activeStandalone = AlarmEntity(id = 1, hour = 8, minute = 0, isEnabled = true)
        val disabledStandalone = AlarmEntity(id = 2, hour = 6, minute = 0, isEnabled = false)
        val disabledGroupMember = alarm(id = 3, isEnabled = true) // folderId = 99 (disabled)
        val activeGroupMember = alarm(id = 4, isEnabled = true).copy(folderId = 100)
        val pausedGroupMember = alarm(id = 5, isEnabled = false).copy(folderId = 100)
        val groups = listOf(
            FolderEntity(id = 99, name = "Off", isEnabled = false),
            FolderEntity(id = 100, name = "On", isEnabled = true),
        )
        val triggerMap = mapOf(
            1L to now + 3_600_000L,
            2L to now + 60_000L,
            3L to now + 30_000L,
            4L to now + 600_000L,
            5L to now + 10_000L,
        )
        val evalCounts = mutableMapOf<Long, Int>()

        val summary = ScheduleGroupPlanner.findNextAlarmSummary(
            alarms = listOf(activeStandalone, disabledStandalone, disabledGroupMember, activeGroupMember, pausedGroupMember),
            groups = groups,
            nowMs = now,
            triggerTimeProvider = { entity ->
                evalCounts[entity.id] = (evalCounts[entity.id] ?: 0) + 1
                triggerMap.getValue(entity.id)
            },
        )

        assertEquals(activeGroupMember, summary.next?.alarm)
        assertEquals(now + 600_000L, summary.next?.triggerAtMs)
        assertEquals(2, summary.activeFutureCount)
        assertEquals(mapOf(1L to 1, 4L to 1), evalCounts)
    }

    @Test
    fun `findNextAlarmSummary ignores deleted alarms deleted folders and past triggers`() {
        val now = 2_000_000L
        val deletedAlarm = AlarmEntity(id = 1, hour = 7, minute = 0, isEnabled = true, isDeleted = true)
        val pastAlarm = AlarmEntity(id = 2, hour = 7, minute = 30, isEnabled = true)
        val orphanInDeletedFolder = AlarmEntity(id = 3, hour = 8, minute = 0, isEnabled = true, folderId = 50)
        val deletedFolder = FolderEntity(id = 50, name = "Removed", isEnabled = false, isDeleted = true)

        val summary = ScheduleGroupPlanner.findNextAlarmSummary(
            alarms = listOf(deletedAlarm, pastAlarm, orphanInDeletedFolder),
            groups = listOf(deletedFolder),
            nowMs = now,
            triggerTimeProvider = { entity ->
                when (entity.id) {
                    2L -> now - 1_000L
                    3L -> now + 120_000L
                    else -> now + 1_000L
                }
            },
        )

        assertEquals(orphanInDeletedFolder, summary.next?.alarm)
        assertEquals(1, summary.activeFutureCount)
    }

    private fun alarm(id: Long, isEnabled: Boolean) = AlarmEntity(
        id = id,
        hour = 7,
        minute = 30,
        title = "Shift $id",
        isEnabled = isEnabled,
        folderId = 99
    )
}
