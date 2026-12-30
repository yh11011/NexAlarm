package com.nexalarm.app.util

import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.model.FolderEntity

/** Effective alarm activation follows the dual-switch AND contract: alarm.isEnabled && group.isEnabled. */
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

data class NextScheduledAlarm(
    val alarm: AlarmEntity,
    val triggerAtMs: Long,
)

data class NextAlarmSummary(
    val next: NextScheduledAlarm?,
    val activeFutureCount: Int,
)

object ScheduleGroupPlanner {
    fun plan(alarms: List<AlarmEntity>, groupEnabled: Boolean): List<ScheduleCommand> =
        if (groupEnabled) {
            alarms.map { alarm ->
                if (alarm.isEnabled) ScheduleCommand.Schedule(alarm) else ScheduleCommand.Cancel(alarm)
            }
        } else {
            alarms.map(ScheduleCommand::Cancel)
        }

    fun activeAlarms(
        alarms: List<AlarmEntity>,
        groups: List<FolderEntity>
    ): List<AlarmEntity> {
        val groupState = groups
            .filter { !it.isDeleted }
            .associate { it.id to it.isEnabled }
        return alarms.filter { alarm ->
            if (alarm.isDeleted || !alarm.isEnabled) {
                false
            } else if (alarm.folderId == null) {
                true
            } else {
                groupState[alarm.folderId] ?: true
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

    /**
     * Single source of truth for finding the earliest upcoming active alarm.
     * Strictly enforces dual-switch AND (`!alarm.isDeleted && alarm.isEnabled && folderEnabled`,
     * ignoring deleted folders) and evaluates [triggerTimeProvider] at most once per active alarm.
     */
    fun findNextAlarmSummary(
        alarms: List<AlarmEntity>,
        groups: List<FolderEntity>,
        nowMs: Long,
        triggerTimeProvider: (AlarmEntity) -> Long,
    ): NextAlarmSummary {
        val active = activeAlarms(alarms, groups)
        var earliest: NextScheduledAlarm? = null
        var futureCount = 0
        for (alarm in active) {
            val triggerAt = triggerTimeProvider(alarm)
            if (triggerAt > nowMs) {
                futureCount++
                if (earliest == null || triggerAt < earliest.triggerAtMs) {
                    earliest = NextScheduledAlarm(alarm = alarm, triggerAtMs = triggerAt)
                }
            }
        }
        return NextAlarmSummary(next = earliest, activeFutureCount = futureCount)
    }

    fun findNextAlarm(
        alarms: List<AlarmEntity>,
        groups: List<FolderEntity>,
        nowMs: Long,
        triggerTimeProvider: (AlarmEntity) -> Long,
    ): NextScheduledAlarm? =
        findNextAlarmSummary(alarms, groups, nowMs, triggerTimeProvider).next
}
