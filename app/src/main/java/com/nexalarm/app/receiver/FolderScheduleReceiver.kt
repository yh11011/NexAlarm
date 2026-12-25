package com.nexalarm.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nexalarm.app.util.FolderScheduleController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 行程群組（資料夾）星期自動開啟／關閉接收器
 * 於每日 00:00 依群組設定的啟用星期切換群組狀態並續約下次切換時間。
 */
class FolderScheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FolderScheduleController.ACTION_FOLDER_SCHEDULE_TRANSITION) return
        val expectedTriggerMs = intent.getLongExtra(FolderScheduleController.EXTRA_EXPECTED_TRIGGER_MS, 0L)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val changed = FolderScheduleController.handleScheduledTransition(context, expectedTriggerMs)
                if (changed > 0) {
                    com.nexalarm.app.widget.WidgetRefreshCoordinator.refreshAllBlocking(context)
                }
                Log.d(
                    "FolderScheduleReceiver",
                    "Folder schedule transition handled; expected=$expectedTriggerMs changed=$changed",
                )
            } catch (e: Exception) {
                Log.e("FolderScheduleReceiver", "Failed to handle folder schedule transition", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
