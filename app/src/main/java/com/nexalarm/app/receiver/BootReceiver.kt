package com.nexalarm.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nexalarm.app.data.ScheduleSyncPolicy
import com.nexalarm.app.util.FolderScheduleController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 開機自動啟動接收器
 * 當裝置重新啟動後，重新排程所有啟用的鬧鐘；
 * 非重開機系統廣播（時間／時區變更、App 更新、API 31-32 精確鬧鐘權限變更）
 * 保留進行中的未到期貪睡，避免誤清或覆寫帳本，並將常規鬧鐘升級／重排至最新系統狀態。
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action in SUPPORTED_BOOT_ACTIONS) {
            val isDeviceReboot = ScheduleSyncPolicy.isDeviceRebootAction(action)
            Log.d("BootReceiver", "Received $action (isDeviceReboot=$isDeviceReboot), rescheduling alarms")

            // 使用協程重新排程鬧鐘
            val pendingResult = goAsync()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    FolderScheduleController.syncAndSchedule(context)
                    FolderScheduleController.rescheduleEnabledAlarms(context, isDeviceReboot = isDeviceReboot)
                    com.nexalarm.app.util.FocusModeScheduler.syncAndSchedule(context)
                    com.nexalarm.app.data.AiDeviceRepository.enqueue(context)
                    com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAllBlocking(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private companion object {
        val SUPPORTED_BOOT_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            ScheduleSyncPolicy.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            "android.intent.action.QUICKBOOT_POWERON"
        )
    }
}
