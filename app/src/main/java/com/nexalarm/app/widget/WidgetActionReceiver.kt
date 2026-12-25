package com.nexalarm.app.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.service.TimerLiveActivityService
import com.nexalarm.app.util.AlarmScheduler
import com.nexalarm.app.util.FocusModeScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class WidgetActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TOGGLE_ALARM = "com.nexalarm.app.widget.ACTION_TOGGLE_ALARM"
        const val ACTION_TOGGLE_FOLDER = "com.nexalarm.app.widget.ACTION_TOGGLE_FOLDER"
        const val ACTION_TOGGLE_FOCUS_MODE = "com.nexalarm.app.widget.ACTION_TOGGLE_FOCUS_MODE"
        const val ACTION_START_NAP_OR_TIMER = "com.nexalarm.app.widget.ACTION_START_NAP_OR_TIMER"
        const val ACTION_TIMER_TOGGLE = "com.nexalarm.app.widget.ACTION_TIMER_TOGGLE"
        const val ACTION_TIMER_ADD_MINUTE = "com.nexalarm.app.widget.ACTION_TIMER_ADD_MINUTE"
        const val ACTION_TIMER_RESET = "com.nexalarm.app.widget.ACTION_TIMER_RESET"
        const val ACTION_ALARM_LIST_PAGE = "com.nexalarm.app.widget.ACTION_ALARM_LIST_PAGE"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_FOLDER_ID = "extra_folder_id"
        const val EXTRA_MINUTES = "extra_minutes"
        const val EXTRA_PAGE_DELTA = "extra_page_delta"
        private const val TAG = "WidgetActionReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_TOGGLE_ALARM -> handleToggleAlarm(appContext, intent)
                    ACTION_TOGGLE_FOLDER -> handleToggleFolder(appContext, intent)
                    ACTION_TOGGLE_FOCUS_MODE -> handleToggleFocusMode(appContext)
                    ACTION_START_NAP_OR_TIMER -> handleStartNapOrTimer(appContext, intent)
                    ACTION_TIMER_TOGGLE -> forwardTimerAction(appContext, TimerLiveActivityService.ACTION_TOGGLE)
                    ACTION_TIMER_ADD_MINUTE -> forwardTimerAction(appContext, TimerLiveActivityService.ACTION_ADD_MINUTE)
                    ACTION_TIMER_RESET -> forwardTimerAction(appContext, TimerLiveActivityService.ACTION_RESET)
                    ACTION_ALARM_LIST_PAGE -> handleAlarmListPage(appContext, intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Widget action failed: $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleToggleAlarm(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId <= 0L) return

        val db = NexAlarmDatabase.getDatabase(context)
        val alarmDao = db.alarmDao()
        val folderDao = db.folderDao()
        val alarm = alarmDao.getAlarmById(alarmId)?.takeIf { !it.isDeleted } ?: return

        val now = System.currentTimeMillis()
        val nextEnabled = !alarm.isEnabled
        alarmDao.setEnabled(alarmId, nextEnabled, now)

        val updated = alarm.copy(isEnabled = nextEnabled, updatedAt = now)
        val folder = updated.folderId?.let { folderDao.getFolderById(it) }?.takeIf { !it.isDeleted }
        val scheduler = AlarmScheduler(context)
        scheduler.schedule(
            alarm = updated,
            folderEnabled = folder?.isEnabled ?: true,
            folderUpdatedAt = folder?.updatedAt ?: 0L,
        )

        WidgetRefreshCoordinator.refreshAllBlocking(context)
    }

    private suspend fun handleToggleFolder(context: Context, intent: Intent) {
        val folderId = intent.getLongExtra(EXTRA_FOLDER_ID, -1L)
        if (folderId <= 0L) return

        val db = NexAlarmDatabase.getDatabase(context)
        val folderDao = db.folderDao()
        val alarmDao = db.alarmDao()
        val folder = folderDao.getFolderById(folderId)?.takeIf { !it.isDeleted } ?: return

        val now = System.currentTimeMillis()
        val nextEnabled = !folder.isEnabled
        folderDao.setEnabled(folderId, nextEnabled, now)

        val scheduler = AlarmScheduler(context)
        val alarmsInFolder = alarmDao.getAlarmsByFolderList(folderId)
        alarmsInFolder.forEach { alarm ->
            scheduler.schedule(
                alarm = alarm,
                folderEnabled = nextEnabled,
                folderUpdatedAt = now,
            )
        }

        WidgetRefreshCoordinator.refreshAllBlocking(context)
    }

    private suspend fun handleToggleFocusMode(context: Context) {
        val isActive = FocusModeScheduler.syncIfNeeded(context)
        FocusModeScheduler.setManualFocusMode(context, !isActive)
        WidgetRefreshCoordinator.refreshAllBlocking(context)
    }

    private suspend fun handleStartNapOrTimer(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 15).coerceIn(1, 240)
        val config = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetStyleStore.load(context, appWidgetId, WidgetKind.TIMER_NAP)
        } else {
            WidgetConfig.defaultFor(WidgetKind.TIMER_NAP)
        }

        val isEnglish = SettingsManager(context).isEnglish
        when (config.napActionMode) {
            NapActionMode.TIMER -> {
                val totalSec = minutes * 60
                val now = System.currentTimeMillis()
                context.getSharedPreferences("timer_state", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("totalSec", totalSec)
                    .putInt("remainingSec", totalSec)
                    .putBoolean("isRunning", true)
                    .putBoolean("isFinished", false)
                    .putLong("startedAt", now)
                    .apply()
                runCatching {
                    TimerLiveActivityService.sync(context)
                }.onFailure { error ->
                    Log.w(TAG, "Unable to start TimerLiveActivityService from widget", error)
                }
            }
            NapActionMode.ONE_TIME_ALARM -> {
                val cal = Calendar.getInstance().apply {
                    add(Calendar.MINUTE, minutes)
                }
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val minute = cal.get(Calendar.MINUTE)
                val title = if (isEnglish) "Quick Nap (${minutes}m)" else "午休小睡 ${minutes} 分鐘"
                val alarm = AlarmEntity(
                    hour = hour,
                    minute = minute,
                    title = title,
                    isEnabled = true,
                    isRecurring = false,
                    keepAfterRinging = false,
                    snoozeEnabled = true,
                )
                val db = NexAlarmDatabase.getDatabase(context)
                val insertedId = db.alarmDao().insert(alarm)
                AlarmScheduler(context).schedule(alarm.copy(id = insertedId))

                val formatted = WidgetSnapshotMath.formatAlarmTime(hour, minute)
                val toastText = if (isEnglish) {
                    "Nap alarm set for $formatted"
                } else {
                    "已排程 $formatted 午休鬧鐘"
                }
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                }
            }
        }

        WidgetRefreshCoordinator.refreshAllBlocking(context)
    }

    private suspend fun forwardTimerAction(context: Context, serviceAction: String) {
        val prefs = context.getSharedPreferences("timer_state", Context.MODE_PRIVATE)
        if (serviceAction == TimerLiveActivityService.ACTION_RESET) {
            prefs.edit()
                .putBoolean("isRunning", false)
                .putBoolean("isFinished", false)
                .putInt("remainingSec", 0)
                .putLong("startedAt", 0L)
                .apply()
        }
        runCatching {
            val serviceIntent = Intent(context, TimerLiveActivityService::class.java).setAction(serviceAction)
            if (serviceAction == TimerLiveActivityService.ACTION_RESET) {
                context.startService(serviceIntent)
            } else {
                context.startForegroundService(serviceIntent)
            }
        }.onFailure { error ->
            Log.w(TAG, "Unable to forward timer action $serviceAction", error)
        }
        WidgetRefreshCoordinator.refreshAllBlocking(context)
    }

    private suspend fun handleAlarmListPage(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val delta = intent.getIntExtra(EXTRA_PAGE_DELTA, 0)
        val snapshot = WidgetSnapshotLoader.load(context)
        val totalPages = ((snapshot.alarms.size + 1) / 2).coerceAtLeast(1)
        val current = WidgetStyleStore.load(context, appWidgetId, WidgetKind.ALARM_LIST).alarmListPage
        val next = (current + delta).coerceIn(0, totalPages - 1)
        WidgetStyleStore.saveAlarmListPage(context, appWidgetId, next)
        WidgetRefreshCoordinator.refreshWidgetBlocking(context, appWidgetId)
    }
}
