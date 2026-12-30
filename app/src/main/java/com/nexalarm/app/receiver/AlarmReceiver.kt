package com.nexalarm.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import com.nexalarm.app.data.ScheduleSyncPolicy
import com.nexalarm.app.data.SettingsManager
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.data.model.AlarmEntity
import com.nexalarm.app.data.repository.AlarmRepository
import com.nexalarm.app.service.AlarmService
import com.nexalarm.app.ui.screens.AlarmRingingActivity
import com.nexalarm.app.util.AlarmCoalescingPolicy
import com.nexalarm.app.util.AlarmPresentationPolicy
import com.nexalarm.app.util.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * 鬧鐘觸發與通知操作接收器
 */
class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.nexalarm.app.ALARM_TRIGGER"
        const val ACTION_SNOOZE = "com.nexalarm.app.ALARM_SNOOZE"
        const val ACTION_DISMISS = "com.nexalarm.app.ALARM_DISMISS"
        const val ACTION_DISMISS_AND_SAVE = "com.nexalarm.app.ALARM_DISMISS_AND_SAVE"
        const val ACTION_NOTIFICATION_DISMISSED = "com.nexalarm.app.ALARM_NOTIFICATION_DISMISSED"

        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_ALARM_TITLE = "alarm_title"
        const val EXTRA_ALARM_VIBRATE_ONLY = "alarm_vibrate_only"
        const val EXTRA_ALARM_SNOOZE_ENABLED = "alarm_snooze_enabled"
        const val EXTRA_ALARM_VOLUME = "alarm_volume"
        const val EXTRA_ALARM_RINGTONE_URI = "alarm_ringtone_uri"
        const val EXTRA_FOLDER_ID = "alarm_folder_id"
        private const val SNOOZE_PREFS = "nexalarm_snooze_counts"

        fun dismissAlarm(context: Context, alarmId: Long) {
            AlarmService.stop(context)
            context.sendBroadcast(
                Intent(context, AlarmReceiver::class.java).apply {
                    action = ACTION_DISMISS
                    putExtra(EXTRA_ALARM_ID, alarmId)
                }
            )
        }

        fun snoozeAlarm(context: Context, alarmId: Long) {
            AlarmService.stop(context)
            context.sendBroadcast(
                Intent(context, AlarmReceiver::class.java).apply {
                    action = ACTION_SNOOZE
                    putExtra(EXTRA_ALARM_ID, alarmId)
                }
            )
        }

        fun dismissAndSaveAlarm(context: Context, alarmId: Long) {
            AlarmService.stop(context)
            context.sendBroadcast(
                Intent(context, AlarmReceiver::class.java).apply {
                    action = ACTION_DISMISS_AND_SAVE
                    putExtra(EXTRA_ALARM_ID, alarmId)
                }
            )
        }

        internal suspend fun handleDisplacedAlarm(context: Context, displacedAlarmId: Long) {
            val appContext = context.applicationContext
            clearSnoozeCount(appContext, displacedAlarmId)
            val db = NexAlarmDatabase.getDatabase(appContext)
            val alarm = db.alarmDao().getAlarmById(displacedAlarmId) ?: return
            executePostRingDisposition(
                context = appContext,
                alarm = alarm,
                logTag = "AlarmService",
            )
        }

        internal suspend fun resolveActiveFolder(
            db: NexAlarmDatabase,
            alarm: AlarmEntity,
        ) = (alarm.folderId?.let { db.folderDao().getFolderById(it) }
            ?: alarm.folderClientId?.let { db.folderDao().getByClientId(it) })
            ?.takeIf { !it.isDeleted }

        internal suspend fun executePostRingDisposition(
            context: Context,
            alarm: AlarmEntity,
            logTag: String = "AlarmReceiver",
        ) {
            val appContext = context.applicationContext
            val db = NexAlarmDatabase.getDatabase(appContext)
            val alarmDao = db.alarmDao()
            val repo = AlarmRepository(alarmDao)
            val scheduler = AlarmScheduler(appContext)
            val settings = SettingsManager(appContext)
            val hasAuthSession = settings.hasAuthSession()

            val folder = resolveActiveFolder(db, alarm)
            val groupIsActive = folder?.isEnabled ?: true
            val folderUpdatedAt = folder?.updatedAt ?: 0L
            val isSystemFolder = folder?.isSystem ?: false
            val zone = com.nexalarm.app.util.FolderScheduleController
                .resolveTimeZone(settings)
                .toZoneId()

            val disposition = AlarmCoalescingPolicy.decidePostRingDisposition(
                alarm = alarm,
                folderEnabled = groupIsActive,
                folderUpdatedAt = folderUpdatedAt,
                isSystemFolder = isSystemFolder,
                now = Instant.now(),
                zone = zone,
                hasAuthToken = hasAuthSession,
            )

            when (disposition) {
                is AlarmCoalescingPolicy.PostRingDisposition.CancelDisabledGroup -> {
                    scheduler.cancel(
                        alarm,
                        effectiveVersion = disposition.effectiveVersion,
                        reason = disposition.reason,
                    )
                    Log.d(logTag, "Skipped inactive schedule-group alarm ${alarm.id}")
                    return
                }
                is AlarmCoalescingPolicy.PostRingDisposition.CancelDeleted -> {
                    scheduler.cancel(
                        alarm,
                        effectiveVersion = disposition.effectiveVersion,
                    )
                    Log.d(logTag, "Cancelled already-deleted alarm ${alarm.id}")
                    return
                }
                is AlarmCoalescingPolicy.PostRingDisposition.AdvanceScheduledDate -> {
                    alarmDao.update(disposition.updatedAlarm)
                    scheduler.cancelSnooze(alarm)
                    scheduler.schedule(
                        disposition.updatedAlarm,
                        folderEnabled = disposition.folderEnabled,
                        folderUpdatedAt = disposition.folderUpdatedAt,
                    )
                    Log.d(logTag, "Advanced multi-date alarm ${alarm.id} to ${disposition.nextDate}")
                }
                is AlarmCoalescingPolicy.PostRingDisposition.Reschedule -> {
                    scheduler.cancelSnooze(alarm)
                    scheduler.schedule(
                        disposition.alarmToSchedule,
                        folderEnabled = disposition.folderEnabled,
                        folderUpdatedAt = disposition.folderUpdatedAt,
                    )
                    Log.d(logTag, "Rescheduled alarm ${alarm.id}")
                }
                is AlarmCoalescingPolicy.PostRingDisposition.DisableAndCancel -> {
                    alarmDao.setEnabled(alarm.id, false, disposition.updatedAlarm.updatedAt)
                    scheduler.cancel(
                        disposition.updatedAlarm,
                        effectiveVersion = disposition.effectiveVersion,
                    )
                    Log.d(logTag, "Disabled alarm ${alarm.id} (keepAfterRinging)")
                }
                is AlarmCoalescingPolicy.PostRingDisposition.SoftDeleteAndCancel -> {
                    scheduler.cancel(
                        disposition.deletedAlarm,
                        effectiveVersion = disposition.effectiveVersion,
                    )
                    alarmDao.update(disposition.deletedAlarm)
                    Log.d(logTag, "Soft-deleted alarm ${alarm.id} after ringing; queued for sync")
                }
                is AlarmCoalescingPolicy.PostRingDisposition.HardDeleteAndCancel -> {
                    scheduler.cancel(
                        alarm,
                        effectiveVersion = disposition.effectiveVersion,
                    )
                    repo.deleteById(alarm.id)
                    Log.d(logTag, "Deleted alarm ${alarm.id} after ringing")
                }
            }
            com.nexalarm.app.data.AiDeviceRepository.enqueue(appContext)
            com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(appContext)
        }

        private fun clearSnoozeCount(context: Context, alarmId: Long) {
            context.getSharedPreferences(SNOOZE_PREFS, Context.MODE_PRIVATE)
                .edit { remove("alarm_$alarmId") }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("AlarmReceiver", "Received intent: ${intent.action}")

        when (intent.action) {
            ACTION_ALARM_TRIGGER -> handleAlarmTrigger(context, intent)
            ACTION_SNOOZE -> handleSnooze(context, intent)
            ACTION_DISMISS -> handleDismiss(context, intent)
            ACTION_DISMISS_AND_SAVE -> handleDismissAndSave(context, intent)
            ACTION_NOTIFICATION_DISMISSED -> handleNotificationDismissed(context, intent)
        }
    }

    /**
     * 處理鬧鐘觸發：
     * - 一律啟動 AlarmService 發出高優先級響鈴通知
     * - 僅在「螢幕關閉或鎖定畫面」時主動開啟全螢幕上滑關閉介面；
     *   已解鎖亮屏時維持頂部橫幅通知（可按鈕關閉、滑掉關閉，或點擊通知本體進入全螢幕）
     */
    private fun handleAlarmTrigger(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        val title = intent.getStringExtra(EXTRA_ALARM_TITLE) ?: ""
        val vibrateOnly = intent.getBooleanExtra(EXTRA_ALARM_VIBRATE_ONLY, false)
        val snoozeEnabled = intent.getBooleanExtra(EXTRA_ALARM_SNOOZE_ENABLED, true)
        val ringtoneUri = intent.getStringExtra(EXTRA_ALARM_RINGTONE_URI).orEmpty()

        Log.d("AlarmReceiver", "Alarm triggered: ID=$alarmId, Title=$title")
        // [NexAlarmTest] 事件 3/4：BroadcastReceiver.onReceive 被系統呼叫
        Log.i(
            "NexAlarmTest",
            "RECEIVED|id=$alarmId|title=$title|ts=${System.currentTimeMillis()}"
        )

        val volume = intent.getIntExtra(EXTRA_ALARM_VOLUME, 80)
        val folderId = intent.getLongExtra(EXTRA_FOLDER_ID, -1L)
        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_TITLE, title)
            putExtra(EXTRA_ALARM_VIBRATE_ONLY, vibrateOnly)
            putExtra(EXTRA_ALARM_SNOOZE_ENABLED, snoozeEnabled)
            putExtra(EXTRA_ALARM_VOLUME, volume)
            putExtra(EXTRA_ALARM_RINGTONE_URI, ringtoneUri)
        }

        if (folderId <= 0L) {
            context.startForegroundService(serviceIntent)
            if (AlarmPresentationPolicy.shouldAutoLaunchFullScreen(context)) {
                startFullScreenActivity(context, alarmId, title)
            }
            return
        }

        // 群組鬧鐘雙重防護：響鈴前先同步星期自動排程，避免系統延遲午夜廣播造成誤響
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching {
                    com.nexalarm.app.util.FolderScheduleController.syncAndSchedule(context.applicationContext)
                }
                val db = NexAlarmDatabase.getDatabase(context.applicationContext)
                val folder = db.folderDao().getFolderById(folderId)
                if (folder != null && !folder.isEnabled) {
                    Log.d("AlarmReceiver", "Suppressed alarm $alarmId because group $folderId is disabled today")
                    db.alarmDao().getAlarmById(alarmId)?.let { alarm ->
                        AlarmScheduler(context.applicationContext).cancel(
                            alarm,
                            effectiveVersion = ScheduleSyncPolicy.effectiveVersion(alarm.updatedAt, folder.updatedAt),
                            reason = "Group disabled",
                        )
                    }
                    return@launch
                }
                context.startForegroundService(serviceIntent)
                if (AlarmPresentationPolicy.shouldAutoLaunchFullScreen(context)) {
                    startFullScreenActivity(context, alarmId, title)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * 啟動全螢幕鬧鐘 Activity（作為鎖屏／螢幕關閉時對 FullScreenIntent 的雙重保障）
     */
    private fun startFullScreenActivity(context: Context, alarmId: Long, title: String) {
        try {
            val activityIntent = AlarmRingingActivity.createIntent(context, alarmId, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
            }
            context.startActivity(activityIntent)
        } catch (e: Exception) {
            Log.w("AlarmReceiver", "Direct full-screen launch deferred to FullScreenIntent: ${e.message}")
        }
    }

    /**
     * 使用者在通知欄將響鈴通知滑掉（Android 14+ deleteIntent）時，自動視為關閉鬧鐘。
     */
    private fun handleNotificationDismissed(context: Context, intent: Intent) {
        val swipedAlarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val activeRingingId = AlarmService.ringingState.value?.alarmId
        if (AlarmPresentationPolicy.shouldDismissOnNotificationSwipe(activeRingingId, swipedAlarmId)) {
            Log.d("AlarmReceiver", "Notification swiped away for active alarm $swipedAlarmId; dismissing alarm")
            handleDismiss(context, intent)
        } else {
            Log.d("AlarmReceiver", "Ignored notification swipe for alarm $swipedAlarmId (active=$activeRingingId)")
        }
    }

    /**
     * 處理貪睡：檢查貪睡次數，超過上限則自動關閉
     */
    private fun handleSnooze(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        Log.d("AlarmReceiver", "Snooze alarm: $alarmId")

        AlarmService.stop(context)

        val db = NexAlarmDatabase.getDatabase(context)
        val repo = AlarmRepository(db.alarmDao())
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = repo.getAlarmById(alarmId)
                if (alarm != null) {
                    val newCount = incrementSnoozeCount(context, alarmId)
                    if (alarm.maxSnoozeCount > 0 && newCount > alarm.maxSnoozeCount) {
                        Log.d("AlarmReceiver", "Snooze limit reached for alarm $alarmId, auto-dismissing")
                        clearSnoozeCount(context, alarmId)
                        handlePostDismiss(context, alarm, repo)
                    } else {
                        val folder = resolveActiveFolder(db, alarm)
                        AlarmScheduler(context).scheduleSnooze(
                            alarm,
                            alarm.snoozeDelay,
                            folderUpdatedAt = folder?.updatedAt ?: 0L,
                        )
                        Log.d("AlarmReceiver", "Snoozed alarm $alarmId ($newCount/${alarm.maxSnoozeCount}) for ${alarm.snoozeDelay} min")
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * 處理關閉鬧鐘
     */
    private fun handleDismiss(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        Log.d("AlarmReceiver", "Dismiss alarm: $alarmId")

        AlarmService.stop(context)
        clearSnoozeCount(context, alarmId)

        val db = NexAlarmDatabase.getDatabase(context)
        val repo = AlarmRepository(db.alarmDao())
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = repo.getAlarmById(alarmId)
                if (alarm != null) {
                    handlePostDismiss(context, alarm, repo)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * 處理關閉並保存鬧鐘（使用者選擇保存時呼叫）
     * 無論是否為資料夾鬧鐘，都重新排程（因為使用者選擇保存）
     */
    private fun handleDismissAndSave(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        Log.d("AlarmReceiver", "Dismiss and save alarm: $alarmId")

        AlarmService.stop(context)
        clearSnoozeCount(context, alarmId)

        val db = NexAlarmDatabase.getDatabase(context)
        val repo = AlarmRepository(db.alarmDao())
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = repo.getAlarmById(alarmId)
                if (alarm != null) {
                    val folder = resolveActiveFolder(db, alarm)
                    val scheduler = AlarmScheduler(context)
                    scheduler.cancelSnooze(alarm)
                    scheduler.schedule(
                        alarm,
                        folderEnabled = folder?.isEnabled ?: true,
                        folderUpdatedAt = folder?.updatedAt ?: 0L,
                    )
                    Log.d("AlarmReceiver", "Saved alarm ${alarm.id} after user request")
                    com.nexalarm.app.data.AiDeviceRepository.enqueue(context.applicationContext)
                    com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAll(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handlePostDismiss(context: Context, alarm: AlarmEntity, @Suppress("UNUSED_PARAMETER") repo: AlarmRepository) {
        executePostRingDisposition(context = context, alarm = alarm, logTag = "AlarmReceiver")
    }

    // ── Snooze count helpers ──────────────────────────────────────────────────

    private fun incrementSnoozeCount(context: Context, alarmId: Long): Int {
        val prefs = context.getSharedPreferences(SNOOZE_PREFS, Context.MODE_PRIVATE)
        val count = prefs.getInt("alarm_$alarmId", 0) + 1
        prefs.edit { putInt("alarm_$alarmId", count) }
        return count
    }
}
