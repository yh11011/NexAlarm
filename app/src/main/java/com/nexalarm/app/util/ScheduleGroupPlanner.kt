package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity

/** A schedule group is the single source of truth for all member alarms. */
sealed interface ScheduleCommand {
    data class Schedule(val alarm: AlarmEntity) : ScheduleCommand
    data class Cancel(val alarm: AlarmEntity) : ScheduleCommand
}

data class AlarmStatusPartition(
    val active: List<AlarmEntity>,
    val inactive: List<AlarmEntity>,
)

data class FolderStatusPartition(
    val active: List<FolderEntity>,
    val inactive: List<FolderEntity>,
)

object ScheduleGroupPlanner {
    fun plan(alarms: List<AlarmEntity>, groupEnabled: Boolean): List<ScheduleCommand> =
        if (groupEnabled) {
            alarms.map { alarm -> ScheduleCommand.Schedule(alarm.copy(isEnabled = true)) }
        } else {
            alarms.map(ScheduleCommand::Cancel)
        }

    fun activeAlarms(
        alarms: List<AlarmEntity>,
        groups: List<FolderEntity>
    ): List<AlarmEntity> {
        val groupState = groups.associate { it.id to it.isEnabled }
        return alarms.filter { alarm ->
            if (alarm.folderId == null) {
                alarm.isEnabled
            } else {
                groupState[alarm.folderId] ?: false
            }
        }
    }

    /** IDs of active (non-system, non-deleted) user-created schedule groups. */
    fun userGroupIds(groups: List<FolderEntity>): Set<Long> =
        groups.asSequence()
            .filter { !it.isSystem && !it.isDeleted }
            .map { it.id }
            .toSet()

    /** Alarms not belonging to any user-created schedule group (includes legacy system-folder alarms). */
    fun standaloneAlarms(
        alarms: List<AlarmEntity>,
        groups: List<FolderEntity>,
    ): List<AlarmEntity> {
        val groupIds = userGroupIds(groups)
        return alarms.filter { alarm -> alarm.folderId == null || alarm.folderId !in groupIds }
    }

    /** Alarms assigned to a user-created schedule group. */
    fun groupAlarms(
        alarms: List<AlarmEntity>,
        groups: List<FolderEntity>,
    ): List<AlarmEntity> {
        val groupIds = userGroupIds(groups)
        return alarms.filter { alarm -> alarm.folderId != null && alarm.folderId in groupIds }
    }

    fun partitionAlarmsByEnabled(alarms: List<AlarmEntity>): AlarmStatusPartition {
        val (active, inactive) = alarms.partition { it.isEnabled }
        return AlarmStatusPartition(active = active, inactive = inactive)
    }

    fun partitionFoldersByEnabled(groups: List<FolderEntity>): FolderStatusPartition {
        val userGroups = groups.filter { !it.isSystem && !it.isDeleted }
        val (active, inactive) = userGroups.partition { it.isEnabled }
        return FolderStatusPartition(active = active, inactive = inactive)
    }
}
