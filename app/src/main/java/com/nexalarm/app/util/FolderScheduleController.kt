package com.nexalarm.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.nexalarm.app.data.AiDeviceRepository
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.FolderEntity
import com.nexalarm.app.receiver.FolderScheduleReceiver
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

        if (changedCount > 0 && settings.authToken != null) {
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
