package com.nexalarm.app.data

import android.content.Context
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.util.AlarmScheduler

/** Shared Room and system-scheduler application for foreground and background synchronization. */
class AlarmSyncApplier(context: Context) {
    private val appContext = context.applicationContext
    private val db = NexAlarmDatabase.getDatabase(appContext)
    private val dao = db.alarmDao()
    private val folderDao = db.folderDao()
    private val scheduler = AlarmScheduler(context)

    suspend fun applyFolder(
        remote: ServerFolder,
        forceReschedule: Boolean = false
    ): Map<String, AlarmScheduler.ScheduleResult> {
        val local = folderDao.getByClientId(remote.clientId)
        if (local != null && local.updatedAt > remote.updatedAt) {
            return mapOf("folder:${remote.clientId}" to AlarmScheduler.ScheduleResult("superseded", reason = "Newer local version exists"))
        }
        if (remote.isDeleted) {
            if (local == null) return emptyMap()
            val affected = dao.getActiveAlarmsByFolder(local.id)
            dao.detachFolder(local.id, remote.updatedAt)
            folderDao.delete(local)
            return affected.associate { alarm ->
                val detached = alarm.copy(folderId = null, folderClientId = null, updatedAt = maxOf(alarm.updatedAt, remote.updatedAt))
                alarm.clientId to scheduler.schedule(detached, folderEnabled = true, folderUpdatedAt = 0L)
            }
        }
        if (local != null && local.updatedAt == remote.updatedAt && !forceReschedule) return emptyMap()
        val effectiveFolder = if (local != null && local.updatedAt == remote.updatedAt && forceReschedule) {
            // Same version already applied (e.g. /alarms/sync ran before /pending): preserve local auto-eval state
            if (local.hasActiveAutoSchedule) {
                val tz = com.nexalarm.app.util.FolderScheduleController.resolveTimeZone(SettingsManager(appContext))
                val now = System.currentTimeMillis()
                val eval = com.nexalarm.app.util.FolderScheduleEngine.evaluateFolder(local, now, tz)
                if (eval.shouldUpdate) {
                    folderDao.setEnabledWithAutoEval(
                        id = local.id,
                        enabled = eval.targetEnabled,
                        updatedAt = local.updatedAt,
                        autoLastEvaluatedAt = now,
                    )
                    local.copy(isEnabled = eval.targetEnabled, autoLastEvaluatedAt = now)
                } else {
                    local
                }
            } else {
                local
            }
        } else {
            val folder = AlarmSyncRepository.jsonToFolder(
                remote.data,
                remote.clientId,
                remote.updatedAt,
                local?.id ?: 0L,
                existingLocal = local,
            )
            val saved = if (local == null) {
                folder.copy(id = folderDao.insert(folder))
            } else {
                folder.also { folderDao.update(it) }
            }
            val autoScheduleChanged = saved.autoScheduleEnabled != local?.autoScheduleEnabled ||
                saved.autoScheduleMode != local?.autoScheduleMode ||
                saved.autoActiveDays != local?.autoActiveDays ||
                saved.autoActiveDates != local?.autoActiveDates
            if (saved.hasActiveAutoSchedule && autoScheduleChanged) {
                // Auto-schedule rules changed remotely: evaluate immediately for this phone's local date
                val tz = com.nexalarm.app.util.FolderScheduleController.resolveTimeZone(SettingsManager(appContext))
                val now = System.currentTimeMillis()
                val desired = com.nexalarm.app.util.FolderScheduleEngine.isFolderActiveAt(saved, now, tz)
                folderDao.setEnabledWithAutoEval(
                    id = saved.id,
                    enabled = desired,
                    updatedAt = saved.updatedAt,
                    autoLastEvaluatedAt = now,
                )
                saved.copy(isEnabled = desired, autoLastEvaluatedAt = now)
            } else if (local != null && saved.hasActiveAutoSchedule && !autoScheduleChanged &&
                remote.updatedAt > local.updatedAt && saved.isEnabled != local.isEnabled
            ) {
                // Remote manual toggle override on another device / MCP: preserve until next midnight
                val now = System.currentTimeMillis()
                folderDao.setEnabledWithAutoEval(
                    id = saved.id,
                    enabled = saved.isEnabled,
                    updatedAt = saved.updatedAt,
                    autoLastEvaluatedAt = now,
                )
                saved.copy(autoLastEvaluatedAt = now)
            } else {
                saved
            }
        }
        // Re-link any existing alarms referencing this folderClientId and re-apply master switch
        val allActive = dao.getAllAlarmsList().filter { !it.isDeleted }
        val results = linkedMapOf<String, AlarmScheduler.ScheduleResult>()
        for (alarm in allActive) {
            val matches = alarm.folderClientId == effectiveFolder.clientId || alarm.folderId == effectiveFolder.id
            if (!matches) continue
            val linked = if (alarm.folderId != effectiveFolder.id || alarm.folderClientId != effectiveFolder.clientId) {
                alarm.copy(folderId = effectiveFolder.id, folderClientId = effectiveFolder.clientId).also { dao.update(it) }
            } else alarm
            results[linked.clientId] = scheduler.schedule(
                linked,
                folderEnabled = effectiveFolder.isEnabled,
                folderUpdatedAt = effectiveFolder.updatedAt,
            )
        }
        if (effectiveFolder.autoScheduleEnabled || local?.autoScheduleEnabled == true) {
            com.nexalarm.app.util.FolderScheduleController.scheduleNextTransition(appContext)
        }
        return results
    }

    suspend fun apply(remote: ServerAlarm, forceSchedule: Boolean = false): AlarmScheduler.ScheduleResult? {
        val local = dao.getByClientId(remote.clientId)
        if (local != null && local.updatedAt > remote.updatedAt) {
            return AlarmScheduler.ScheduleResult("superseded", reason = "Newer local version exists")
        }
        if (remote.isDeleted) {
            if (local != null) {
                scheduler.cancel(local, effectiveVersion = remote.updatedAt)
                dao.delete(local)
            }
            return AlarmScheduler.ScheduleResult("cancelled")
        }
        if (local != null && local.updatedAt == remote.updatedAt && !forceSchedule) return null
        val folderClientId = if (remote.data.isNull("folderClientId")) null else remote.data.optString("folderClientId").takeIf { it.isNotBlank() }
        val folder = folderClientId?.let { folderDao.getByClientId(it) }?.takeIf { !it.isDeleted }
        val alarm = AlarmSyncRepository.jsonToAlarm(
            remote.data,
            remote.clientId,
            remote.updatedAt,
            local?.id ?: 0L,
            resolvedFolderId = folder?.id
        )
        val saved = if (local == null) alarm.copy(id = dao.insert(alarm)) else alarm.also { dao.update(it) }
        return scheduler.schedule(
            saved,
            folderEnabled = folder?.isEnabled ?: true,
            folderUpdatedAt = folder?.updatedAt ?: 0L
        )
    }

    companion object {
        fun aggregateBundleResults(results: List<AlarmScheduler.ScheduleResult>): AlarmScheduler.ScheduleResult {
            if (results.isEmpty()) return AlarmScheduler.ScheduleResult("synced")
            results.firstOrNull { it.status == "failed" }?.let { return it }
            if (results.all { it.status == "superseded" }) return results.first()
            val active = results.filter { it.status == "scheduled" || it.status == "fallback" }
            if (active.isNotEmpty()) {
                val earliest = active.mapNotNull { it.triggerAt }.minOrNull()
                val fallback = active.firstOrNull { it.status == "fallback" }
                return if (fallback != null) {
                    AlarmScheduler.ScheduleResult("fallback", triggerAt = earliest, reason = fallback.reason)
                } else {
                    AlarmScheduler.ScheduleResult("scheduled", triggerAt = earliest)
                }
            }
            if (results.any { it.status == "cancelled" }) {
                return AlarmScheduler.ScheduleResult("cancelled", reason = results.firstNotNullOfOrNull { it.reason })
            }
            return AlarmScheduler.ScheduleResult("synced")
        }
    }
}
