package com.nexalarm.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.ScheduleLedger
import com.nexalarm.app.data.ScheduleSyncPolicy
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.receiver.FolderScheduleReceiver
import com.nexalarm.app.widget.WidgetRefreshCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Date
import java.util.TimeZone

/**
 * 行程群組（資料夾）星期自動排程控制器
 *
 * 負責：
 * 1. 檢查所有啟用自動開啟日期的群組，跨過午夜後依星期自動開關並同步底下鬧鐘排程
 * 2. 計算下一次群組自動切換的午夜時間點並註冊 AlarmManager
 * 3. 在廣播接收器、開機、時區變更、App 啟動、背景同步與群組鬧鐘響鈴前自我修復
 */
object FolderScheduleController {

    const val ACTION_FOLDER_SCHEDULE_TRANSITION = "com.nexalarm.app.FOLDER_SCHEDULE_TRANSITION"
    const val EXTRA_EXPECTED_TRIGGER_MS = "expected_trigger_ms"
    private const val REQUEST_CODE_FOLDER_TRANSITION = 900_002
    private const val TAG = "FolderScheduleCtrl"

    private val controllerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    fun resolveTimeZone(settingsManager: SettingsManager): TimeZone {
        val tzId = settingsManager.timeZoneId
        return if (tzId.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(tzId)
    }

    fun resolveTimeZoneId(settingsManager: SettingsManager): String =
        resolveTimeZone(settingsManager).id

    /**
     * 群組總開關手動切換的單一入口（App UI／桌面小卡／Deep Link 共用）：
     * - 推進 updatedAt 與 autoLastEvaluatedAt，避免當日手動覆蓋遭自動排程反殺
     * - 以最新 folderUpdatedAt 重排底下鬧鐘（維持雙開關 AND 記憶個別開關）
     * - 重算下一次自動切換點，確保請假／加班後隔日 00:00 準時恢復
     * - 同步排入雲端更新與刷新桌面小卡
     */
    suspend fun toggleFolderManually(
        context: Context,
        folderId: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): FolderEntity? {
        val appContext = context.applicationContext
        val updated = mutex.withLock {
            val db = NexAlarmDatabase.getDatabase(appContext)
            val folderDao = db.folderDao()
            val alarmDao = db.alarmDao()
            val settings = SettingsManager(appContext)
            val scheduler = AlarmScheduler(appContext)

            val folder = folderDao.getFolderById(folderId)?.takeIf { !it.isDeleted }
                ?: return@withLock null
            val toggled = FolderScheduleEngine.applyManualToggle(folder, nowMillis)
            folderDao.setEnabledWithAutoEval(
                id = toggled.id,
                enabled = toggled.isEnabled,
                updatedAt = toggled.updatedAt,
                autoLastEvaluatedAt = toggled.autoLastEvaluatedAt,
            )

            val alarms = alarmDao.getActiveAlarmsByFolder(toggled.id)
            for (alarm in alarms) {
                scheduler.schedule(
                    alarm,
                    folderEnabled = toggled.isEnabled,
                    folderUpdatedAt = toggled.updatedAt,
                )
            }

            if (toggled.autoScheduleEnabled) {
                val allFolders = folderDao.getAllFoldersList()
                val timeZone = resolveTimeZone(settings)
                scheduleNextTransitionInternal(appContext, allFolders, timeZone, nowMillis)
            }

            Log.d(
                TAG,
                "Manually toggled folder '${toggled.name}' (id=${toggled.id}) -> enabled=${toggled.isEnabled}",
            )
            toggled
        } ?: return null

        val settings = SettingsManager(appContext)
        if (settings.hasAuthSession()) {
            AiDeviceRepository.enqueue(appContext)
        }
        WidgetRefreshCoordinator.refreshAllBlocking(appContext)
        return updated
    }

    /**
     * 重新排程全部啟用鬧鐘（供時區變更與系統廣播共用，非重開機情境保留未到期貪睡）。
     */
    suspend fun rescheduleEnabledAlarms(
        context: Context,
        isDeviceReboot: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        val db = NexAlarmDatabase.getDatabase(appContext)
        val alarmDao = db.alarmDao()
        val folderDao = db.folderDao()
        val scheduler = AlarmScheduler(appContext)
        val ledger = ScheduleLedger(appContext)

        val folders = folderDao.getAllFoldersList()
        val foldersById = folders.associateBy { it.id }
        val foldersByClientId = folders.associateBy { it.clientId }
        val enabledAlarms = alarmDao.getEnabledAlarmsList()

        enabledAlarms.forEach { alarm ->
            val folder = alarm.folderId?.let { foldersById[it] }
                ?: alarm.folderClientId?.let { foldersByClientId[it] }
            val folderEnabled = folder?.isEnabled ?: true
            val folderUpdatedAt = folder?.updatedAt ?: 0L
            val effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folderUpdatedAt)
            val decision = ScheduleSyncPolicy.decideBootRescheduleAction(
                isDeviceReboot = isDeviceReboot,
                isEnabled = alarm.isEnabled,
                folderEnabled = folderEnabled,
                effectiveVersion = effectiveVersion,
                ledgerEntry = ledger.snapshot(alarm),
                nowMs = nowMillis,
            )
            runCatching {
                when (decision) {
                    ScheduleSyncPolicy.BootRescheduleAction.PRESERVE_SNOOZE -> {
                        Log.d(TAG, "Preserved active snooze for alarm ${alarm.id}")
                    }
                    ScheduleSyncPolicy.BootRescheduleAction.CANCEL -> {
                        scheduler.cancel(
                            alarm,
                            effectiveVersion = effectiveVersion,
                            reason = if (alarm.isEnabled && !folderEnabled) "Group disabled" else null,
                        )
                    }
                    ScheduleSyncPolicy.BootRescheduleAction.RESCHEDULE_CLEAR_SNOOZE -> {
                        scheduler.schedule(
                            alarm,
                            folderEnabled = folderEnabled,
                            folderUpdatedAt = folderUpdatedAt,
                            clearSnooze = true,
                        )
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to reschedule alarm ${alarm.id}", err)
            }
        }
    }

    suspend fun rescheduleAllForTimeZoneChange(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        FocusModeScheduler.syncAndSchedule(appContext)
        syncAndSchedule(appContext, nowMillis)
        rescheduleEnabledAlarms(appContext, isDeviceReboot = false, nowMillis = nowMillis)
        WidgetRefreshCoordinator.refreshAllBlocking(appContext)
        if (SettingsManager(appContext).hasAuthSession()) {
            AiDeviceRepository.enqueue(appContext)
        }
    }

    fun rescheduleAllForTimeZoneChangeAsync(context: Context) {
        val appContext = context.applicationContext
        controllerScope.launch {
            runCatching { rescheduleAllForTimeZoneChange(appContext) }
                .onFailure { Log.w(TAG, "Async timezone reschedule failed", it) }
        }
    }

    suspend fun syncAndSchedule(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int = mutex.withLock {
        val appContext = context.applicationContext
        val db = NexAlarmDatabase.getDatabase(appContext)
        val folderDao = db.folderDao()
        val alarmDao = db.alarmDao()
        val settings = SettingsManager(appContext)
        val timeZone = resolveTimeZone(settings)
        val scheduler = AlarmScheduler(appContext)

        val folders = folderDao.getAllFoldersList()
        var changedCount = 0
        val updatedFolders = folders.map { folder ->
            val evaluation = FolderScheduleEngine.evaluateFolder(folder, nowMillis, timeZone)
            if (!evaluation.shouldUpdate) return@map folder

            val stateChanged = evaluation.targetEnabled != folder.isEnabled
            val newUpdatedAt = if (stateChanged) nowMillis else folder.updatedAt
            folderDao.setEnabledWithAutoEval(
                id = folder.id,
                enabled = evaluation.targetEnabled,
                updatedAt = newUpdatedAt,
                autoLastEvaluatedAt = nowMillis,
            )

            if (stateChanged) {
                val alarms = alarmDao.getActiveAlarmsByFolder(folder.id)
                for (alarm in alarms) {
                    scheduler.schedule(
                        alarm,
                        folderEnabled = evaluation.targetEnabled,
                        folderUpdatedAt = newUpdatedAt,
                    )
                }
                changedCount++
                Log.d(
                    TAG,
                    "Auto-switched folder '${folder.name}' (id=${folder.id}) -> enabled=${evaluation.targetEnabled}",
                )
            }

            folder.copy(
                isEnabled = evaluation.targetEnabled,
                updatedAt = newUpdatedAt,
                autoLastEvaluatedAt = nowMillis,
            )
        }

        scheduleNextTransitionInternal(appContext, updatedFolders, timeZone, nowMillis)

        if (changedCount > 0 && settings.hasAuthSession()) {
            AiDeviceRepository.enqueue(appContext)
        }
        changedCount
    }

    suspend fun handleScheduledTransition(
        context: Context,
        expectedTriggerMs: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        val effectiveNow = FolderScheduleEngine.effectiveNowForScheduledTrigger(nowMillis, expectedTriggerMs)
        return syncAndSchedule(context, effectiveNow)
    }

    suspend fun scheduleNextTransition(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ) = mutex.withLock {
        val appContext = context.applicationContext
        val db = NexAlarmDatabase.getDatabase(appContext)
        val settings = SettingsManager(appContext)
        val timeZone = resolveTimeZone(settings)
        val folders = db.folderDao().getAllFoldersList()
        scheduleNextTransitionInternal(appContext, folders, timeZone, nowMillis)
    }

    fun syncAndScheduleAsync(context: Context) {
        val appContext = context.applicationContext
        controllerScope.launch {
            runCatching { syncAndSchedule(appContext) }
                .onFailure { Log.w(TAG, "Async folder schedule sync failed", it) }
        }
    }

    private fun scheduleNextTransitionInternal(
        context: Context,
        folders: List<FolderEntity>,
        timeZone: TimeZone,
        nowMillis: Long,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextTriggerMs = FolderScheduleEngine.nextTransitionAfter(folders, nowMillis, timeZone)

        if (nextTriggerMs == null) {
            val cancelIntent = buildPendingIntent(context)
            alarmManager.cancel(cancelIntent)
            cancelIntent.cancel()
            Log.d(TAG, "No pending folder auto-schedule transitions; cancelled alarm")
            return
        }

        val pendingIntent = buildPendingIntent(context, nextTriggerMs)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMs, pendingIntent)
                Log.d(TAG, "Scheduled inexact folder transition at ${Date(nextTriggerMs)}")
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMs, pendingIntent)
                Log.d(TAG, "Scheduled exact folder transition at ${Date(nextTriggerMs)}")
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule exact folder transition, falling back to inexact", err)
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTriggerMs, pendingIntent)
            }
        }
    }

    private fun buildPendingIntent(context: Context, expectedTriggerMs: Long = 0L): PendingIntent {
        val intent = Intent(context, FolderScheduleReceiver::class.java).apply {
            action = ACTION_FOLDER_SCHEDULE_TRANSITION
            putExtra(EXTRA_EXPECTED_TRIGGER_MS, expectedTriggerMs)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_FOLDER_TRANSITION,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
