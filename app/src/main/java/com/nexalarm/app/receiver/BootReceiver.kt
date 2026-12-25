package com.nexalarm.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nexalarm.app.data.database.NexAlarmDatabase
import com.nexalarm.app.util.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 開機自動啟動接收器
 * 當裝置重新啟動後，重新排程所有啟用的鬧鐘
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in SUPPORTED_BOOT_ACTIONS) {
            Log.d("BootReceiver", "Device booted, rescheduling alarms")

            // 使用協程重新排程鬧鐘
            val pendingResult = goAsync()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    com.nexalarm.app.util.FolderScheduleController.syncAndSchedule(context)
                    rescheduleAlarms(context)
                    com.nexalarm.app.util.FocusModeScheduler.syncAndSchedule(context)
                    com.nexalarm.app.data.AiDeviceRepository.enqueue(context)
                    com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAllBlocking(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    /**
     * 重新排程所有啟用的鬧鐘
     */
    private suspend fun rescheduleAlarms(context: Context) {
        val database = NexAlarmDatabase.getDatabase(context)
        val alarmDao = database.alarmDao()
        val folderDao = database.folderDao()
        val scheduler = AlarmScheduler(context)

        val foldersById = folderDao.getAllFoldersList().associateBy { it.id }
        // 取得所有啟用的鬧鐘
        val enabledAlarms = alarmDao.getEnabledAlarmsList()

        Log.d("BootReceiver", "Found ${enabledAlarms.size} enabled alarms")

        // 重新排程每一個鬧鐘（尊重群組總開關）
        enabledAlarms.forEach { alarm ->
            val folder = alarm.folderId?.let { foldersById[it] }
            runCatching {
                scheduler.schedule(
                    alarm,
                    folderEnabled = folder?.isEnabled ?: true,
                    folderUpdatedAt = folder?.updatedAt ?: 0L
                )
            }
            Log.d("BootReceiver", "Rescheduled alarm: ${alarm.id} - ${alarm.title} (folderEnabled=${folder?.isEnabled ?: true})")
        }
    }

    private companion object {
        val SUPPORTED_BOOT_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            "android.intent.action.QUICKBOOT_POWERON"
        )
    }
}
